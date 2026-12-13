package com.plumi.translator

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@Suppress("DEPRECATION")
private fun load(context: Context, uri: Uri): Bitmap =
    if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // Limita imágenes enormes (tiras largas) para no agotar la memoria.
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 4096) d.setTargetSampleSize((longest + 4095) / 4096)
        }
    } else MediaStore.Images.Media.getBitmap(context.contentResolver, uri)

@Composable
fun GalleryTest(source: String, target: String, wifiOnly: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            output = context.getString(R.string.gallery_reading)
            val engine = PlumiEngine(context, source, target, wifiOnly)
            output = try {
                val bitmap = withContext(Dispatchers.IO) { load(context, uri) }
                val result = engine.process(bitmap)
                if (result.isEmpty()) engine.info
                else engine.info + "\n\n" + result.joinToString("\n\n") { "${it.original}\n→ ${it.translated}" }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.getString(R.string.gallery_error, e.message ?: "")
            } finally {
                engine.close()
                busy = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        ) { Text(stringResource(R.string.test_image)) }
        if (output.isNotEmpty()) Text(output)
    }
}
