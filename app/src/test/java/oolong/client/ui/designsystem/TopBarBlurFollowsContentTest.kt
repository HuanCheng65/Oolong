package oolong.client.ui.designsystem

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import oolong.client.testing.LegacyAppRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A list scrolled inside one item taller than the screen, so nothing but its position changes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopBarBlurFollowsContentTest {
    @get:Rule
    val legacyApp = LegacyAppRule()

    @get:Rule
    val composeRule = createComposeRule()

    private val page = PageScrollState()
    private val edge = GlassTopBarEdge()
    private val list = LazyListState()
    private var outside = 0

    private fun show() {
        composeRule.setContent {
            CompositionLocalProvider(LocalPageScroll provides page) {
                Box(Modifier.size(200.dp).drawBehind { outside++ }) {
                    Box(Modifier.redrawnForTopBar(edge, page)) {
                        LazyColumn(Modifier.pageScroll(list), list) {
                            items(3) { Box(Modifier.fillMaxWidth().height(2000.dp).drawBehind { drawRect(Color.Red) }) }
                        }
                    }
                }
            }
        }
        draw()
    }

    /** Draws a frame: a test's window draws only when it is asked for a picture. */
    private fun draw() {
        composeRule.waitForIdle()
        composeRule.onRoot().captureToImage()
    }

    @Test
    fun `the content is drawn again each time it moves, and only it`() {
        show()
        repeat(3) {
            val before = edge.contentDraws
            val outsideBefore = outside
            composeRule.runOnIdle { runBlocking { list.scrollBy(30f) } }
            draw()
            assertTrue(edge.contentDraws > before, "drawn ${edge.contentDraws} times, $before before the scroll")
            assertEquals(outsideBefore, outside)
        }
    }

    @Test
    fun `the content is not drawn again while it is still`() {
        show()
        val before = edge.contentDraws
        composeRule.mainClock.advanceTimeBy(500)
        draw()
        assertEquals(before, edge.contentDraws)
    }
}
