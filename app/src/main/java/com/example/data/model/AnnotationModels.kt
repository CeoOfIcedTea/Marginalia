package com.example.data.model

import java.util.UUID

enum class MarkupTool(val displayName: String) {
    READ("Select"),
    PEN("Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser")
}

/**
 * Normalized point in [0f..1f] relative to its drawing surface (page or sticky note canvas),
 * so strokes stay aligned across orientation changes and window resizing.
 */
data class StrokePoint(
    val x: Float,
    val y: Float
)

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<StrokePoint>,
    val colorArgb: Long,
    val widthDp: Float,
    val isHighlighter: Boolean = false,
    val isStraightLine: Boolean = false,
    val isDpSpace: Boolean = false,
    val opacity: Float = if (isHighlighter) 0.36f else 1f
)

data class NoteTextHighlightSpan(
    val start: Int,
    val end: Int,
    val colorArgb: Long = AnnotationPalettes.highlighterColors.first(),
    val opacity: Float = 0.46f
)

data class StickyNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val text: String = "",
    val xFrac: Float = 0.08f,
    val yFrac: Float = 0.22f,
    val widthDp: Float = 220f,
    val heightDp: Float = 220f,
    val zoom: Float = 1f,
    val isCollapsed: Boolean = false,
    val isDrawMode: Boolean = false,
    val isStraightDrawMode: Boolean = false,
    val bgColorArgb: Long = AnnotationPalettes.noteBackgrounds.first(),
    val textColorArgb: Long = AnnotationPalettes.noteTextColors.first(),
    val penColorArgb: Long = AnnotationPalettes.penColors.first(),
    val highlighterColorArgb: Long = AnnotationPalettes.highlighterColors.first(),
    val penWidthDp: Float = 3f,
    val highlighterWidthDp: Float = 14f,
    val noteOpacity: Float = 0.91f,
    val penOpacity: Float = 1f,
    val highlighterOpacity: Float = 0.42f,
    val strokes: List<DrawingStroke> = emptyList(),
    val textHighlights: List<NoteTextHighlightSpan> = emptyList()
)

data class TextHighlight(
    val id: String = UUID.randomUUID().toString(),
    val textSnippet: String,
    val colorArgb: Long = AnnotationPalettes.highlighterColors.first(),
    val opacity: Float = 0.42f
)

data class BookPageAnnotations(
    val strokes: List<DrawingStroke> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val highlights: List<TextHighlight> = emptyList()
) {
    val isEmpty: Boolean
        get() = strokes.isEmpty() && stickyNotes.isEmpty() && highlights.isEmpty()
}

object AnnotationPalettes {
    val noteBackgrounds: List<Long> = listOf(
        0xFFFFF3A1L, // Classic Canary
        0xFFFFD8B1L, // Warm Peach
        0xFFCFF3D2L, // Sage Mint
        0xFFCBE7FFL, // Soft Sky
        0xFFE6D6FFL, // Pale Lavender
        0xFFFFD1DCL, // Soft Rose
        0xFFF7F2E8L, // Warm Ivory
        0xFF2B2B2EL  // Charcoal Night
    )

    val noteTextColors: List<Long> = listOf(
        0xFF1E1A16L, // Espresso Ink
        0xFF3E454CL, // Slate Gray
        0xFF1A3A75L, // Deep Navy
        0xFF7B1F2AL, // Burgundy
        0xFF1D5236L, // Forest Green
        0xFFF5F3EEL  // Crisp White
    )

    val penColors: List<Long> = listOf(
        0xFF1A1A1AL, // Ink Black
        0xFFC62828L, // Crimson
        0xFF1565C0L, // Cobalt Blue
        0xFF2E7D32L, // Emerald
        0xFFE65100L, // Burnt Amber
        0xFF6A1B9AL, // Royal Violet
        0xFFF5F5F5L  // White Ink
    )

    val highlighterColors: List<Long> = listOf(
        0xFFFFE54CL, // Yellow Highlighter
        0xFF8CFF7FL, // Lime Highlighter
        0xFFFFB27FL, // Peach Orange
        0xFF7FE6FFL, // Cyan Highlighter
        0xFFFF9ECBL, // Pink Highlighter
        0xFFD5B5FFL  // Lavender Highlighter
    )

    val penWidthsDp: List<Float> = listOf(2f, 3.8f, 6.5f, 10f)
    val highlighterWidthsDp: List<Float> = listOf(12f, 18f, 26f, 34f)
}
