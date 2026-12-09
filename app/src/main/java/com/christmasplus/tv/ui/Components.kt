package com.christmasplus.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.christmasplus.tv.data.Title
import kotlin.math.abs

/**
 * Remembers which element should get focus when a screen is shown again
 * (e.g. the card you opened, after pressing Back). Consumed once used.
 */
class PendingFocus {
    var key by mutableStateOf<String?>(null)
}

val LocalPendingFocus = staticCompositionLocalOf { PendingFocus() }

/** Gives this element focus if it's the one recorded in [LocalPendingFocus]. */
@Composable
fun Modifier.restoreFocus(key: String): Modifier {
    val pending = LocalPendingFocus.current
    val fr = remember { FocusRequester() }
    if (pending.key == key) {
        LaunchedEffect(key) {
            withFrameNanos { }  // let layout finish first
            if (runCatching { fr.requestFocus() }.isSuccess) pending.key = null
        }
    }
    return this.focusRequester(fr)
}

/**
 * Keeps the focused item at a fixed spot instead of scrolling the minimum amount, the way
 * TV apps do: rows snap so the focused row sits under the spotlight, cards keep to the left.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PivotScrolling(pivot: Dp, content: @Composable () -> Unit) {
    val px = with(LocalDensity.current) { pivot.toPx() }
    val spec = remember(px) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                offset - px
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}

val CardWidth = 216.dp
val CardHeight = 122.dp
const val RailCollapsed = 76

private val ornaments = listOf("❄", "✦", "❅", "✧", "❆")

fun paletteFor(title: Title): List<Color> =
    Holiday.cardPalettes[abs(title.id.hashCode()) % Holiday.cardPalettes.size]

/** CHRISTMAS+ wordmark in the display face. */
@Composable
fun Wordmark(modifier: Modifier = Modifier, size: Int = 34) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Holiday.Crimson)) { append("CHRISTMAS") }
            withStyle(SpanStyle(color = Holiday.Gold)) { append("+") }
        },
        fontFamily = Bebas,
        fontSize = size.sp,
        letterSpacing = 1.sp,
        modifier = modifier,
    )
}

/** Artwork for a title: its image if it has one, otherwise a designed title card. */
@Composable
fun TitleArt(title: Title, modifier: Modifier = Modifier, showTitle: Boolean = true, crossfade: Boolean = false) {
    val colors = paletteFor(title)
    Box(modifier.background(Brush.linearGradient(colors))) {
        val img = title.imageUrl
        if (img != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(img).crossfade(crossfade).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = ornaments[abs(title.id.hashCode() / 7) % ornaments.size],
                fontSize = 120.sp,
                color = Color.White,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).alpha(0.08f),
            )
            if (showTitle) {
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    title.kicker?.let {
                        Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = Holiday.Gold, maxLines = 1)
                    }
                    Text(
                        text = title.title.uppercase(),
                        fontFamily = Bebas,
                        fontSize = 30.sp,
                        lineHeight = 28.sp,
                        color = Holiday.Snow,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A 16:9 card with the title underneath, like a streaming app row. */
@Composable
fun TitleCard(
    title: Title,
    onClick: () -> Unit,
    focusId: String,
    modifier: Modifier = Modifier,
    onFocused: (Title) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier.width(CardWidth)) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(CardWidth, CardHeight)
                .restoreFocus(focusId)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocused(title)
                },
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.5.dp, Holiday.Snow), shape = RoundedCornerShape(8.dp)),
            ),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Holiday.Surface,
                focusedContainerColor = Holiday.Surface,
            ),
            glow = ClickableSurfaceDefaults.glow(),
        ) {
            TitleArt(title, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(if (focused) 12.dp else 8.dp))
        Text(
            text = if (title.isEpisode) listOfNotNull(title.episodeCode, title.title).joinToString("  ·  ") else title.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (focused) Holiday.Snow else Holiday.Mist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A labelled horizontal row of title cards. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TitleRow(
    label: String,
    titles: List<Title>,
    rowKey: String,
    onOpen: (Title, String) -> Unit,
    modifier: Modifier = Modifier,
    startPadding: Dp = 40.dp,
    onFocused: (Title, String) -> Unit = { _, _ -> },
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Holiday.Snow,
            modifier = Modifier.padding(start = startPadding, bottom = 2.dp),
        )
        PivotScrolling(pivot = startPadding) {
            LazyRow(
                modifier = Modifier.focusRestorer(),
                contentPadding = PaddingValues(start = startPadding, end = 80.dp, top = 10.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(titles, key = { it.id }) { t ->
                    val key = "$rowKey/${t.id}"
                    TitleCard(title = t, onClick = { onOpen(t, key) }, focusId = key, onFocused = { onFocused(it, key) })
                }
            }
        }
    }
}

/** Small rounded label, e.g. a rating or "Free". */
@Composable
fun Tag(text: String, color: Color = Color.White.copy(alpha = 0.12f), textColor: Color = Holiday.Snow) {
    Box(
        Modifier
            .background(color, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = textColor)
    }
}

/** Primary (white) or secondary (glass) action button, Netflix-style. */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    leading: String? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(6.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            // Only the focused button is solid white, so it's always clear which one is selected.
            containerColor = Color.White.copy(alpha = if (primary) 0.24f else 0.13f),
            contentColor = Holiday.Snow,
            focusedContainerColor = Holiday.Snow,
            focusedContentColor = Holiday.Ink,
        ),
    ) {
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                Text(leading, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Pill-shaped chip for quick filters (search). */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Holiday.Crimson else Color.White.copy(alpha = 0.10f),
            contentColor = Holiday.Snow,
            focusedContainerColor = Holiday.Snow,
            focusedContentColor = Holiday.Ink,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp))
    }
}
