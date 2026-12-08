package com.christmasplus.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Catalog
import com.christmasplus.tv.data.UserPrefs
import com.christmasplus.tv.launch.Services

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    catalog: Catalog,
    isInstalled: (String) -> Boolean,
    appVersion: String,
) {

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Logo()
            Spacer(Modifier.height(16.dp))
            Heading("My Services")
            Text(
                "Turn on the services you subscribe to. They're listed first on every title, " +
                    "and you can hide everything else below.",
                color = Holiday.Frost, fontSize = 16.sp,
            )
            Spacer(Modifier.height(8.dp))
        }
        Services.all.forEach { s ->
            item(key = s.key) {
                ToggleRow(
                    label = s.name + if (s.free) "  ·  free" else "",
                    detail = if (isInstalled(s.key)) "App installed" else "App not installed on this TV",
                    on = prefs.hasService(s.key),
                    dot = s.color,
                    onToggle = { prefs.toggleService(s.key) },
                    modifier = Modifier.restoreFocus("settings/${s.key}"),
                )
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Heading("Display")
        }
        item {
            ToggleRow(
                label = "Only show titles on my services",
                detail = "Hide titles you can't watch with the services above",
                on = prefs.onlyMyServices,
                onToggle = { prefs.setOnlyMine(!prefs.onlyMyServices) },
            )
        }
        item {
            ToggleRow(
                label = "Falling snow",
                detail = "Turn off if your TV feels sluggish",
                on = prefs.snowEnabled,
                onToggle = { prefs.setSnow(!prefs.snowEnabled) },
            )
        }
        item {
            Spacer(Modifier.height(16.dp))
            Heading("About")
            Text(
                "Christmas+ $appVersion · Catalog v${catalog.version}" +
                    (if (catalog.updated.isNotBlank()) " (updated ${catalog.updated})" else "") +
                    " · ${catalog.titles.size} titles\n" +
                    "Christmas+ doesn't play or store video. Each title opens in the official app for " +
                    "its service. What's on each service changes often, so a few links may go stale.",
                color = Holiday.Frost, fontSize = 15.sp, lineHeight = 22.sp,
            )
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        color = Holiday.Gold,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun ToggleRow(
    label: String,
    detail: String,
    on: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Color? = null,
) {
    Surface(
        onClick = onToggle,
        modifier = modifier.width(760.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.05f),
            contentColor = Holiday.Snow,
            focusedContainerColor = Holiday.PineLight,
            focusedContentColor = Holiday.Snow,
        ),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot != null) {
                Box(Modifier.size(14.dp).background(dot, CircleShape))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(detail, fontSize = 14.sp, color = Holiday.Frost)
            }
            Box(
                Modifier
                    .background(if (on) Holiday.Cranberry else Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(if (on) "ON" else "OFF", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
