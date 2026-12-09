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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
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
    onFocusKey: (String) -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ContentStart, end = 48.dp, top = 34.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = Holiday.Snow)
            Spacer(Modifier.height(18.dp))
            Heading("My services")
            Text(
                "Switch on the services you subscribe to. They come first on every title, " +
                    "and you can hide the rest below.",
                style = MaterialTheme.typography.bodyMedium, color = Holiday.Frost,
            )
            Spacer(Modifier.height(8.dp))
        }
        Services.all.forEachIndexed { i, s ->
            item(key = s.key) {
                val key = if (i == 0) "settings/first" else "settings/${s.key}"
                ToggleRow(
                    label = s.name + if (s.free) "  ·  Free" else "",
                    detail = if (isInstalled(s.key)) "App installed" else "App not installed on this TV",
                    on = prefs.hasService(s.key),
                    dot = s.color,
                    onToggle = { prefs.toggleService(s.key) },
                    modifier = Modifier.restoreFocus(key).onFocusChanged { if (it.isFocused) onFocusKey(key) },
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
                "Christmas+ $appVersion  ·  Catalog v${catalog.version}" +
                    (if (catalog.updated.isNotBlank()) " (updated ${catalog.updated})" else "") +
                    "  ·  ${catalog.titles.size} titles\n" +
                    "Christmas+ doesn't play or store video. Each title opens in the official app for " +
                    "its service. What's on each service changes often, so a few links may go stale.",
                style = MaterialTheme.typography.bodySmall, color = Holiday.Frost,
                modifier = Modifier.width(720.dp),
            )
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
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
        modifier = modifier.width(720.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.05f),
            contentColor = Holiday.Snow,
            focusedContainerColor = Holiday.Snow,
            focusedContentColor = Holiday.Ink,
        ),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot != null) {
                Box(Modifier.size(12.dp).background(dot, CircleShape))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Holiday.Mist)
            }
            Switch(on)
        }
    }
}

/** A small on/off switch. */
@Composable
private fun Switch(on: Boolean) {
    Box(
        Modifier
            .size(width = 44.dp, height = 24.dp)
            .background(if (on) Holiday.Crimson else Color.Gray.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(18.dp).background(Color.White, CircleShape))
    }
}
