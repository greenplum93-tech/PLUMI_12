package com.plumi.translator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

data class Bubble(val box: Rect, val original: String, val translated: String, val background: Int = android.graphics.Color.WHITE, val foreground: Int = android.graphics.Color.BLACK)

/** OCR + detección de idioma + traducción. Usar desde una sola corrutina a la vez. */
class PlumiEngine(private val ctx: Context, private val source: String, private val target: String, private val wifiOnly: Boolean) {

    private val recognizers = mutableMapOf<String, TextRecognizer>()
    private val translators = mutableMapOf<String, Translator>()
    private val ready = mutableSetOf<String>()
    private val cache = LruCache<String, String>(500)
    private val memory = LruCache<String, String>(2000)
    private val identifier = LanguageIdentification.getClient()

    /** Resumen de lo último que pasó, para mostrarlo al usuario. */
    var info: String = ""
        private set

    private class Block(val box: Rect, val text: String)

    private fun recognizer(script: String) = recognizers.getOrPut(script) {
        TextRecognition.getClient(
            when (script) {
                "ja" -> JapaneseTextRecognizerOptions.Builder().build()
                "ko" -> KoreanTextRecognizerOptions.Builder().build()
                "zh" -> ChineseTextRecognizerOptions.Builder().build()
                "deva" -> DevanagariTextRecognizerOptions.Builder().build()
                else -> TextRecognizerOptions.DEFAULT_OPTIONS
            }
        )
    }

    private suspend fun read(bitmap: Bitmap, script: String): List<Block> =
        recognizer(script).process(InputImage.fromBitmap(bitmap, 0)).await().textBlocks.mapNotNull { b ->
            val box = b.boundingBox ?: return@mapNotNull null
            // Japonés y chino no separan palabras con espacios.
            val joiner = if (script == "ja" || script == "zh") "" else " "
            val text = b.lines.joinToString(joiner) { it.text }.trim()
            if (text.count { it.isLetter() } < (if (script == "ja" || script == "zh" || script == "ko") 1 else 2)) null else Block(box, text)
        }

