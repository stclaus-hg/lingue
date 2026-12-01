package lingue.ui

import lingue.core.Word
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class WordSearchTest {

    private var nextId = 1L

    private fun word(term: String, translation: String, example: String? = null) =
        Word(id = nextId++, term = term, translation = translation, example = example, createdAt = Instant.EPOCH)

    private val getInTouch = word("to get in touch", "связаться")
    private val keepInTouch = word("to keep in touch", "быть на связи")
    private val passionate = word("to be passionate about", "быть увлечённым чем-то")
    private val besides = word("besides", "кроме того, к тому же", "It's too late to deploy. Besides, it's Friday.")
    private val all = listOf(getInTouch, keepInTouch, passionate, besides)

    private fun search(query: String) = filterWords(all, query)

    @Test
    fun `an empty query keeps the whole list`() {
        assertEquals(all, search(""))
        assertEquals(all, search("   "))
    }

    @Test
    fun `any part of the English term matches`() {
        assertEquals(listOf(getInTouch, keepInTouch), search("touch"))
    }

    @Test
    fun `any part of the translation matches`() {
        assertEquals(listOf(besides), search("к тому"))
    }

    @Test
    fun `case does not matter`() {
        assertEquals(listOf(getInTouch, keepInTouch), search("TOUCH"))
        assertEquals(listOf(besides), search("КРОМЕ"))
    }

    @Test
    fun `surrounding spaces are ignored`() {
        assertEquals(listOf(besides), search("  besides "))
    }

    @Test
    fun `yo and ye are the same letter`() {
        // Russian is mostly typed without ё; the stored translation may have it.
        assertEquals(listOf(passionate), search("увлечен"))
        assertEquals(listOf(besides), search("кромё"))
    }

    @Test
    fun `the example is not searched`() {
        // "Friday" appears only in the example of besides.
        assertEquals(emptyList(), search("friday"))
    }
}
