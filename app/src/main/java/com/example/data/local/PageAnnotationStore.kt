package com.example.data.local

import android.content.Context
import com.example.data.model.BookPageAnnotations
import com.example.data.model.DrawingStroke
import com.example.data.model.StickyNote
import com.example.data.model.StrokePoint
import com.example.data.model.TextHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local JSON persistence for per-book, per-page sticky notes,
 * freehand markup/highlighter strokes, and text highlights.
 * Avoids risking Room schema migrations on existing user libraries.
 */
class PageAnnotationStore(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "annotations").apply {
        if (!exists()) mkdirs()
    }

    private fun bookFile(bookId: Long): File = File(dir, "book_${bookId}.json")

    suspend fun loadForBook(bookId: Long): Map<Int, BookPageAnnotations> = withContext(Dispatchers.IO) {
        val file = bookFile(bookId)
        if (!file.exists()) return@withContext emptyMap()
        runCatching {
            val root = JSONObject(file.readText())
            val map = mutableMapOf<Int, BookPageAnnotations>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val pageIdx = key.toIntOrNull() ?: continue
                val obj = root.optJSONObject(key) ?: continue
                val parsed = decodePageAnnotations(obj)
                if (!parsed.isEmpty) {
                    map[pageIdx] = parsed
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun saveForBook(bookId: Long, pages: Map<Int, BookPageAnnotations>) = withContext(Dispatchers.IO) {
        runCatching {
            val file = bookFile(bookId)
            val nonEmpty = pages.filterValues { !it.isEmpty }
            if (nonEmpty.isEmpty()) {
                if (file.exists()) file.delete()
                return@runCatching
            }
            val root = JSONObject()
            for ((pageIdx, ann) in nonEmpty) {
                root.put(pageIdx.toString(), encodePageAnnotations(ann))
            }
            val tmp = File(dir, "book_${bookId}.json.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(file)) {
                file.writeText(root.toString())
                tmp.delete()
            }
        }
    }

    private fun encodePageAnnotations(ann: BookPageAnnotations): JSONObject = JSONObject().apply {
        put("strokes", JSONArray().apply { ann.strokes.forEach { put(encodeStroke(it)) } })
        put("stickyNotes", JSONArray().apply { ann.stickyNotes.forEach { put(encodeStickyNote(it)) } })
        put("highlights", JSONArray().apply { ann.highlights.forEach { put(encodeHighlight(it)) } })
    }

    private fun decodePageAnnotations(obj: JSONObject): BookPageAnnotations {
        val strokes = mutableListOf<DrawingStroke>()
        obj.optJSONArray("strokes")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { strokes.add(decodeStroke(it)) }
            }
        }
        val notes = mutableListOf<StickyNote>()
        obj.optJSONArray("stickyNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { notes.add(decodeStickyNote(it)) }
            }
        }
        val highlights = mutableListOf<TextHighlight>()
        obj.optJSONArray("highlights")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { highlights.add(decodeHighlight(it)) }
            }
        }
        return BookPageAnnotations(strokes = strokes, stickyNotes = notes, highlights = highlights)
    }

    private fun encodeStroke(s: DrawingStroke): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("color", s.colorArgb)
        put("width", s.widthDp.toDouble())
        put("hl", s.isHighlighter)
        put("straight", s.isStraightLine)
        put("dpSpace", s.isDpSpace)
        put("op", s.opacity.toDouble())
        put("pts", JSONArray().apply {
            s.points.forEach { p ->
                put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
            }
        })
    }

    private fun decodeStroke(obj: JSONObject): DrawingStroke {
        val pts = mutableListOf<StrokePoint>()
        obj.optJSONArray("pts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i) ?: continue
                if (pair.length() >= 2) {
                    pts.add(StrokePoint(pair.optDouble(0, 0.0).toFloat(), pair.optDouble(1, 0.0).toFloat()))
                }
            }
        }
        val isHl = obj.optBoolean("hl", false)
        return DrawingStroke(
            id = obj.optString("id"),
            points = pts,
            colorArgb = obj.optLong("color", 0xFF1A1A1AL),
            widthDp = obj.optDouble("width", 3.5).toFloat(),
            isHighlighter = isHl,
            isStraightLine = obj.optBoolean("straight", false),
            isDpSpace = obj.optBoolean("dpSpace", false),
            opacity = obj.optDouble("op", if (isHl) 0.36 else 1.0).toFloat().coerceIn(0.05f, 1.0f)
        )
    }

    private fun encodeStickyNote(n: StickyNote): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("title", n.title)
        put("text", n.text)
        put("x", n.xFrac.toDouble())
        put("y", n.yFrac.toDouble())
        put("w", n.widthDp.toDouble())
        put("h", n.heightDp.toDouble())
        put("zoom", n.zoom.toDouble())
        put("collapsed", n.isCollapsed)
        put("draw", n.isDrawMode)
        put("straightDraw", n.isStraightDrawMode)
        put("bg", n.bgColorArgb)
        put("tc", n.textColorArgb)
        put("pc", n.penColorArgb)
        put("hc", n.highlighterColorArgb)
        put("pw", n.penWidthDp.toDouble())
        put("hw", n.highlighterWidthDp.toDouble())
        put("no", n.noteOpacity.toDouble())
        put("po", n.penOpacity.toDouble())
        put("ho", n.highlighterOpacity.toDouble())
        put("strokes", JSONArray().apply { n.strokes.forEach { put(encodeStroke(it)) } })
        put("textHighlights", JSONArray().apply {
            n.textHighlights.forEach { span ->
                put(JSONObject().apply {
                    put("s", span.start)
                    put("e", span.end)
                    put("c", span.colorArgb)
                    put("o", span.opacity.toDouble())
                })
            }
        })
    }

    private fun decodeStickyNote(obj: JSONObject): StickyNote {
        val strokes = mutableListOf<DrawingStroke>()
        obj.optJSONArray("strokes")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { strokes.add(decodeStroke(it)) }
            }
        }
        val textHighlights = mutableListOf<com.example.data.model.NoteTextHighlightSpan>()
        obj.optJSONArray("textHighlights")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val start = item.optInt("s", -1)
                val end = item.optInt("e", -1)
                if (start >= 0 && end > start) {
                    textHighlights.add(
                        com.example.data.model.NoteTextHighlightSpan(
                            start = start,
                            end = end,
                            colorArgb = item.optLong("c", 0xFFFFE54CL),
                            opacity = item.optDouble("o", 0.46).toFloat().coerceIn(0.05f, 1.0f)
                        )
                    )
                }
            }
        }
        return StickyNote(
            id = obj.optString("id"),
            title = obj.optString("title", ""),
            text = obj.optString("text", ""),
            xFrac = obj.optDouble("x", 0.08).toFloat().coerceIn(0f, 0.92f),
            yFrac = obj.optDouble("y", 0.22).toFloat().coerceIn(0.02f, 0.92f),
            widthDp = obj.optDouble("w", 220.0).toFloat().coerceIn(150f, 380f),
            heightDp = obj.optDouble("h", 220.0).toFloat().coerceIn(140f, 440f),
            zoom = obj.optDouble("zoom", 1.0).toFloat().coerceIn(0.7f, 2.5f),
            isCollapsed = obj.optBoolean("collapsed", false),
            isDrawMode = obj.optBoolean("draw", false),
            isStraightDrawMode = obj.optBoolean("straightDraw", false),
            bgColorArgb = obj.optLong("bg", 0xFFFFF3A1L),
            textColorArgb = obj.optLong("tc", 0xFF1E1A16L),
            penColorArgb = obj.optLong("pc", 0xFF1A1A1AL),
            highlighterColorArgb = obj.optLong("hc", 0xFFFFE54CL),
            penWidthDp = obj.optDouble("pw", 3.0).toFloat().coerceIn(1.5f, 12f),
            highlighterWidthDp = obj.optDouble("hw", 14.0).toFloat().coerceIn(8f, 34f),
            noteOpacity = obj.optDouble("no", 0.91).toFloat().coerceIn(0.15f, 1.0f),
            penOpacity = obj.optDouble("po", 1.0).toFloat().coerceIn(0.05f, 1.0f),
            highlighterOpacity = obj.optDouble("ho", 0.42).toFloat().coerceIn(0.05f, 1.0f),
            strokes = strokes,
            textHighlights = textHighlights
        )
    }

    private fun encodeHighlight(h: TextHighlight): JSONObject = JSONObject().apply {
        put("id", h.id)
        put("snippet", h.textSnippet)
        put("color", h.colorArgb)
        put("op", h.opacity.toDouble())
    }

    private fun decodeHighlight(obj: JSONObject): TextHighlight = TextHighlight(
        id = obj.optString("id"),
        textSnippet = obj.optString("snippet", ""),
        colorArgb = obj.optLong("color", 0xFFFFE54CL),
        opacity = obj.optDouble("op", 0.42).toFloat().coerceIn(0.05f, 1.0f)
    )
}
