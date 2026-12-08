package com.christmasplus.tv.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.christmasplus.tv.data.Title
import com.christmasplus.tv.launch.Services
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

val CardWidth = 240.dp
val CardHeight = 135.dp

private val ornaments = listOf("❄", "★", "✦", "❅", "✧", "❆")

fun paletteFor(title: Title): List<Color> =
    Holiday.cardPalettes[abs(title.id.hashCode()) % Holiday.cardPalettes.size]

/** Artwork for a title: its thumbnail if it has one, otherwise a generated festive card. */
@Composable
fun TitleArt(title: Title, modifier: Modifier = Modifier, large: Boolean = false) {
    val colors = paletteFor(title)
    Box(modifier.background(Brush.linearGradient(colors))) {
        val img = title.imageUrl
        if (img != null) {
            AsyncImage(
                model = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xE6000000))
                )
            )
        } else {
            Text(
                text = ornaments[abs(title.id.hashCode() / 7) % ornaments.size],
                fontSize = if (large) 220.sp else 96.sp,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (large) 24.dp else 8.dp)
                    .alpha(0.12f),
            )
        }
        if (!large) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = title.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                    ),
                    color = Holiday.Snow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    title.year?.let {
                        Text("$it", fontSize = 12.sp, color = Holiday.Frost)
                        Spacer(Modifier.width(8.dp))
                    }
                    title.sources.map { it.service }.distinct().take(4).forEach { key ->
                        Box(
                            Modifier
                                .padding(end = 4.dp)
                                .size(8.dp)
                                .background(Services[key].color, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TitleCard(
    title: Title,
    onClick: () -> Unit,
    focusId: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(CardWidth, CardHeight)
            .restoreFocus(focusId),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, Holiday.Gold), shape = RoundedCornerShape(10.dp)),
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Holiday.Pine,
            focusedContainerColor = Holiday.Pine,
        ),
    ) {
        TitleArt(title, Modifier.fillMaxSize())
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
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
            color = Holiday.Snow,
            modifier = Modifier.padding(start = 48.dp, bottom = 10.dp),
        )
        LazyRow(
            modifier = Modifier.focusRestorer(),
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            items(titles, key = { it.id }) { t ->
                val key = "$rowKey/${t.id}"
                TitleCard(
                    title = t,
                    onClick = { onOpen(t, key) },
                    focusId = key,
                )
            }
        }
    }
}

/** Small rounded label, e.g. a genre or a service name. */
@Composable
fun Pill(text: String, color: Color = Holiday.PineLight, textColor: Color = Holiday.Snow) {
    Box(
        Modifier
            .background(color, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 13.sp, color = textColor, fontWeight = FontWeight.Medium)
    }
}

/** A pill-shaped button for menus and actions, styled for the TV remote. */
@Composable
fun HolidayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accent: Color = Holiday.Cranberry,
    leading: String? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.08f),
            contentColor = Holiday.Snow,
            focusedContainerColor = Holiday.Snow,
            focusedContentColor = Holiday.Evergreen,
        ),
    ) {
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                Text(leading, fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
