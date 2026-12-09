package com.christmasplus.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import com.christmasplus.tv.data.Catalog
import com.christmasplus.tv.data.CatalogRepository
import com.christmasplus.tv.data.Section
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.Source
import com.christmasplus.tv.data.Title
import com.christmasplus.tv.data.UserPrefs
import com.christmasplus.tv.launch.LaunchResult
import com.christmasplus.tv.launch.Services
import com.christmasplus.tv.launch.StreamLauncher
import com.christmasplus.tv.ui.BrowseScreen
import com.christmasplus.tv.ui.ChristmasPlusTheme
import com.christmasplus.tv.ui.DetailNotice
import com.christmasplus.tv.ui.DetailScreen
import com.christmasplus.tv.ui.Holiday
import com.christmasplus.tv.ui.LocalPendingFocus
import com.christmasplus.tv.ui.NavRail
import com.christmasplus.tv.ui.NavTarget
import com.christmasplus.tv.ui.PendingFocus
import com.christmasplus.tv.ui.SearchScreen
import com.christmasplus.tv.ui.SettingsScreen
import com.christmasplus.tv.ui.Snowfall
import com.christmasplus.tv.ui.Wordmark
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChristmasPlusTheme { ChristmasPlusApp() }
        }
    }
}

/** An open title page, and the element to focus again when it's closed. */
private data class OpenTitle(val id: String, val returnFocus: String)

private fun firstFocus(target: NavTarget) = when (target) {
    is NavTarget.Browse -> "spot/play"
    NavTarget.Search -> "search/field"
    NavTarget.Settings -> "settings/first"
}

