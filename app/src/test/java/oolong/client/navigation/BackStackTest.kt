package oolong.client.navigation

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class BackStackTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a linked window starts at its page and keeps that root after restoration`() {
        val link = SubPostsKey(threadId = 9000, postId = 77, subPostId = 302, loadFromSubPost = true)
        lateinit var stack: NavBackStack<NavKey>
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { stack = rememberAppBackStack(linked = link, alone = true) }

        composeRule.runOnIdle {
            assertEquals(listOf(link), stack.map { it.key })
            stack.add(Page(UserProfileKey(2)))
        }
        restoration.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle { assertEquals(listOf(link, UserProfileKey(2)), stack.map { it.key }) }
    }

    @Test
    fun `app shortcuts keep the main page under their destination`() {
        lateinit var stack: NavBackStack<NavKey>
        composeRule.setContent { stack = rememberAppBackStack(linked = NotificationsKey(1)) }

        composeRule.runOnIdle { assertEquals(listOf(MainKey, NotificationsKey(1)), stack.map { it.key }) }
    }
}
