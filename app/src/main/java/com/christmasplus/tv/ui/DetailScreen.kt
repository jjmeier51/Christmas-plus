package com.christmasplus.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Source
import com.christmasplus.tv.data.Title
import com.christmasplus.tv.launch.Services
import com.christmasplus.tv.launch.StreamingService

/** A message shown under the watch buttons after trying to open a service. */
sealed interface DetailNotice {
    data class Info(val text: String) : DetailNotice
    data class NeedsApp(val service: StreamingService) : DetailNotice
}

/** Notes that only repeat the episode number, already shown above. */
private val EPISODE_NOTE = Regex("""Season \d+, Episode \d+\.?""")

/** Full-screen title page: backdrop art, details, a button per service and related titles. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    title: Title,
    related: List<Title>,
    myServices: Set<String>,
    inMyList: Boolean,
    isInstalled: (String) -> Boolean,
    notice: DetailNotice?,
    onWatch: (Source) -> Unit,
    onToggleList: () -> Unit,
    onGetApp: (StreamingService) -> Unit,
    onOpenRelated: (Title, String) -> Unit,
) {
    val sources = title.sources.sortedBy { Services.order(it.service, myServices) }
    val start = 64.dp

    Box(Modifier.fillMaxSize().background(Holiday.Ink)) {
        // Full-bleed backdrop, darkened on the left and bottom so text stays readable.
        Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(0.78f).fillMaxSize()) {
            TitleArt(title, Modifier.fillMaxSize(), showTitle = false)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(0f to Holiday.Ink, 0.45f to Holiday.Ink.copy(alpha = 0.55f), 1f to Color.Transparent)
                )
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 0.95f to Holiday.Ink)))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "header") {
                Column(
                    Modifier
                        .heightIn(min = 400.dp)
                        .padding(start = start, top = 44.dp, end = 64.dp)
                        .width(640.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Wordmark(size = 22, modifier = Modifier.padding(bottom = 22.dp))
                    title.kicker?.let {
                        Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = Holiday.Gold)
                        Spacer(Modifier.height(4.dp))
                    }
                    val big = title.title.length <= 20
                    Text(
                        text = title.title.uppercase(),
                        fontFamily = Bebas,
                        fontSize = if (big) 76.sp else 54.sp,
                        lineHeight = if (big) 70.sp else 52.sp,
                        color = Holiday.Snow,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (title.isEpisode && title.show != null) {
                        Text(
                            "${title.show} — Season ${title.season}, Episode ${title.episode}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Holiday.Snow,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    MetaRow(title)
                    if (title.genres.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            title.genres.joinToString("  ·  ") { it.replaceFirstChar { c -> c.uppercase() } },
                            style = MaterialTheme.typography.labelMedium,
                            color = Holiday.Mist,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        title.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Holiday.Snow.copy(alpha = 0.9f),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(22.dp))

                    if (sources.isEmpty()) {
                        Text(
                            "Not streaming on any supported service right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Holiday.Frost,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        sources.forEachIndexed { i, src ->
                            val service = Services[src.service]
                            val installed = isInstalled(src.service)
                            ActionButton(
                                text = when {
                                    i == 0 -> "Watch on ${service.name}"
                                    else -> service.name
                                } + if (!installed) " · Get app" else "",
                                leading = if (i == 0) "▶" else null,
                                primary = i == 0,
                                onClick = { onWatch(src) },
                                modifier = Modifier.restoreFocus(if (i == 0) "detail/first" else "detail/src/${src.service}"),
                            )
                        }
                        ActionButton(
                            text = "My List",
                            leading = if (inMyList) "✓" else "+",
                            onClick = onToggleList,
                            modifier = Modifier.restoreFocus(if (sources.isEmpty()) "detail/first" else "detail/list"),
                        )
                    }
                    sources.firstNotNullOfOrNull { s -> s.note?.takeUnless { EPISODE_NOTE.matches(it) } }?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = Holiday.Frost)
                    }
                    when (notice) {
                        is DetailNotice.Info -> NoticeBox {
                            Text(notice.text, style = MaterialTheme.typography.bodyMedium, color = Holiday.Snow)
                        }
                        is DetailNotice.NeedsApp -> NoticeBox {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${notice.service.name} isn't installed on this TV.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Holiday.Snow,
                                )
                                Spacer(Modifier.width(16.dp))
                                ActionButton(
                                    text = "Get it from the Appstore",
                                    onClick = { onGetApp(notice.service) },
                                    modifier = Modifier.restoreFocus("detail/getapp"),
                                )
                            }
                        }
                        null -> {}
                    }
                }
            }
            if (related.isNotEmpty()) {
                item(key = "related") {
                    TitleRow(
                        label = if (title.isEpisode && title.show != null) "More from ${title.show}" else "More Like This",
                        titles = related,
                        rowKey = "related",
                        onOpen = onOpenRelated,
                        startPadding = start,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBox(content: @Composable () -> Unit) {
    Spacer(Modifier.height(14.dp))
    Box(
        Modifier
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) { content() }
}
