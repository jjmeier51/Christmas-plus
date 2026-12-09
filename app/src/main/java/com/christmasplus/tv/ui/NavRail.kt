package com.christmasplus.tv.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Section

/** Menu destinations: the browse sections plus Search and Settings. */
sealed interface NavTarget {
    data class Browse(val section: Section) : NavTarget
    data object Search : NavTarget
    data object Settings : NavTarget
}

private fun icon(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.White))
        .build()

// Material icon paths (Apache 2.0) for icons not in the core icon set.
private val MovieIcon = icon("movie", "M18 4l2 4h-3l-2-4h-2l2 4h-3l-2-4H8l2 4H7L5 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V4h-4z")
private val TvIcon = icon("tv", "M21 3H3c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h5v2h8v-2h5c1.1 0 1.99-.9 1.99-2L23 5c0-1.1-.9-2-2-2zm0 14H3V5h18v12z")
private val MusicIcon = icon("music", "M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z")
private val GiftIcon = icon(
    "gift",
    "M20 6h-2.18c.11-.31.18-.65.18-1 0-1.66-1.34-3-3-3-1.05 0-1.96.54-2.5 1.35l-.5.67-.5-.68C10.96 2.54 10.05 2 9 2 7.34 2 6 3.34 6 5c0 .35.07.69.18 1H4c-1.11 0-1.99.89-1.99 2L2 19c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V8c0-1.11-.89-2-2-2zm-5-2c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zM9 4c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zm11 15H4v-2h16v2zm0-5H4V8h5.08L7 10.83 8.62 12 11 8.76l1-1.36 1 1.36L15.38 12 17 10.83 14.92 8H20v6z",
)

private data class NavItem(val target: NavTarget, val label: String, val icon: ImageVector)

private val items = listOf(
    NavItem(NavTarget.Search, "Search", Icons.Filled.Search),
    NavItem(NavTarget.Browse(Section.Home), "Home", Icons.Filled.Home),
    NavItem(NavTarget.Browse(Section.Movies), "Movies", MovieIcon),
    NavItem(NavTarget.Browse(Section.Shows), "TV Shows", TvIcon),
    NavItem(NavTarget.Browse(Section.Hallmark), "Hallmark", Icons.Filled.Favorite),
    NavItem(NavTarget.Browse(Section.Free), "Free", GiftIcon),
    NavItem(NavTarget.Browse(Section.Music), "Music", MusicIcon),
    NavItem(NavTarget.Browse(Section.MyList), "My List", Icons.Filled.List),
)

/**
 * Netflix-style left menu: a slim column of icons that widens to show labels
 * while it has focus, darkening the screen behind it. [onExitRight] returns true if it moved focus itself.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NavRail(
    current: NavTarget,
    onSelect: (NavTarget) -> Unit,
    railFocus: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onExitRight: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(if (expanded) 250.dp else RailCollapsed.dp, label = "rail")
    val scrim by animateFloatAsState(if (expanded) 1f else 0f, label = "scrim")

    Box(modifier.fillMaxHeight()) {
        // Darken the content behind the open menu.
        Box(
            Modifier
                .fillMaxHeight()
                .width(560.dp)
                .alpha(scrim)
                .background(Brush.horizontalGradient(listOf(Color(0xF2000000), Color(0xB3000000), Color.Transparent)))
        )
        Column(
            Modifier
                .fillMaxHeight()
                .width(width)
                .background(
                    Brush.horizontalGradient(
                        listOf(Holiday.Ink.copy(alpha = if (expanded) 0f else 0.85f), Color.Transparent)
                    )
                )
                .padding(vertical = 26.dp, horizontal = 12.dp)
                .onFocusChanged {
                    expanded = it.hasFocus
                    onFocusChanged(it.hasFocus)
                }
                .focusRestorer { railFocus }
                // Leaving to the right returns to where you were on the page, not the nearest card.
                .onPreviewKeyEvent { e ->
                    e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight && onExitRight()
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.height(44.dp).padding(start = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (expanded) Wordmark(size = 30) else Text("C+", style = MaterialTheme.typography.titleLarge, color = Holiday.Crimson)
            }
            Spacer(Modifier.height(40.dp))
            items.forEach { item ->
                RailButton(
                    item.label, item.icon, selected = item.target == current, expanded = expanded,
                    onClick = { onSelect(item.target) },
                    modifier = if (item.target == current) Modifier.focusRequester(railFocus) else Modifier,
                )
            }
            Spacer(Modifier.weight(1f))
            RailButton(
                "Settings", Icons.Filled.Settings, selected = current == NavTarget.Settings, expanded = expanded,
                onClick = { onSelect(NavTarget.Settings) },
                modifier = if (current == NavTarget.Settings) Modifier.focusRequester(railFocus) else Modifier,
            )
        }
    }
}

@Composable
private fun RailButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(46.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (selected) Holiday.Snow else Holiday.Mist,
            focusedContainerColor = Holiday.Snow,
            focusedContentColor = Holiday.Ink,
        ),
    ) {
        Row(Modifier.fillMaxHeight().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
            if (expanded) {
                Spacer(Modifier.width(18.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
        if (selected && !expanded) {
            // Small crimson marker under the current section's icon.
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 4.dp)
                    .size(width = 16.dp, height = 3.dp)
                    .background(Holiday.Crimson, RoundedCornerShape(2.dp))
            )
        }
    }
}