@Composable
private fun ChristmasPlusApp() {
    val context = LocalContext.current
    val repo = remember { CatalogRepository(context.applicationContext) }
    val prefs = remember { UserPrefs(context.applicationContext) }
    val launcher = remember { StreamLauncher(context.applicationContext) }
    val pendingFocus = remember { PendingFocus() }

    var catalog by remember { mutableStateOf<Catalog?>(null) }
    LaunchedEffect(Unit) {
        val local = repo.loadLocal()
        catalog = local
        pendingFocus.key = "spot/play"
        repo.fetchRemote(local)?.let { catalog = it }
    }

    var target by remember { mutableStateOf<NavTarget>(NavTarget.Browse(Section.Home)) }
    val openTitles = remember { mutableStateListOf<OpenTitle>() }
    var searchQuery by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<Pair<String, DetailNotice>?>(null) }
    val listStates = remember { mutableMapOf<Section, LazyListState>() }
    val spotlights = remember { mutableStateMapOf<Section, String>() }

    val railFocus = remember { FocusRequester() }
    var railHasFocus by remember { mutableStateOf(false) }
    var lastContentFocus by remember { mutableStateOf<String?>(null) }

    fun openTitle(t: Title, fromKey: String) {
        notice = null
        openTitles.add(OpenTitle(t.id, fromKey))
        pendingFocus.key = "detail/first"
    }

    fun closeTitle() {
        val closed = openTitles.removeAt(openTitles.lastIndex)
        pendingFocus.key = closed.returnFocus
    }

    fun select(t: NavTarget) {
        if (t != target) {
            target = t
            lastContentFocus = null
        }
        pendingFocus.key = firstFocus(t)
    }

    fun showResult(t: Title, r: LaunchResult) {
        when (r) {
            LaunchResult.DeepLinked -> notice = null
            is LaunchResult.OpenedApp -> {
                val msg = "Opened ${r.service.name}. If the title isn't showing, search for “${t.title}”."
                notice = t.id to DetailNotice.Info(msg)
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
            is LaunchResult.NotInstalled -> notice = t.id to DetailNotice.NeedsApp(r.service)
            is LaunchResult.Failed -> notice = t.id to DetailNotice.Info("Couldn't open ${r.service.name}.")
        }
    }

    fun watch(t: Title, src: Source) = showResult(t, launcher.launch(src))

    // Back: close a title page; otherwise open the menu; from the menu, go Home; from Home's menu, exit.
    BackHandler(enabled = openTitles.isNotEmpty()) { closeTitle() }
    BackHandler(enabled = openTitles.isEmpty() && !railHasFocus) { runCatching { railFocus.requestFocus() } }
    BackHandler(enabled = openTitles.isEmpty() && railHasFocus && target != NavTarget.Browse(Section.Home)) {
        select(NavTarget.Browse(Section.Home))
    }

    val visible = catalog?.titles?.filter { prefs.isVisible(it) } ?: emptyList()

    CompositionLocalProvider(LocalPendingFocus provides pendingFocus) {
        Box(Modifier.fillMaxSize().background(Holiday.background)) {
            if (prefs.snowEnabled) Snowfall(Modifier.fillMaxSize())

            val cat = catalog
            val open = openTitles.lastOrNull()
            if (cat == null) {
                Wordmark(Modifier.align(Alignment.Center), size = 64)
            } else if (open != null) {
                val title = cat.titles.firstOrNull { it.id == open.id }
                if (title == null) {
                    LaunchedEffect(open) { closeTitle() }
                } else {
                    DetailScreen(
                        title = title,
                        related = remember(title.id, visible) { Shelves.moreLike(visible, title) },
                        myServices = prefs.myServices,
                        inMyList = prefs.isInList(title.id),
                        isInstalled = { key -> launcher.isInstalled(Services[key]) },
                        notice = notice?.takeIf { it.first == title.id }?.second,
                        onWatch = { src -> watch(title, src) },
                        onToggleList = { prefs.toggleList(title.id) },
                        onGetApp = { launcher.openInAppstore(it) },
                        onOpenRelated = ::openTitle,
                    )
                }
            } else {
                when (val t = target) {
                    is NavTarget.Browse -> {
                        val section = t.section
                        val shelves = remember(visible, section, prefs.myList, prefs.myServices) {
                            Shelves.build(section, visible, prefs.myList, prefs.myServices)
                        }
                        val spotlight = visible.firstOrNull { it.id == spotlights[section] }
                            ?: defaultSpotlight(section, visible, shelves.firstOrNull()?.titles)
                        BrowseScreen(
                            section = section,
                            shelves = shelves,
                            spotlight = spotlight,
                            countdown = Shelves.countdown(),
                            myServices = prefs.myServices,
                            listState = listStates.getOrPut(section) { LazyListState() },
                            onSpotlight = { spotlights[section] = it.id },
                            onFocusKey = { lastContentFocus = it },
                            onOpen = ::openTitle,
                            onPlay = { title ->
                                title.sources.minByOrNull { Services.order(it.service, prefs.myServices) }?.let { src ->
                                    val r = launcher.launch(src)
                                    if (r !is LaunchResult.DeepLinked) {
                                        // Show the title page so the message and other services are visible.
                                        openTitle(title, "spot/play")
                                        showResult(title, r)
                                    }
                                }
                            },
                        )
                    }
                    NavTarget.Search -> SearchScreen(
                        all = visible,
                        query = searchQuery,
                        onQuery = { searchQuery = it },
                        onOpen = ::openTitle,
                        onFocusKey = { lastContentFocus = it },
                    )
                    NavTarget.Settings -> SettingsScreen(
                        prefs = prefs,
                        catalog = cat,
                        isInstalled = { key -> launcher.isInstalled(Services[key]) },
                        appVersion = BuildConfig.VERSION_NAME,
                        onFocusKey = { lastContentFocus = it },
                    )
                }

                NavRail(
                    current = target,
                    onSelect = ::select,
                    railFocus = railFocus,
                    onFocusChanged = { railHasFocus = it },
                    onExitRight = {
                        val back = lastContentFocus
                        if (back != null) pendingFocus.key = back
                        back != null
                    },
                )
            }
        }
    }
}

/** Home opens on a featured title that changes daily; other sections on their first title. */
private fun defaultSpotlight(section: Section, all: List<Title>, firstRow: List<Title>?): Title? {
    if (section == Section.Home) {
        val featured = all.filter { it.featured }
        if (featured.isNotEmpty()) return featured[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % featured.size]
    }
    return firstRow?.firstOrNull()
}
