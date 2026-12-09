package com.christmasplus.tv

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.christmasplus.tv.data.Catalog
import com.christmasplus.tv.data.Section
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.UserPrefs
import com.christmasplus.tv.ui.ChristmasPlusTheme
import com.christmasplus.tv.ui.DetailScreen
import com.christmasplus.tv.ui.Holiday
import com.christmasplus.tv.ui.BrowseScreen
import com.christmasplus.tv.ui.NavRail
import com.christmasplus.tv.ui.NavTarget
import com.christmasplus.tv.ui.LocalPendingFocus
import com.christmasplus.tv.ui.PendingFocus
import com.christmasplus.tv.ui.SettingsScreen
import com.christmasplus.tv.ui.Snowfall
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the main screens at Fire TV size (960x540dp, 1920x1080 px) and saves PNGs to
 * build/screenshots/. Run with: ./gradlew testDebugUnitTest --tests '*ScreenshotTest*'
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class ScreenshotTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val catalog: Catalog = Json { ignoreUnknownKeys = true }
        .decodeFromString(Catalog.serializer(), File("src/main/assets/catalog.json").readText())

    private fun shoot(name: String, focus: String?, content: @Composable () -> Unit) {
        val pending = PendingFocus().apply { key = focus }
        compose.setContent {
            ChristmasPlusTheme {
                CompositionLocalProvider(LocalPendingFocus provides pending) {
                    Box(Modifier.fillMaxSize().background(Holiday.background)) {
                        Snowfall(Modifier.fillMaxSize(), animate = false)
                        content()
                    }
                }
            }
        }
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        val bitmap = try {
            compose.waitForIdle()
            compose.onRoot().captureToImage().asAndroidBitmap()
        } catch (e: Throwable) {
            // If Compose never reports idle, draw the window ourselves.
            System.err.println("captureToImage failed for $name: $e")
            e.printStackTrace()
            compose.mainClock.advanceTimeBy(1_000)
            var bmp: Bitmap? = null
            compose.activityRule.scenario.onActivity { activity ->
                val root = activity.window.decorView
                bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
            }
            bmp!!
        }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun browse(section: Section, spotlightId: String?, listState: LazyListState, focus: String?, name: String) {
        val shelves = Shelves.build(section, catalog.titles, emptySet(), emptySet())
        val spotlight = catalog.titles.firstOrNull { it.id == spotlightId } ?: shelves.firstOrNull()?.titles?.firstOrNull()
        shoot(name, focus) {
            BrowseScreen(
                section = section,
                shelves = shelves,
                spotlight = spotlight,
                countdown = Shelves.countdown(2026, 12, 9),
                myServices = emptySet(),
                listState = listState,
                onSpotlight = {}, onFocusKey = {}, onOpen = { _, _ -> }, onPlay = {},
                animate = false,
            )
            NavRail(
                current = NavTarget.Browse(section),
                onSelect = {},
                railFocus = remember { FocusRequester() },
                onFocusChanged = {},
                onExitRight = { false },
            )
        }
    }

    @Test fun home() = browse(Section.Home, "klaus-2019", LazyListState(), "spot/play", "1-home")

    @Test fun homeRows() = browse(Section.Home, "elf-2003", LazyListState(), "picks/elf-2003", "2-home-rows")

    @Test fun shows() = browse(Section.Shows, "friends-s7e10", LazyListState(), null, "5-tv-shows")

    @Test fun hallmark() = browse(Section.Hallmark, null, LazyListState(), null, "6-hallmark")

    @Test fun detail() {
        val t = catalog.titles.first { it.id == "home-alone-1990" }
        shoot("3-title-page", "detail/first") {
            DetailScreen(
                title = t,
                related = Shelves.moreLike(catalog.titles, t),
                myServices = emptySet(),
                inMyList = false,
                isInstalled = { it == "disney" },
                notice = null,
                onWatch = {}, onToggleList = {}, onGetApp = {}, onOpenRelated = { _, _ -> },
            )
        }
    }

    @Test fun episode() {
        val t = catalog.titles.first { it.show == "The Office" }
        shoot("7-episode", "detail/first") {
            DetailScreen(
                title = t,
                related = Shelves.moreLike(catalog.titles, t),
                myServices = emptySet(),
                inMyList = true,
                isInstalled = { true },
                notice = null,
                onWatch = {}, onToggleList = {}, onGetApp = {}, onOpenRelated = { _, _ -> },
            )
        }
    }

    @Test fun settings() {
        val prefs = UserPrefs(ApplicationProvider.getApplicationContext())
        shoot("4-settings", "settings/first") {
            SettingsScreen(prefs = prefs, catalog = catalog, isInstalled = { it in setOf("netflix", "youtube") }, appVersion = "1.0.0")
            NavRail(
                current = NavTarget.Settings,
                onSelect = {},
                railFocus = remember { FocusRequester() },
                onFocusChanged = {},
                onExitRight = { false },
            )
        }
    }
}
