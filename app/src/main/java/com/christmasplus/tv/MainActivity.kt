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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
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
import com.christmasplus.tv.ui.ChristmasPlusTheme
import com.christmasplus.tv.ui.DetailNotice
import com.christmasplus.tv.ui.DetailScreen
import com.christmasplus.tv.ui.Holiday
import com.christmasplus.tv.ui.HomeScreen
import com.christmasplus.tv.ui.LocalPendingFocus
import com.christmasplus.tv.ui.PendingFocus
import com.christmasplus.tv.ui.SearchScreen
import com.christmasplus.tv.ui.SettingsScreen
import com.christmasplus.tv.ui.Snowfall
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChristmasPlusTheme { ChristmasPlusApp() }
        }
    }
}

/** Screens in the back stack. [returnFocus] is the element to focus when we come back to it. */
private sealed interface Screen {
    val returnFocus: String?
    data class Home(override val returnFocus: String? = "hero/play") : Screen
    data class Detail(val titleId: String, override val returnFocus: String? = "detail/first") : Screen
    data class Search(override val returnFocus: String? = "search/field") : Screen
    data class Settings(override val returnFocus: String? = "settings/netflix") : Screen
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
        repo.fetchRemote(local)?.let { catalog = it }
    }

    val stack = remember { mutableStateListOf<Screen>(Screen.Home()) }
    var section by remember { mutableStateOf(Section.Home) }
    var searchQuery by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<Pair<String, DetailNotice>?>(null) }
    val homeLists = remember { mutableMapOf<Section, LazyListState>() }

    // Whenever the top screen changes, hand focus to the element it remembers.
    val top = stack.last()
    LaunchedEffect(top) { pendingFocus.key = top.returnFocus }

    fun push(screen: Screen, leavingFocus: String) {
        // Remember where we were on the current screen, then go forward.
        val cur = stack.removeAt(stack.lastIndex)
        stack.add(
            when (cur) {
                is Screen.Home -> cur.copy(returnFocus = leavingFocus)
                is Screen.Detail -> cur.copy(returnFocus = leavingFocus)
                is Screen.Search -> cur.copy(returnFocus = leavingFocus)
                is Screen.Settings -> cur.copy(returnFocus = leavingFocus)
            }
        )
        stack.add(screen)
    }

    fun openTitle(t: Title, fromKey: String) {
        notice = null
        push(Screen.Detail(t.id), fromKey)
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

    BackHandler(enabled = stack.size > 1) { stack.removeAt(stack.lastIndex) }

    val visible = catalog?.titles?.filter { prefs.isVisible(it) } ?: emptyList()

    CompositionLocalProvider(LocalPendingFocus provides pendingFocus) {
        Box(Modifier.fillMaxSize().background(Holiday.background)) {
            if (prefs.snowEnabled) Snowfall(Modifier.fillMaxSize())

            val cat = catalog
            if (cat == null) {
                Text("Loading Christmas+…", color = Holiday.Snow, fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
            } else when (val screen = top) {
                is Screen.Home -> {
                    val shelves = remember(visible, section, prefs.myList, prefs.myServices) {
                        Shelves.build(section, visible, prefs.myList, prefs.myServices)
                    }
                    val featured = visible.filter { it.featured }
                    val hero = featured.getOrNull(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % featured.size.coerceAtLeast(1))
                    HomeScreen(
                        section = section,
                        shelves = shelves,
                        hero = hero,
                        listState = homeLists.getOrPut(section) { LazyListState() },
                        myServices = prefs.myServices,
                        onSection = { section = it },
                        onOpen = ::openTitle,
                        onPlay = { t ->
                            t.sources.minByOrNull { Services.order(it.service, prefs.myServices) }?.let { src ->
                                val r = launcher.launch(src)
                                if (r !is LaunchResult.DeepLinked) {
                                    // Show the title's page so the user can see the message / other services.
                                    openTitle(t, "hero/play")
                                    showResult(t, r)
                                }
                            }
                        },
                        onSearch = { push(Screen.Search(), "nav/search") },
                        onSettings = { push(Screen.Settings(), "nav/settings") },
                    )
                }

                is Screen.Detail -> {
                    val title = cat.titles.firstOrNull { it.id == screen.titleId }
                    if (title == null) {
                        LaunchedEffect(screen) { stack.removeAt(stack.lastIndex) }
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
                }

                is Screen.Search -> SearchScreen(
                    all = visible,
                    query = searchQuery,
                    onQuery = { searchQuery = it },
                    onOpen = ::openTitle,
                )

                is Screen.Settings -> SettingsScreen(
                    prefs = prefs,
                    catalog = cat,
                    isInstalled = { key -> launcher.isInstalled(Services[key]) },
                    appVersion = BuildConfig.VERSION_NAME,
                )
            }
        }
    }
}
