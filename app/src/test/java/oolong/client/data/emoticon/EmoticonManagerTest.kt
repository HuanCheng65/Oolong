package oolong.client.data.emoticon

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import oolong.client.testing.LegacyAppRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class EmoticonManagerTest {
    /** Keeps the emoticons missing here from being downloaded. */
    @get:Rule
    val legacyApp = LegacyAppRule()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val cached = File(context.externalCacheDir ?: context.cacheDir, "emoticon")
    private val kept = File(context.filesDir, "emoticon")

    @Before
    fun setUp() {
        cached.mkdirs()
        kept.mkdirs()
    }

    private fun File.withPicture(): File = apply {
        outputStream().use { Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun `emoticons left in the cache are kept with the app's files, so clearing the cache leaves them`() {
        val old = File(cached, "image_emoticon9001.png").withPicture()
        EmoticonManager.init(context)

        assertFalse(old.exists())
        cached.deleteRecursively()
        assertNotNull(EmoticonManager.getEmoticonDrawable(context, "image_emoticon9001"))
        assertEquals(File(kept, "image_emoticon9001.png"), EmoticonManager.getEmoticon(context, "image_emoticon9001"))
    }

    @Test
    fun `an emoticon whose file has gone is left out`() {
        val file = File(kept, "image_emoticon9002.png").withPicture()
        EmoticonManager.init(context)
        assertTrue(file.delete())

        assertNull(EmoticonManager.getEmoticonDrawable(context, "image_emoticon9002"))
        assertNull(EmoticonManager.getEmoticon(context, "image_emoticon9002"))
    }
}
