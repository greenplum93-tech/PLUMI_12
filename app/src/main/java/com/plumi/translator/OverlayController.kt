package com.plumi.translator

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/** Una ventana por globo, más el botón flotante. */
class OverlayController(private val context: Context, onToggle: () -> Unit, onStop: () -> Unit) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val bubbles = mutableListOf<Pair<View, Rect>>()
    private val density = context.resources.displayMetrics.density
    private val buttonSize = (52 * density).toInt()
    private val buttonY = (160 * density).toInt()

    private val button = TextView(context).apply {
        text = "P"
        textSize = 20f
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#211426"))
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#A8C66C"))
        }
        setOnClickListener { onToggle() }
        setOnLongClickListener { onStop(); true }
    }

    init {
        wm.addView(button, params(0, buttonY, buttonSize, buttonSize))
    }

    private fun params(x: Int, y: Int, w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).also {
        it.gravity = Gravity.TOP or Gravity.LEFT
        it.x = x
        it.y = y
        if (Build.VERSION.SDK_INT >= 28) {
            it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    fun setLabel(label: String) { button.text = label }
    fun setPaused(paused: Boolean) { button.text = if (paused) "II" else "P" }
    fun setBusy(busy: Boolean) { button.alpha = if (busy) 0.5f else 1f }

    fun show(items: List<Bubble>) {
        clear()
        items.forEach { item ->
            val pad = (4 * density).toInt()
            val box = Rect(item.box).apply { inset(-pad, -pad) }
            val view = TextView(context).apply {
                text = item.translated
                gravity = Gravity.CENTER
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                setTextColor(item.foreground)
                background = GradientDrawable().apply {
                    cornerRadius = 8 * density
                    setColor(item.background)
                }
                setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
                setAutoSizeTextTypeUniformWithConfiguration(5, 26, 1, TypedValue.COMPLEX_UNIT_SP)
                // Tocar un recuadro lo oculta y deja ver el original.
                setOnClickListener { it.visibility = View.INVISIBLE }
            }
            wm.addView(view, params(box.left, box.top, box.width(), box.height()))
            bubbles.add(view to box)
        }
    }

    fun clear() {
        bubbles.forEach { wm.removeView(it.first) }
        bubbles.clear()
    }

    val hasBubbles get() = bubbles.isNotEmpty()
    fun buttonRect() = Rect(0, buttonY, buttonSize, buttonY + buttonSize)
    fun covered(): List<Rect> = bubbles.map { it.second } + buttonRect()

    fun destroy() {
        clear()
        wm.removeView(button)
    }
}
