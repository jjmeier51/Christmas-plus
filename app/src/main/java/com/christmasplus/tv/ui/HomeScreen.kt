package com.christmasplus.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Section
import com.christmasplus.tv.data.Shelf
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.Title
import com.christmasplus.tv.launch.Services

@Composable
fun Logo(modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Holiday.Snow)) { append("Christmas") }
            withStyle(SpanStyle(color = Holiday.Gold)) { append("+") }
        },
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    section: Section,
    shelves: List<Shelf>,
    hero: Title?,
    listState: LazyListState,
    myServices: Set<String>,
    onSection: (Section) -> Unit,
    onOpen: (Title, String) -> Unit,
    onPlay: (Title) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 60.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(key = "topbar") {
            TopBar(section, onSection, onSearch, onSettings)
        }
        if (section == Section.Home && hero != null) {
            item(key = "hero") {
                Hero(hero, myServices, onPlay = onPlay, onInfo = { onOpen(hero, "hero/info") })
            }
        }
        if (shelves.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = if (section == Section.MyList)
                        "Your list is empty. Open any title and choose “Add to My List”."
                    else
                        "Nothing here yet. Check Settings → My Services, or the catalog.",
                    color = Holiday.Frost,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(48.dp),
                )
            }
        }
        items(shelves, key = { it.key }) { shelf ->
            TitleRow(
                label = shelf.label,
                titles = shelf.titles,
                rowKey = shelf.key,
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun TopBar(
    section: Section,
    onSection: (Section) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo()
            Spacer(Modifier.weight(1f))
            Text("🎄 " + Shelves.countdown(), color = Holiday.Gold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        // Scrolls sideways if the buttons don't fit; focus moves keep the focused one on screen.
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 48.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Section.entries.forEach { s ->
                HolidayButton(
                    text = s.label,
                    selected = s == section,
                    onClick = { onSection(s) },
                    modifier = Modifier.restoreFocus("nav/${s.name}"),
                )
            }
            HolidayButton(text = "Search", leading = "🔍", onClick = onSearch, modifier = Modifier.restoreFocus("nav/search"))
            HolidayButton(text = "Settings", leading = "⚙", onClick = onSettings, modifier = Modifier.restoreFocus("nav/settings"))
        }
    }
}

@Composable
private fun Hero(
    title: Title,
    myServices: Set<String>,
    onPlay: (Title) -> Unit,
    onInfo: () -> Unit,
) {
    val best = title.sources.minByOrNull { Services.order(it.service, myServices) }

    Box(
        Modifier
            .fillMaxWidth()
            .height(330.dp)
            .padding(horizontal = 48.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        TitleArt(
            title,
            large = true,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(0f to Color(0xF2050D0A), 0.6f to Color(0x99050D0A), 1f to Color.Transparent)
                )
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 36.dp)
                .width(620.dp)
        ) {
            Text("★ FEATURED", color = Holiday.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                title.title,
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                color = Holiday.Snow,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(title.metaLine, color = Holiday.Frost, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                title.description,
                color = Holiday.Snow.copy(alpha = 0.9f),
                fontSize = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (best != null) {
                    HolidayButton(
                        text = "Watch on ${Services[best.service].name}",
                        leading = "▶",
                        selected = true,
                        onClick = { onPlay(title) },
                        modifier = Modifier.restoreFocus("hero/play"),
                    )
                }
                HolidayButton(text = "More Info", leading = "ℹ", onClick = onInfo, modifier = Modifier.restoreFocus("hero/info"))
            }
        }
    }
}
