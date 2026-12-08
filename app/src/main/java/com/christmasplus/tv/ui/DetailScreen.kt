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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        item(key = "header") {
            Box(Modifier.fillMaxWidth().heightIn(min = 470.dp)) {
                TitleArt(title, large = true, modifier = Modifier.matchParentSize())
                Box(
                    Modifier.matchParentSize().background(
                        Brush.horizontalGradient(0f to Color(0xFA050D0A), 0.55f to Color(0xCC050D0A), 1f to Color(0x33050D0A))
                    )
                )
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(0.7f to Color.Transparent, 1f to Holiday.Evergreen)
                    )
                )
                Column(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 56.dp, top = 28.dp, bottom = 24.dp)
                        .width(760.dp)
                ) {
                    Logo(Modifier.padding(bottom = 18.dp))
                    Text(
                        title.title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                        ),
                        color = Holiday.Snow,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(title.metaLine, color = Holiday.Frost, fontSize = 17.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        title.genres.forEach { Pill(it.replaceFirstChar { c -> c.uppercase() }) }
                        if (title.isFree) Pill("Free", color = Holiday.Gold, textColor = Holiday.Evergreen)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(title.description, color = Holiday.Snow.copy(alpha = 0.92f), fontSize = 19.sp, lineHeight = 27.sp)
                    Spacer(Modifier.height(22.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        sources.forEachIndexed { i, src ->
                            val service = Services[src.service]
                            val mine = myServices.isEmpty() || src.service in myServices
                            HolidayButton(
                                text = "Watch on ${service.name}" + if (!isInstalled(src.service)) "  (not installed)" else "",
                                leading = "▶",
                                selected = i == 0 && mine,
                                accent = Holiday.Cranberry,
                                onClick = { onWatch(src) },
                                modifier = Modifier.restoreFocus(if (i == 0) "detail/first" else "detail/src/${src.service}"),
                            )
                        }
                        HolidayButton(
                            text = if (inMyList) "In My List" else "Add to My List",
                            leading = if (inMyList) "✓" else "+",
                            onClick = onToggleList,
                            modifier = Modifier.restoreFocus(if (sources.isEmpty()) "detail/first" else "detail/list"),
                        )
                    }
                    sources.firstOrNull { it.note != null }?.note?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, color = Holiday.Frost, fontSize = 14.sp)
                    }
                    when (notice) {
                        is DetailNotice.Info -> NoticeBox { Text(notice.text, color = Holiday.Snow, fontSize = 16.sp) }
                        is DetailNotice.NeedsApp -> NoticeBox {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${notice.service.name} isn't installed on this TV.",
                                    color = Holiday.Snow, fontSize = 16.sp,
                                )
                                Spacer(Modifier.width(16.dp))
                                HolidayButton(
                                    modifier = Modifier.restoreFocus("detail/getapp"),
                                    text = "Get it from the Appstore",
                                    onClick = { onGetApp(notice.service) },
                                )
                            }
                        }
                        null -> {}
                    }
                }
            }
        }
        if (related.isNotEmpty()) {
            item(key = "related") {
                TitleRow(
                    label = "More Like This",
                    titles = related,
                    rowKey = "related",
                    onOpen = onOpenRelated,
                )
            }
        }
    }
}

@Composable
private fun NoticeBox(content: @Composable () -> Unit) {
    Spacer(Modifier.height(14.dp))
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) { content() }
}
