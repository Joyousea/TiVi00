package com.example

import android.content.Context
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.Repository
import com.example.model.Channel
import com.example.model.EngineType
import com.example.model.SourceType
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityTest {

    private lateinit var controller: ActivityController<MainActivity>

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = Repository.getInstance(context)
        runBlocking<Unit>(Dispatchers.IO) {
            repo.initialize()
            repo.updateConfig { it.copy(subscriptions = emptyList(), lastChannelId = "") }
            repo.addOrUpdateCustomChannel(
                Channel(
                    id = "test_ch1",
                    name = "测试央视一",
                    group = "测试分组",
                    sources = mutableListOf(
                        StreamSource(
                            url = "https://example.com/live/cctv1.m3u8",
                            engine = EngineType.EXO,
                            label = "线路1"
                        ),
                        StreamSource(
                            url = "https://cctv.com",
                            engine = EngineType.WEB,
                            label = "线路2"
                        )
                    ),
                    sourceType = SourceType.CUSTOM
                )
            )
            repo.addOrUpdateCustomChannel(
                Channel(
                    id = "test_ch2",
                    name = "测试江苏卫视",
                    group = "测试分组",
                    sources = mutableListOf(
                        StreamSource(
                            url = "https://jstv.com",
                            engine = EngineType.WEB,
                            label = "网页线路"
                        )
                    ),
                    sourceType = SourceType.CUSTOM
                )
            )
        }
    }

    @After
    fun tearDown() {
        if (::controller.isInitialized) {
            controller.pause().stop().destroy()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun launchActivity(): MainActivity {
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(80)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        return activity
    }

    @Test
    fun `four layer dispatchKeyEvent state machine transitions cleanly`() {
        val activity = launchActivity()

        val drawerPanel = activity.findViewById<LinearLayout>(R.id.drawerPanel)
        val manageOverlay = activity.findViewById<View>(R.id.manageDialogOverlay)
        val rawBadge = activity.findViewById<TextView>(R.id.rawModeBadge)
        val numericCard = activity.findViewById<LinearLayout>(R.id.numericJumpCard)
        val tvNumericInput = activity.findViewById<TextView>(R.id.tvNumericInput)
        val osdContainer = activity.findViewById<LinearLayout>(R.id.osdContainer)
        val tvOsdChannelName = activity.findViewById<TextView>(R.id.tvOsdChannelName)

        // Initially overlays hidden
        assertEquals(View.GONE, drawerPanel.visibility)
        assertEquals(View.GONE, manageOverlay.visibility)
        assertEquals(View.GONE, rawBadge.visibility)

        // 1. Layer 4 -> OK opens left dual-column drawer
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, drawerPanel.visibility)

        // 2. Layer 2 -> BACK closes drawer
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, drawerPanel.visibility)

        // 3. Layer 4 -> MENU opens management dialog
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MENU))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, manageOverlay.visibility)

        // 4. Layer 1 -> BACK closes management dialog
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, manageOverlay.visibility)

        // 5. Layer 4 -> Double DPAD_LEFT enters Raw Web Mode, BACK exits Raw Mode (Layer 3)
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, rawBadge.visibility)

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, rawBadge.visibility)

        // 6. Layer 4 -> Numeric key shows jump card and commits after 1.5s debounce
        val quickBar = activity.findViewById<LinearLayout>(R.id.topRightQuickBar)
        val manageCard = activity.findViewById<View>(R.id.manageDialogCard)
        val btnQuickManage = activity.findViewById<View>(R.id.btnQuickManage)

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_2))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, numericCard.visibility)
        assertEquals(View.GONE, quickBar.visibility)
        assertEquals("2", tvNumericInput.text.toString())

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(1600, TimeUnit.MILLISECONDS)
        assertEquals(View.GONE, numericCard.visibility)
        assertEquals(View.VISIBLE, osdContainer.visibility)
        assertEquals(View.VISIBLE, quickBar.visibility)
        assertTrue(tvOsdChannelName.text.toString().isNotBlank())

        // 7. Quick bar "扫码管理" hides OSD/quick bar and opens LAN manage dialog
        btnQuickManage.performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, osdContainer.visibility)
        assertEquals(View.GONE, quickBar.visibility)
        assertEquals(View.VISIBLE, manageOverlay.visibility)

        // 8. Clicking inside manageDialogCard keeps dialog open; clicking backdrop dismisses it
        manageCard.performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, manageOverlay.visibility)

        manageOverlay.performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, manageOverlay.visibility)
    }

    @Test
    fun `enhanced TV remote supports numeric editing, media keys, color keys, and last channel recall`() {
        val activity = launchActivity()
        val numericCard = activity.findViewById<LinearLayout>(R.id.numericJumpCard)
        val tvNumericInput = activity.findViewById<TextView>(R.id.tvNumericInput)
        val osdName = activity.findViewById<TextView>(R.id.tvOsdChannelName)
        val drawerPanel = activity.findViewById<LinearLayout>(R.id.drawerPanel)
        val manageOverlay = activity.findViewById<View>(R.id.manageDialogOverlay)

        // 1. Enter "12", DEL backspaces to "1", ENTER commits immediately without opening drawer
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_1))
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_2))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("12", tvNumericInput.text.toString())

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("1", tvNumericInput.text.toString())

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, numericCard.visibility)
        assertEquals(View.GONE, drawerPanel.visibility)
        val firstChannelName = osdName.text.toString()
        assertTrue(firstChannelName.isNotBlank())

        // 2. Numeric BACK cancels jump card cleanly
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_9))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, numericCard.visibility)
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, numericCard.visibility)

        // 3. Switch to channel 2, then press LAST_CHANNEL to recall channel 1
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_2))
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val secondChannelName = osdName.text.toString()
        assertTrue(secondChannelName.isNotBlank())

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_LAST_CHANNEL))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(firstChannelName, osdName.text.toString())

        // 4. GUIDE opens drawer, BACK closes; PROG_BLUE opens Control Center, BACK closes
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_GUIDE))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, drawerPanel.visibility)
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, drawerPanel.visibility)

        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_PROG_BLUE))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, manageOverlay.visibility)
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.GONE, manageOverlay.visibility)

        // 5. Media play/pause & mute keys are handled without crashing
        assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)))
        assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE)))
        assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BOOKMARK)))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `resolveDrawerReturnGroupName restores channel category or active virtual group instead of all`() {
        val newsCh = Channel(
            id = "ch_news",
            name = "BBC News",
            group = "新闻频道",
            sources = mutableListOf(StreamSource("https://example.com/news.m3u8", EngineType.EXO, "主线")),
            sourceType = SourceType.CUSTOM
        )
        val sportCh = Channel(
            id = "ch_sport",
            name = "Sports HD",
            group = "体育频道",
            sources = mutableListOf(StreamSource("https://example.com/sport.m3u8", EngineType.EXO, "主线")),
            sourceType = SourceType.CUSTOM
        )
        val groups = listOf(
            MainActivity.GROUP_ALL,
            MainActivity.GROUP_FAVORITES,
            MainActivity.GROUP_RECENTS,
            "新闻频道",
            "体育频道"
        )

        // From All Channels -> return to the channel's own category
        assertEquals(
            "新闻频道",
            MainActivity.resolveDrawerReturnGroupName(newsCh, MainActivity.GROUP_ALL, groups, emptySet(), emptyList())
        )
        // From Favorites while playing a favorited channel -> stay in Favorites
        assertEquals(
            MainActivity.GROUP_FAVORITES,
            MainActivity.resolveDrawerReturnGroupName(newsCh, MainActivity.GROUP_FAVORITES, groups, setOf("ch_news"), emptyList())
        )
        // Switched to a channel outside the previously browsed group -> return to new channel's category
        assertEquals(
            "体育频道",
            MainActivity.resolveDrawerReturnGroupName(sportCh, "新闻频道", groups, emptySet(), emptyList())
        )
        // Fallback when channel's group is absent -> All Channels
        assertEquals(
            MainActivity.GROUP_ALL,
            MainActivity.resolveDrawerReturnGroupName(sportCh, null, listOf(MainActivity.GROUP_ALL, "新闻频道"), emptySet(), emptyList())
        )
        // Explicit preferAllGroup override still works
        assertEquals(
            MainActivity.GROUP_ALL,
            MainActivity.resolveDrawerReturnGroupName(newsCh, "新闻频道", groups, emptySet(), emptyList(), preferAllGroup = true)
        )
    }
}
