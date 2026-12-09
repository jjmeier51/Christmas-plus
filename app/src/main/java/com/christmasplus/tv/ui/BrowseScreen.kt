package com.christmasplus.tv.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Section
import com.christmasplus.tv.data.Shelf
import com.christmasplus.tv.data.Title
import com.christmasplus.tv.launch.Services
import kotlinx.coroutines.delay

/** Left edge of browse content: clears the collapsed menu. */
val ContentStart = (RailCollapsed + 30).dp
private val SpotlightHeight = 292.dp

/**
 * A browse page (Home, Movies, Hallmark…): a spotlight showing whatever title is focused,
 * with rows of cards underneath that scroll so the focused row always sits in the same place.
 */
@Composable
fun BrowseScreen(
    section: Section,
    shelves: List<Shelf>,
    spotlight: Title?,
    countdown: String,
    myServices: Set<String>,
    listState: LazyListState,
    onSpotlight: (Title) -> Unit,
    onFocusKey: (String) -> Unit,
    onOpen: (Title, String) -> Unit,
    onPlay: (Title) -> Unit,
    animate: Boolean = true,
) {
    // Update the spotlight shortly after focus settles, so scrolling quickly stays smooth.
    var focused by remember { mutableStateOf<Title?>(null) }
    LaunchedEffect(focused) {
        val f = focused ?: return@LaunchedEffect
        delay(220)
        onSpotlight(f)
    }

    Box(Modifier.fillMaxSize()) {
        // Backdrop art, top right, fading into the page.
        if (spotlight != null) {
            Crossfade(
                targetState = spotlight,
                animationSpec = tween(if (animate) 450 else 0),
                label = "backdrop",
                modifier = Modifier.align(Alignment.TopEnd).fillMaxWidth(0.66f).height(SpotlightHeight + 70.dp),
            ) { t ->
                Box(Modifier.fillMaxSize()) {
                    TitleArt(t, Modifier.fillMaxSize(), showTitle = false)
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(0f to Holiday.Ink, 0.35f to Holiday.Ink.copy(alpha = 0.6f), 0.7f to Color.Transparent)
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(0.45f to Color.Transparent, 1f to Holiday.Ink)
                        )
                    )
                }
            }
        }

        CountdownPill(countdown, Modifier.align(Alignment.TopEnd).padding(top = 26.dp, end = 36.dp))

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(SpotlightHeight)) {
                if (spotlight != null) {
                    Spotlight(
                        title = spotlight,
                        myServices = myServices,
                        onPlay = { onPlay(spotlight) },
                        onInfo = { onOpen(spotlight, "spot/info") },
                        onFocusKey = onFocusKey,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = ContentStart, bottom = 14.dp),
                    )
                }
            }

            if (shelves.isEmpty()) {
                Text(
                    text = if (section == Section.MyList) "Nothing here yet. Open any title and choose “My List” to save it."
                    else "Nothing to show. Check which services are switched on in Settings.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Holiday.Frost,
                    modifier = Modifier.padding(start = ContentStart, top = 24.dp),
                )
            } else {
                // Keep the focused row's cards just under the spotlight (label stays visible).
                Box(Modifier.fillMaxWidth().weight(1f)) { PivotScrolling(pivot = 34.dp) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 140.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(shelves, key = { it.key }) { shelf ->
                            TitleRow(
                                label = shelf.label,
                                titles = shelf.titles,
                                rowKey = shelf.key,
                                onOpen = onOpen,
                                startPadding = ContentStart,
                                onFocused = { t, key ->
                                    focused = t
                                    onFocusKey(key)
                                },
                            )
                        }
                    }
                } }
            }
        }
    }
}

@Composable
private fun Spotlight(
    title: Title,
    myServices: Set<String>,
    onPlay: () -> Unit,
    onInfo: () -> Unit,
    onFocusKey: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(560.dp)) {
        val kicker = title.kicker ?: when {
            title.pick > 0 -> "Your pick"
            title.featured -> "Featured"
            else -> title.genres.firstOrNull()
        }
        kicker?.let {
            Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = Holiday.Gold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
        }
        val big = title.title.length <= 22
        Text(
            text = title.title.uppercase(),
            fontFamily = Bebas,
            fontSize = if (big) 62.sp else 44.sp,
            lineHeight = if (big) 58.sp else 42.sp,
            color = Holiday.Snow,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        MetaRow(title)
        Spacer(Modifier.height(10.dp))
        Text(
            text = title.description,
            style = MaterialTheme.typography.bodyMedium,
            color = Holiday.Frost,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(16.dp))
        val best = title.sources.minByOrNull { Services.order(it.service, myServices) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (best != null) {
                ActionButton(
                    text = "Watch on ${Services[best.service].name}",
                    leading = "▶",
                    primary = true,
                    onClick = onPlay,
                    modifier = Modifier.restoreFocus("spot/play").onFocusChanged { if (it.isFocused) onFocusKey("spot/play") },
                )
            }
            ActionButton(
                text = "More Info",
                leading = "ⓘ",
                onClick = onInfo,
                modifier = Modifier.restoreFocus("spot/info").onFocusChanged { if (it.isFocused) onFocusKey("spot/info") },
            )
        }
    }
}

/** Year · rating · runtime, plus a gold FREE tag when it costs nothing to watch. */
@Composable
fun MetaRow(title: Title) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title.isFree) Tag("FREE", color = Holiday.Gold, textColor = Holiday.Ink)
        Text(title.metaLine, style = MaterialTheme.typography.labelLarge, color = Holiday.Snow.copy(alpha = 0.85f), maxLines = 1)
    }
}

@Composable
fun CountdownPill(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("❄", color = Holiday.Gold, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Holiday.Snow)
    }
}
