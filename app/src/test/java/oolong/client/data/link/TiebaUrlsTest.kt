package oolong.client.data.link

import android.content.Context
import android.net.Uri
import io.mockk.mockk
import oolong.client.navigation.ForumKey
import oolong.client.navigation.Key
import oolong.client.navigation.Navigator
import oolong.client.navigation.SubPostsKey
import oolong.client.navigation.ThreadKey
import oolong.client.util.launchUrl
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class TiebaUrlsTest {
    private fun key(link: String) = Uri.parse(link).toTiebaKey()

    @Test
    fun `thread links open at the named floor across supported url forms`() {
        listOf(
            "https://tieba.baidu.com/p/9000?pid=77#77",
            "http://tieba.baidu.com/p/9000?pid=77&cid=0#77",
            "https://wapp.baidu.com/f?kz=9000&pid=77",
            "https://tieba.baidu.com/mo/q/m?kz=9000&pid=77",
            "tbpb://pb?tid=9000&pid=77",
            "com.baidu.tieba://unidispatch/pb?tid=9000&pid=77",
            "https://tieba.baidu.com/p/9000#77",
        ).forEach { assertEquals(ThreadKey(9000, postId = 77), key(it), it) }
    }

    @Test
    fun `comment links load around the named comment in its floor`() {
        listOf(
            "https://tieba.baidu.com/p/9000?pid=77&cid=302#302",
            "https://tieba.baidu.com/p/9000?cid=302&pid=77",
            "https://wapp.baidu.com/f?kz=9000&pid=77&cid=302",
            "com.baidu.tieba://unidispatch/pb?tid=9000&pid=77&cid=302",
        ).forEach {
            assertEquals(SubPostsKey(threadId = 9000, postId = 77, subPostId = 302, loadFromSubPost = true), key(it), it)
        }
    }

    @Test
    fun `invalid positions still open the thread or floor`() {
        listOf("", "?pid=0", "?pid=-1", "?pid=bad", "?pid=99999999999999999999", "?pid=0&cid=302", "#bad").forEach {
            assertEquals(ThreadKey(9000), key("https://tieba.baidu.com/p/9000$it"), it)
        }
        listOf("0", "-1", "bad", "99999999999999999999").forEach {
            assertEquals(ThreadKey(9000, postId = 77), key("https://tieba.baidu.com/p/9000?pid=77&cid=$it"), it)
        }
        assertEquals(ThreadKey(9000, postId = 77), key("https://tieba.baidu.com/p/9000?pid=77#88"))
    }

    @Test
    fun `thread and forum links without positions keep their pages`() {
        assertEquals(ThreadKey(9000), key("https://tieba.baidu.com/p/9000"))
        assertEquals(ForumKey("android"), key("https://tieba.baidu.com/f?kw=android"))
        assertNull(key("https://tieba.baidu.com.example.com/p/9000?pid=77&cid=302"))
    }

    @Test
    fun `copied floor and comment links keep their positions when reopened`() {
        assertEquals("https://tieba.baidu.com/p/9000?pid=77#77", postLink(9000, 77))
        assertEquals("https://tieba.baidu.com/p/9000?pid=77&cid=302#302", postLink(9000, 77, 302))
        assertEquals(ThreadKey(9000, postId = 77), key(postLink(9000, 77)))
        assertEquals(SubPostsKey(threadId = 9000, postId = 77, subPostId = 302, loadFromSubPost = true), key(postLink(9000, 77, 302)))
    }

    @Test
    fun `clipboard links keep query parameters and anchors from shared text`() {
        val url = postLink(9000, 77, 302)
        assertEquals(url, ClipBoardLinkDetector.findUrl("分享评论：$url 点击查看"))
        assertEquals(postLink(9000, 77), ClipBoardLinkDetector.findUrl("楼层（${postLink(9000, 77)}）"))
    }

    @Test
    fun `tapping a link in post text keeps its comment position`() {
        val opened = mutableListOf<Key>()
        val navigator = object : Navigator {
            override fun navigate(key: Key) {
                opened += key
            }

            override fun navigateUp() = Unit
        }
        launchUrl(mockk<Context>(), navigator, postLink(9000, 77, 302))
        assertEquals(listOf<Key>(SubPostsKey(threadId = 9000, postId = 77, subPostId = 302, loadFromSubPost = true)), opened)
    }
}
