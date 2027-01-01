package oolong.client.ui.main.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import kotlinx.collections.immutable.toImmutableList
import oolong.client.model.VisitedForum
import oolong.client.testing.LegacyAppRule
import oolong.client.testing.ScreenshotFrame
import oolong.client.ui.designsystem.ContextMenuHost
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+w393dp-h851dp-xxhdpi")
class RecentForumsTest {
    @get:Rule
    val legacyApp = LegacyAppRule()

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a long press offers to delete the visit, and the forums after it move up`() {
        val opened = mutableListOf<String>()
        var visited by mutableStateOf((1..7).map { VisitedForum("第$it", "第${it}吧", "", visitId = it.toLong()) })
        composeRule.setContent {
            ScreenshotFrame {
                ContextMenuHost {
                    val scope = rememberCoroutineScope()
                    RecentForums(
                        visited = visited.toImmutableList(),
                        expansion = remember { RecentForumsExpansion(scope) },
                        columns = 5,
                        onOpen = { opened += it.name },
                        onForget = { forum -> visited = visited - forum },
                    )
                }
            }
        }

        composeRule.onNodeWithText("第2").performTouchInput { longClick() }
        composeRule.onNodeWithText("删除浏览记录").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("第2").assertCountEquals(0)
        assertEquals(emptyList(), opened)
        // The first of the next row now ends the first one
        fun top(name: String) = composeRule.onNodeWithText(name).fetchSemanticsNode().boundsInRoot.top
        assertEquals(top("第1"), top("第6"))

        composeRule.onNodeWithText("第3").performClick()
        assertEquals(listOf("第3"), opened)
    }
}
