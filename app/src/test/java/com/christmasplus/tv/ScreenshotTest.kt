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
import com.christmasplus.tv.ui.HomeScreen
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

    private fun home(listState: LazyListState, focus: String?, name: String) {
        val featured = catalog.titles.filter { it.featured }
        shoot(name, focus) {
            HomeScreen(
                section = Section.Home,
                shelves = Shelves.build(Section.Home, catalog.titles, emptySet(), emptySet()),
                hero = featured.first { it.id == "klaus-2019" },
                listState = listState,
                myServices = emptySet(),
                onSection = {}, onOpen = { _, _ -> }, onPlay = {}, onSearch = {}, onSettings = {},
            )
        }
    }

    @Test fun home() = home(LazyListState(), "hero/play", "1-home")

    @Test fun homeRows() = home(LazyListState(firstVisibleItemIndex = 2), "classic/it-s-a-wonderful-life-1946", "2-home-rows")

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

    @Test fun settings() {
        val prefs = UserPrefs(ApplicationProvider.getApplicationContext())
        shoot("4-settings", "settings/netflix") {
            SettingsScreen(prefs = prefs, catalog = catalog, isInstalled = { it in setOf("netflix", "youtube") }, appVersion = "1.0.0")
        }
    }
}