    /** Amplía capturas pequeñas y mejora el contraste sin modificar la captura original. */
    private fun enhanceForOcr(source: Bitmap): Bitmap {
        val maxSide = maxOf(source.width, source.height)
        val scale = minOf(2f, 3200f / maxSide.toFloat()).coerceAtLeast(1f)
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        val enlarged = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(enlarged)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        // Un contraste moderado ayuda con letras finas sin invertir los colores.
        val contrast = 1.25f
        val offset = 128f * (1f - contrast)
        val matrix = ColorMatrix().apply {
            setSaturation(0f)
            postConcat(ColorMatrix(floatArrayOf(
                contrast, 0f, 0f, 0f, offset,
                0f, contrast, 0f, 0f, offset,
                0f, 0f, contrast, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(source, null, Rect(0, 0, width, height), paint)
        return enlarged
    }

    private fun quality(blocks: List<Block>): Int {
        val letters = blocks.sumOf { block -> block.text.count { it.isLetter() } }
        return letters * 3 + blocks.size * 8
    }

    /** Primero prueba la captura normal; si parece pobre, repite con imagen ampliada y contrastada. */
    private suspend fun readBest(bitmap: Bitmap, script: String): List<Block> {
        val normal = read(bitmap, script)
        val letters = normal.sumOf { it.text.count { c -> c.isLetter() } }
        if (!Prefs.elite(ctx) && letters >= 14 && normal.size >= 1) return normal

        val enhanced = enhanceForOcr(bitmap)
        return try {
            val improved = read(enhanced, script)
            if (quality(improved) > quality(normal)) {
                // Las coordenadas se devuelven al tamaño original de pantalla.
                val sx = bitmap.width.toFloat() / enhanced.width
                val sy = bitmap.height.toFloat() / enhanced.height
                improved.map { block ->
                    val r = Rect(block.box)
                    r.set(
                        (r.left * sx).toInt(), (r.top * sy).toInt(),
                        (r.right * sx).toInt(), (r.bottom * sy).toInt()
                    )
                    Block(r, block.text)
                }
            } else normal
        } finally {
            enhanced.recycle()
        }
    }

    private fun isKana(c: Char) = c in '぀'..'ヿ'
    private fun isHangul(c: Char) = c in '가'..'힣'
    private fun isHan(c: Char) = c in '一'..'鿿'

    private fun score(blocks: List<Block>, script: String): Int {
        val text = blocks.joinToString("") { it.text }
        return when (script) {
            // Kana es una señal fuerte de japonés; kanji por sí solos son ambiguos.
            "ja" -> text.count(::isKana) * 5 + if (text.any(::isKana)) text.count(::isHan) else 0
            "ko" -> text.count(::isHangul) * 4
            "zh" -> if (text.any(::isKana)) 0 else text.count(::isHan) * 3
            "deva" -> text.count { it in 'ऀ'..'ॿ' } * 4
            else -> text.count { it.isLetter() && it.code < 0x250 }
        }
    }

    /** En modo automático prueba los cuatro alfabetos y se queda con el mejor. */
    private suspend fun detect(bitmap: Bitmap): Pair<String, List<Block>> {
        if (source != AUTO) {
            val script = when (source) {
                "ja", "ko", "zh" -> source
                "hi", "mr" -> "deva"
                else -> "latin"
            }
            return script to readBest(bitmap, script)
        }
        val latin = readBest(bitmap, "latin")
        if (!Prefs.elite(ctx) && latin.sumOf { b -> b.text.count { it.isLetter() } } >= 25) return "latin" to latin
        return (listOf("latin" to latin) + listOf("ja", "ko", "zh", "deva").map { it to readBest(bitmap, it) })
            .maxBy { score(it.second, it.first) }
    }

    private suspend fun language(script: String, blocks: List<Block>): String {
        if (source != AUTO) return source
        if (script == "deva") {
            // El devanagari sirve para hindi y maratí; el identificador decide cuál.
            val tag = identifier.identifyLanguage(blocks.joinToString(" ") { it.text }).await()
            return if (tag.substringBefore('-') == "mr") "mr" else "hi"
        }
        if (script != "latin") return script
        val tag = identifier.identifyLanguage(blocks.joinToString(" ") { it.text.lowercase() }).await()
        val code = tag.substringBefore('-')
        return if (code == "und" || TranslateLanguage.fromLanguageTag(code) == null) "en" else code
    }

    private suspend fun translator(from: String): Translator {
        val t = translators.getOrPut(from) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(requireNotNull(TranslateLanguage.fromLanguageTag(from)))
                    .setTargetLanguage(requireNotNull(TranslateLanguage.fromLanguageTag(target)))
                    .build()
            )
        }
        if (from !in ready) {
            val conditions = DownloadConditions.Builder().apply { if (wifiOnly) requireWifi() }.build()
            t.downloadModelIfNeeded(conditions).await()
            ready.add(from)
        }
        return t
    }

    suspend fun process(bitmap: Bitmap, ignore: List<Rect> = emptyList()): List<Bubble> {
        val (script, all) = detect(bitmap)
        val blocks = arrange(all.filter { b -> ignore.none { Rect.intersects(it, b.box) } }, script)
        if (blocks.isEmpty()) {
            info = if (all.isEmpty()) ctx.getString(R.string.info_none) else ctx.getString(R.string.info_only_button)
            return emptyList()
        }
        val from = language(script, blocks)
        if (from == target) {
            info = ctx.getString(R.string.info_same, from)
            return emptyList()
        }
        val t = translator(from)
        val glossary = Prefs.glossary(ctx).lines().mapNotNull { line ->
            val pair = line.split("=", limit = 2)
            if (pair.size == 2 && pair[0].isNotBlank() && pair[1].isNotBlank()) pair[0].trim() to pair[1].trim() else null
        }
        val out = mutableListOf<Bubble>()
        // Translate bounded batches to avoid overwhelming the local model.
        for (batch in blocks.chunked(4)) {
            out += coroutineScope {
                batch.map { b -> async {
                    val input = normalizeCase(b.text)
                    val key = "$from|$target|$input"
                    val tr = memory.get(key) ?: cache.get(key) ?: t.translate(input).await().also {
                        cache.put(key, it); memory.put(key, it)
                    }
                    var corrected = tr
                    for ((term, replacement) in glossary) {
                        if (!input.contains(term, ignoreCase = true)) continue
                        val termKey = "g|$from|$target|$term"
                        val machineTerm = memory.get(termKey) ?: t.translate(term).await().also { memory.put(termKey, it) }
                        if (machineTerm.isNotBlank()) corrected = replaceTerm(corrected, machineTerm, replacement)
                        corrected = replaceTerm(corrected, term, replacement)
                    }
                    val bg = sampleBackground(bitmap, b.box)
                    val fg = if (android.graphics.Color.luminance(bg) > 0.45f) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    Bubble(b.box, b.text, corrected, bg, fg)
                } }.awaitAll()
            }
        }
        info = ctx.getString(R.string.info_done, out.size, from, target)
        return out
    }

    /** Los cómics suelen ir en MAYÚSCULAS y eso empeora la traducción: solo en ese caso se pasa a minúsculas. */
    private fun normalizeCase(text: String): String {
        val letters = text.filter { it.isLetter() }
        if (letters.length < 4) return text
        val upper = letters.count { it.isUpperCase() }
        return if (upper.toFloat() / letters.length >= 0.8f) text.lowercase() else text
    }

    /** Reemplazo del glosario: solo palabras completas y nunca términos demasiado cortos. */
    private fun replaceTerm(text: String, term: String, replacement: String): String {
        val latin = term.all { it.code < 0x250 }
        if (term.length < (if (latin) 3 else 2)) return text
        return if (latin) {
            val pattern = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(term) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
            text.replace(pattern, Regex.escapeReplacement(replacement))
        } else text.replace(term, replacement)
    }

    private fun arrange(blocks: List<Block>, script: String): List<Block> {
        val ordered = blocks.sortedWith(compareBy<Block> { it.box.top / 48 }.thenBy { if (script == "ja") -it.box.right else it.box.left })
        if (!Prefs.novel(ctx)) return ordered
        val result = mutableListOf<Block>()
        for (b in ordered) {
            val last = result.lastOrNull()
            if (last != null && b.box.top >= last.box.top && b.box.top - last.box.bottom in -4..24 &&
                kotlin.math.abs(b.box.left - last.box.left) < 32 && last.text.length + b.text.length < 900) {
                result[result.lastIndex] = Block(Rect(last.box).apply { union(b.box) }, last.text + " " + b.text)
            } else result.add(b)
        }
        return result
    }

    private fun sampleBackground(bitmap: Bitmap, box: Rect): Int {
        val samples = mutableListOf<Int>()
        for (i in 0..8) {
            val x = (box.left + box.width() * i / 8).coerceIn(0, bitmap.width - 1)
            for (y in listOf(box.top - 2, box.bottom + 2)) samples.add(bitmap.getPixel(x, y.coerceIn(0, bitmap.height - 1)))
        }
        return samples.sortedBy { android.graphics.Color.luminance(it) }[samples.size / 2] or 0xff000000.toInt()
    }

    fun close() {
        recognizers.values.forEach { it.close() }
        translators.values.forEach { it.close() }
        identifier.close()
    }

    companion object { const val AUTO = "auto" }
}
