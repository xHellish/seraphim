package app.seraphimvision.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechSplitTest {
    @Test
    fun joinsHyphenatedLineBreaksAndWhitespace() {
        val chunks = PdfRepository.splitForSpeech("Una pala-\nbra   cortada.\n\nOtra frase.")
        assertEquals(listOf("Una palabra cortada. Otra frase."), chunks)
    }

    @Test
    fun emptyTextGivesNoChunks() {
        assertTrue(PdfRepository.splitForSpeech(" \n\t ").isEmpty())
    }

    @Test
    fun longTextIsSplitUnderTheLimitWithoutLosingWords() {
        val sentence = "Esta es una oración de prueba bastante normal. "
        val text = sentence.repeat(40) + "x".repeat(10) + " " + "palabra ".repeat(120)
        val chunks = PdfRepository.splitForSpeech(text)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 400 })
        val original = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val rebuilt = chunks.joinToString(" ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        assertEquals(original, rebuilt)
    }
}
