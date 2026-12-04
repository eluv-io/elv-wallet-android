package app.eluvio.wallet.screens.property.rows

import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.entities.v2.CardSize
import org.junit.Test
import kotlin.test.assertEquals

class GridRowsTest {
    @Test
    fun `landscape columns are the window over the target width, rounded`() {
        // 1920 / 250, 300, 400, 500, 550 = 7.68, 6.4, 4.8, 3.84, 3.49
        assertEquals(
            listOf(8, 6, 5, 4, 3),
            CardSize.entries.map { webGridColumns(it, AspectRatio.WIDE, 1920f) }
        )
    }

    @Test
    fun `mixed sections count columns like landscape`() {
        assertEquals(5, webGridColumns(CardSize.MEDIUM, forcedAspectRatio = null, 1920f))
    }

    @Test
    fun `square and portrait target two thirds of the width`() {
        // 1920 / (400 * 2/3) = 7.2, 1920 / (500 * 2/3) = 5.76
        assertEquals(7, webGridColumns(CardSize.MEDIUM, AspectRatio.SQUARE, 1920f))
        assertEquals(6, webGridColumns(CardSize.LARGE, AspectRatio.POSTER, 1920f))
    }

    @Test
    fun `targets are capped at three quarters of the window`() {
        // 0.75 * 600 = 450 < 550, and 600 / 450 rounds to 1
        assertEquals(1, webGridColumns(CardSize.EXTRA_LARGE, AspectRatio.WIDE, 600f))
    }

    @Test
    fun `narrow windows get one column`() {
        assertEquals(1, webGridColumns(CardSize.EXTRA_SMALL, AspectRatio.WIDE, 499f))
    }

    @Test
    fun `rows take as many cards as fit`() {
        // 3 * 100 + 2 * 10 = 320 fits, a 4th card would need 430
        assertEquals(
            listOf(0..2, 3..5, 6..6),
            packRows(List(7) { 100 }, rowWidth = 420, spacing = 10)
        )
    }

    @Test
    fun `a card that exactly fits stays in the row`() {
        assertEquals(listOf(0..1), packRows(listOf(100, 100), rowWidth = 210, spacing = 10))
    }

    @Test
    fun `narrower cards share a row with more cards`() {
        // 160 + 10 + 90 + 10 + 90 = 360, the 160 after that doesn't fit
        assertEquals(
            listOf(0..2, 3..4),
            packRows(listOf(160, 90, 90, 160, 90), rowWidth = 400, spacing = 10)
        )
    }

    @Test
    fun `a card wider than the row gets its own row`() {
        assertEquals(
            listOf(0..0, 1..1, 2..2),
            packRows(listOf(100, 500, 100), rowWidth = 300, spacing = 10)
        )
    }

    @Test
    fun `no cards, no rows`() {
        assertEquals(emptyList(), packRows(emptyList(), rowWidth = 300, spacing = 10))
    }
}
