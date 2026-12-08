package oolong.client.navigation

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import oolong.client.PageWindowActivity
import oolong.client.data.settings.LauncherIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class ExternalLinksTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packageManager = context.packageManager

    private fun activities(url: String) = packageManager.queryIntentActivities(
        Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(context.packageName),
        PackageManager.MATCH_DEFAULT_ONLY,
    ).map { it.activityInfo }

    @Test
    fun `web and official client links resolve to a page in its own task`() {
        listOf(
            "https://tieba.baidu.com/p/9000?pid=77&cid=302#302",
            "http://tieba.baidu.com/p/9000?pid=77",
            "https://tieba.baidu.com/f?kw=android",
            "https://tieba.baidu.com/mo/q/m?kz=9000&pid=77",
            "com.baidu.tieba://unidispatch/pb?tid=9000&pid=77&cid=302",
            "tbpb://tieba.baidu.com?tid=9000&pid=77",
            "tbfrs://tieba.baidu.com?kw=android",
        ).forEach { url ->
            val activity = activities(url).single()
            assertEquals(PageWindowActivity::class.java.name, activity.name, url)
            assertEquals(ActivityInfo.DOCUMENT_LAUNCH_ALWAYS, activity.documentLaunchMode, url)
            assertEquals(ActivityInfo.LAUNCH_MULTIPLE, activity.launchMode, url)
            assertTrue(activity.exported, url)
        }
    }

    @Test
    fun `changing the launcher icon keeps one external link entry`() {
        LauncherIcons.ICONS.forEach { selected ->
            LauncherIcons.ICONS.forEach { icon ->
                packageManager.setComponentEnabledSetting(
                    ComponentName(context, icon),
                    if (icon == selected) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            assertEquals(PageWindowActivity::class.java.name, activities("https://tieba.baidu.com/p/9000").single().name, selected)
        }
    }

    @Test
    fun `app shortcuts still open the main window`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("oolong://notifications/1")).setPackage(context.packageName)
        val activity = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).single().activityInfo

        assertEquals(LauncherIcons.NEW_ICON, activity.name)
        assertEquals(ActivityInfo.DOCUMENT_LAUNCH_NONE, activity.documentLaunchMode)
    }
}
