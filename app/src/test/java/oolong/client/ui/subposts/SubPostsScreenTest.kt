package oolong.client.ui.subposts

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import oolong.client.model.PostContent
import oolong.client.model.TextSpan
import oolong.client.testing.LegacyAppRule
import oolong.client.testing.ScreenshotFrame
import oolong.client.ui.designsystem.ContextMenuHost
import oolong.client.ui.thread.scrollOnceShown
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+w393dp-h851dp-xxhdpi")
class SubPostsScreenTest {
    @get:Rule
    val legacyApp = LegacyAppRule()

    @get:Rule
    val composeRule = createComposeRule()

    private val loaded = SubPostsPreviewData.loaded.let { it.copy(subPosts = it.subPosts.copy(hasMore = false)) }

    @Test
    fun `the floor menu copies a link to the floor`() {
        val events = mutableListOf<SubPostsEvent>()
        composeRule.setContent { ScreenshotFrame { ContextMenuHost { SubPostsScreen(state = loaded, onEvent = { events += it }) } } }

        composeRule.onNodeWithText("这一楼的内容").performTouchInput { longClick() }
        composeRule.onNodeWithText("复制链接").performClick()

        assertEquals(listOf<SubPostsEvent>(SubPostsEvent.CopyLink(77)), events)
    }

    @Test
    fun `the comment menu copies a link with both floor and comment ids`() {
        val events = mutableListOf<SubPostsEvent>()
        composeRule.setContent { ScreenshotFrame { ContextMenuHost { SubPostsScreen(state = loaded, onEvent = { events += it }) } } }

        composeRule.onNodeWithText("楼主的楼中楼回复", substring = true).performTouchInput { longClick() }
        composeRule.onNodeWithText("复制链接").performClick()

        assertEquals(listOf<SubPostsEvent>(SubPostsEvent.CopyLink(77, 201)), events)
    }

    @Test
    fun `a comment jump waits for the page and list to show the target`() {
        val states = MutableStateFlow(SubPostsPreviewData.loading)
        val scrolled = AtomicBoolean(false)
        val started = AtomicBoolean(false)
        val sample = SubPostsPreviewData.loaded
        val replies = (1L..40L).map { id ->
            SubPostItem(
                sample.subPosts.items.first().subPost.copy(
                    id = id,
                    content = persistentListOf(PostContent.Text(persistentListOf(TextSpan.Plain("回复 $id")))),
                )
            )
        }.toImmutableList()

        composeRule.setContent {
            ScreenshotFrame {
                val state by states.collectAsState()
                val listState = rememberLazyListState()
                LaunchedEffect(Unit) {
                    started.set(true)
                    scrolled.set(listState.scrollOnceShown(states) { it.indexOfSubPost(30) })
                }
                if (state.post != null) SubPostsScreen(state = state, onEvent = {}, listState = listState)
            }
        }
        composeRule.runOnIdle {
            assertTrue(started.get())
            states.value = sample.copy(subPosts = sample.subPosts.copy(items = replies, hasPrevious = true, hasMore = false))
        }
        composeRule.waitUntil(timeoutMillis = 5_000) { scrolled.get() }
        composeRule.onNodeWithText("回复 30", substring = true).assertIsDisplayed()
    }
}
