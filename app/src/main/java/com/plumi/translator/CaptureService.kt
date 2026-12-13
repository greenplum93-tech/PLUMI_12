package com.plumi.translator

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Display
import kotlin.math.abs
import kotlinx.coroutines.*

class CaptureService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var overlay: OverlayController? = null
    private var engine: PlumiEngine? = null
    private var loop: Job? = null
    private var last: Bitmap? = null
    private var paused = false
    private var size = Point()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) { stopSelf(); return START_NOT_STICKY }
        if (projection != null) return START_NOT_STICKY

        // Android exige el servicio en primer plano ANTES de pedir la proyección.
        startInForeground()

        val code = intent.getIntExtra(CODE, Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION")
        val data: Intent? = intent.getParcelableExtra(DATA)
        if (data == null) { stopSelf(); return START_NOT_STICKY }

        val mp = getSystemService(MediaProjectionManager::class.java).getMediaProjection(code, data)
        if (mp == null) { stopSelf(); return START_NOT_STICKY }
        projection = mp
        mp.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, Handler(Looper.getMainLooper()))

        engine = PlumiEngine(
            this,
            intent.getStringExtra(SOURCE) ?: PlumiEngine.AUTO,
            intent.getStringExtra(TARGET) ?: "es",
            intent.getBooleanExtra(WIFI, true)
        )
        overlay = OverlayController(this, onToggle = {
            paused = !paused
            overlay?.setPaused(paused)
            if (paused) overlay?.clear()
        }, onStop = { stopSelf() })

        size = screenSize()
        val r = newReader()
        display = mp.createVirtualDisplay(
            "plumi", size.x, size.y, resources.displayMetrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null
        )
        loop = scope.launch { watch() }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun screenSize() = Point().also {
        getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealSize(it)
    }

    private fun newReader() = ImageReader.newInstance(size.x, size.y, PixelFormat.RGBA_8888, 2).also { reader = it }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val d = display ?: return
        val now = screenSize()
        if (now == size) return
        size = now
        overlay?.clear()
        last = null
        val old = reader
        val r = newReader()
        d.resize(size.x, size.y, resources.displayMetrics.densityDpi)
        d.surface = r.surface
        old?.close()
    }

    /** Última imagen de la pantalla. Si nada cambió, Android no entrega otra y se reutiliza. */
    private fun frame(): Bitmap? {
        val image = reader?.acquireLatestImage() ?: return last
        image.use {
            val plane = it.planes[0]
            val w = plane.rowStride / plane.pixelStride
            val full = Bitmap.createBitmap(w, it.height, Bitmap.Config.ARGB_8888)
            full.copyPixelsFromBuffer(plane.buffer)
            // Solo se recorta si Android agregó relleno a cada fila.
            last = if (w == it.width) full else Bitmap.createBitmap(full, 0, 0, it.width, it.height)
        }
        return last
    }

    /** Huella reducida de la pantalla; -1 marca las zonas tapadas por PLUMI. */
    private fun signature(b: Bitmap, mask: List<Rect>): IntArray {
        val cols = 24
        val rows = 48
        return IntArray(cols * rows) { i ->
            val x = (i % cols) * b.width / cols + b.width / (cols * 2)
            val y = (i / cols) * b.height / rows + b.height / (rows * 2)
            // Se omite la franja superior (reloj, batería).
            if (y < b.height / 20 || mask.any { it.contains(x, y) }) -1
            else {
                val p = b.getPixel(x, y)
                (((p shr 16) and 255) + ((p shr 8) and 255) + (p and 255)) / 3
            }
        }
    }

    private fun changed(a: IntArray, b: IntArray): Boolean {
        var n = 0
        for (i in a.indices) if (a[i] >= 0 && b[i] >= 0 && abs(a[i] - b[i]) > 20) n++
        return n > a.size / 50
    }

    private var lastStatus = ""
    private var blackFrameStreak = 0

    /** Detecta una captura prácticamente negra, típica de ventanas protegidas.
     * No intenta eludir FLAG_SECURE: solo informa y evita gastar CPU ejecutando OCR.
     */
    private fun isLikelyBlockedFrame(bitmap: Bitmap): Boolean {
        if (bitmap.width < 2 || bitmap.height < 2) return false
        val cols = 20
        val rows = 32
        var sampled = 0
        var nearBlack = 0
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                // Evita la franja de estado, que puede ser negra por diseño.
                val x = ((col + 0.5f) * bitmap.width / cols).toInt().coerceIn(0, bitmap.width - 1)
                val y = (bitmap.height * (0.06f + row * 0.92f / rows)).toInt().coerceIn(0, bitmap.height - 1)
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xff
                val g = (pixel shr 8) and 0xff
                val b = pixel and 0xff
                sampled++
                if (r <= 8 && g <= 8 && b <= 8) nearBlack++
            }
        }
        return sampled > 0 && nearBlack.toFloat() / sampled >= 0.98f
    }

    /** Muestra qué está haciendo PLUMI: texto en la notificación y un símbolo en la bolita. */
    private fun status(text: String, symbol: String? = null) {
        if (text != lastStatus) {
            lastStatus = text
            getSystemService(NotificationManager::class.java).notify(1, notification(text))
        }
        if (symbol != null) overlay?.setLabel(symbol)
    }

    private suspend fun watch() {
        var previous: IntArray? = null
        var done: IntArray? = null     // pantalla limpia ya procesada
        var shown: IntArray? = null    // pantalla con los recuadros encima
        var noFrame = 0
        status(getString(R.string.svc_active), "P")
        while (currentCoroutineContext().isActive) {
            delay(450)
            val o = overlay ?: return
            if (paused) { previous = null; done = null; shown = null; status(getString(R.string.svc_paused), "II"); continue }
            try {
                val bmp = withContext(Dispatchers.Default) { frame() }
                if (bmp == null) {
                    noFrame++
                    if (noFrame >= 3) status(getString(R.string.svc_noframe), "?")
                    continue
                }
                noFrame = 0

                // Algunas apps protegen toda su ventana (por ejemplo, con FLAG_SECURE).
                // En ese caso MediaProjection puede entregar una imagen completamente negra.
                if (isLikelyBlockedFrame(bmp)) {
                    blackFrameStreak++
                    if (blackFrameStreak >= 2) {
                        o.clear()
                        previous = null
                        done = null
                        shown = null
                        o.setBusy(false)
                        status(getString(R.string.svc_black), "■")
                        delay(900)
                    }
                    continue
                } else {
                    blackFrameStreak = 0
                }

                if (o.hasBubbles) {
                    val now = signature(bmp, o.covered())
                    val ref = shown
                    if (ref == null) shown = now
                    else if (changed(ref, now)) { o.clear(); shown = null; previous = null; done = null }
                    continue
                }
                val now = signature(bmp, listOf(o.buttonRect()))
                val stable = previous?.let { !changed(it, now) } == true
                previous = now
                if (!stable) { status(getString(R.string.svc_waiting), "P"); continue }
                if (done?.let { !changed(it, now) } == true) continue

                o.setBusy(true)
                status(getString(R.string.svc_busy), "…")
                val result = engine!!.process(bmp, listOf(o.buttonRect()))
                o.setBusy(false)
                // Si el usuario avanzó mientras se traducía, se descarta el resultado.
                val after = withContext(Dispatchers.Default) { frame() } ?: continue
                if (paused || changed(now, signature(after, listOf(o.buttonRect())))) continue
                done = now
                o.show(result)
                shown = null
                status(engine!!.info, if (result.isEmpty()) "0" else "✓")
                delay(400)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                o.setBusy(false)
                status(getString(R.string.svc_error, e.message ?: ""), "!")
                delay(5000)
            }
        }
    }

    private fun notification(text: String): Notification {
        val stop = PendingIntent.getService(
            this, 0, Intent(this, CaptureService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, "plumi")
            .setSmallIcon(R.drawable.ic_stat_plumi)
            .setContentTitle(getString(R.string.svc_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(stop)
            .setOngoing(true)
            .build()
    }

    private fun startInForeground() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("plumi", getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        )
        val n = notification(getString(R.string.svc_starting))
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else startForeground(1, n)
    }

    override fun onDestroy() {
        val running = loop
        scope.cancel()
        overlay?.destroy()
        overlay = null
        display?.release()
        reader?.close()
        reader = null
        projection?.stop()
        projection = null
        val e = engine
        if (running == null) e?.close() else running.invokeOnCompletion { e?.close() }
        super.onDestroy()
    }

    companion object {
        const val STOP = "plumi.STOP"
        const val CODE = "code"
        const val DATA = "data"
        const val SOURCE = "source"
        const val TARGET = "target"
        const val WIFI = "wifi"
    }
}
