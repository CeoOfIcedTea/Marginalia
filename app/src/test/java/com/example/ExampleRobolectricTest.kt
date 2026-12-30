package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `wiktionary parser extracts arabic to english definitions`() {
    val sampleWiktionaryJson = """
      {
        "ar": [
          {
            "partOfSpeech": "Noun",
            "definitions": [
              {
                "definition": "<b>book</b>; volume; written work",
                "examples": ["قرأتُ <a href=\"/wiki/كتاب\">كتاباً</a> مفيداً."]
              }
            ]
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.reader.DictionaryEngine.parseWiktionaryDefinitionResponse(
      queryWord = "كتاب",
      jsonBody = sampleWiktionaryJson,
      targetLanguage = com.example.reader.SupportedLanguage.ARABIC
    )
    org.junit.Assert.assertEquals("كتاب", parsed?.word)
    org.junit.Assert.assertEquals(com.example.reader.SupportedLanguage.ARABIC, parsed?.language)
    assertTrue(parsed?.englishTranslations?.firstOrNull()?.contains("book") == true)
  }

  @Test
  fun `arabic wiktionary parser extracts arabic to arabic definitions`() {
    val sampleJson = """
      {
        "ar": [
          {
            "partOfSpeech": "اسم",
            "definitions": [
              {
                "definition": "<b>صحف</b> مجموعة ومجلدة للقراءة",
                "examples": ["قرأت <i>كتاباً</i> نافعاً."]
              }
            ]
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.reader.DictionaryEngine.parseArabicWiktionaryResponse("كتاب", sampleJson)
    org.junit.Assert.assertEquals("كتاب", parsed?.word)
    org.junit.Assert.assertEquals("اسم", parsed?.partOfSpeech)
    org.junit.Assert.assertEquals("صحف مجموعة ومجلدة للقراءة", parsed?.definitions?.firstOrNull())
    org.junit.Assert.assertEquals("قرأت كتاباً نافعاً.", parsed?.example)
    org.junit.Assert.assertEquals(com.example.reader.DictionaryLookupMode.AR_TO_AR, parsed?.lookupMode)
    org.junit.Assert.assertEquals(com.example.reader.SupportedLanguage.ARABIC, parsed?.language)
  }

  @Test
  fun `page annotation store persists custom opacity for strokes, sticky notes, and highlights`() =
    kotlinx.coroutines.test.runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val store = com.example.data.local.PageAnnotationStore(context)
      val bookId = 987654L

      val pageAnn = com.example.data.model.BookPageAnnotations(
        strokes = listOf(
          com.example.data.model.DrawingStroke(
            id = "pen_1",
            points = listOf(com.example.data.model.StrokePoint(0.1f, 0.2f), com.example.data.model.StrokePoint(0.8f, 0.2f)),
            colorArgb = 0xFFC62828L,
            widthDp = 4f,
            isHighlighter = false,
            opacity = 0.55f
          ),
          com.example.data.model.DrawingStroke(
            id = "hl_1",
            points = listOf(com.example.data.model.StrokePoint(0.1f, 0.5f), com.example.data.model.StrokePoint(0.9f, 0.5f)),
            colorArgb = 0xFFFFE54CL,
            widthDp = 18f,
            isHighlighter = true,
            opacity = 0.24f
          )
        ),
        stickyNotes = listOf(
          com.example.data.model.StickyNote(
            id = "note_1",
            title = "Opaque test",
            text = "Annotated quote",
            noteOpacity = 0.48f,
            penOpacity = 0.72f,
            highlighterOpacity = 0.19f,
            strokes = listOf(
              com.example.data.model.DrawingStroke(
                id = "note_stroke_1",
                points = listOf(com.example.data.model.StrokePoint(10f, 10f), com.example.data.model.StrokePoint(40f, 20f)),
                colorArgb = 0xFF1565C0L,
                widthDp = 3f,
                isHighlighter = false,
                isDpSpace = true,
                opacity = 0.72f
              )
            ),
            textHighlights = listOf(
              com.example.data.model.NoteTextHighlightSpan(0, 9, 0xFF8CFF7FL, opacity = 0.19f)
            )
          )
        ),
        highlights = listOf(
          com.example.data.model.TextHighlight(
            id = "th_1",
            textSnippet = "Annotated",
            colorArgb = 0xFF7FE6FFL,
            opacity = 0.64f
          )
        )
      )

      store.saveForBook(bookId, mapOf(2 to pageAnn))
      val loaded = store.loadForBook(bookId)[2]!!

      org.junit.Assert.assertEquals(0.55f, loaded.strokes[0].opacity, 0.005f)
      org.junit.Assert.assertEquals(0.24f, loaded.strokes[1].opacity, 0.005f)
      val loadedNote = loaded.stickyNotes.single()
      org.junit.Assert.assertEquals(0.48f, loadedNote.noteOpacity, 0.005f)
      org.junit.Assert.assertEquals(0.72f, loadedNote.penOpacity, 0.005f)
      org.junit.Assert.assertEquals(0.19f, loadedNote.highlighterOpacity, 0.005f)
      org.junit.Assert.assertEquals(0.72f, loadedNote.strokes.single().opacity, 0.005f)
      org.junit.Assert.assertEquals(0.19f, loadedNote.textHighlights.single().opacity, 0.005f)
      org.junit.Assert.assertEquals(0.64f, loaded.highlights.single().opacity, 0.005f)
    }
}

