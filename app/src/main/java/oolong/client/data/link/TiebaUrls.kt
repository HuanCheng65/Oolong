package oolong.client.data.link

import android.net.Uri
import androidx.core.net.toUri
import oolong.client.navigation.ForumKey
import oolong.client.navigation.Key
import oolong.client.navigation.SubPostsKey
import oolong.client.navigation.ThreadKey

/** Whether [host] is Tieba's: matched whole, so that a look-alike such as `tieba.baidu.com.example.com` is not. */
fun isTiebaHost(host: String): Boolean =
    host == "wapp.baidu.com" || host.isHostOf("tieba.baidu.com") || host == "tiebac.baidu.com"

/** Tieba's hosts and Baidu's login and help pages: opened in the app, with its login. */
fun isInternalHost(host: String): Boolean =
    isTiebaHost(host) || host.isHostOf("wappass.baidu.com") || host.isHostOf("ufosdk.baidu.com") || host.isHostOf("m.help.baidu.com")

/** Whether this host is [domain] or one under it. */
private fun String.isHostOf(domain: String): Boolean = equals(domain, ignoreCase = true) || endsWith(".$domain", ignoreCase = true)

/**
 * Maps a Tieba web URL or a Tieba app link to the native page showing the same content, or
 * returns null if there is no native counterpart.
 */
fun Uri.toTiebaKey(): Key? {
    // Some links are written as "scheme://tieba.baidu.com//kw=..."
    val uri = toString().replace("://tieba.baidu.com//", "://tieba.baidu.com/?").toUri()
    val scheme = uri.scheme?.lowercase() ?: return null
    val host = uri.host?.lowercase().orEmpty()
    val path = uri.path?.lowercase().orEmpty()

    fun forum(vararg keys: String) = keys.firstNotNullOfOrNull { uri.getQueryParameter(it) }
        ?.takeIf { it.isNotEmpty() }
        ?.let { ForumKey(it) }

    fun threadPage(threadId: Long): Key {
        val postId = uri.getQueryParameter("pid")?.toLongOrNull()?.takeIf { it > 0 }
        val subPostId = uri.getQueryParameter("cid")?.toLongOrNull()?.takeIf { it > 0 }
        return if (postId != null && subPostId != null) {
            SubPostsKey(threadId = threadId, postId = postId, subPostId = subPostId, loadFromSubPost = true)
        } else {
            ThreadKey(threadId, postId = postId ?: uri.fragment?.toLongOrNull()?.takeIf { it > 0 } ?: 0)
        }
    }

    fun thread(key: String) = uri.getQueryParameter(key)?.toLongOrNull()?.let { threadPage(it) }

    return when (scheme) {
        "http", "https" -> when {
            !isTiebaHost(host) -> null
            path == "/f" || path == "/mo/q/m" -> thread("kz") ?: forum("kw", "word")
            path.startsWith("/p/") -> path.substring(3).toLongOrNull()?.let { threadPage(it) }
            else -> null
        }

        "tbfrs" -> forum("kw")
        "tbpb" -> thread("tid")
        "com.baidu.tieba" -> when {
            host != "unidispatch" -> null
            path == "/frs" -> forum("kw")
            path == "/pb" -> thread("tid")
            else -> null
        }

        else -> null
    }
}

/** A web link to a floor, or to a reply inside it when [subPostId] is given. */
fun postLink(threadId: Long, postId: Long, subPostId: Long = 0): String =
    "https://tieba.baidu.com/p/$threadId?pid=$postId" +
        if (subPostId != 0L) "&cid=$subPostId#$subPostId" else "#$postId"
