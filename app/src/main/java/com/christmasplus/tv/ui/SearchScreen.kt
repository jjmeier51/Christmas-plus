package com.christmasplus.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.Title

private val quickSearches = listOf(
    "Elf", "Santa Clause", "Grinch", "Home Alone", "Friends", "The Office", "Hallmark", "Scrooge", "Animated", "Free",
)

@Composable
fun SearchScreen(
    all: List<Title>,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (Title, String) -> Unit,
    onFocusKey: (String) -> Unit = {},
) {
    val results = remember(query, all) {
        when {
            query.equals("free", ignoreCase = true) -> all.filter { it.isFree }
            query.equals("animated", ignoreCase = true) -> all.filter { "animated" in it.genres }
            else -> Shelves.search(all, query)
        }
    }
    var fieldFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(Modifier.fillMaxSize().padding(top = 34.dp)) {
        Row(
            Modifier
                .padding(start = ContentStart)
                .width(620.dp)
                .background(Color.White.copy(alpha = if (fieldFocused) 0.16f else 0.08f), RoundedCornerShape(8.dp))
                .border(2.dp, if (fieldFocused) Holiday.Snow else Color.Transparent, RoundedCornerShape(8.dp))
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Holiday.Frost, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Movies, shows, Hallmark, services…", style = MaterialTheme.typography.titleMedium, color = Holiday.Mist)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = Holiday.Snow),
                    cursorBrush = SolidColor(Holiday.Crimson),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .restoreFocus("search/field")
                        .onFocusChanged {
                            fieldFocused = it.isFocused
                            if (it.isFocused) onFocusKey("search/field")
                        },
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(start = ContentStart, end = 48.dp, top = 18.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(quickSearches) { q ->
                Chip(
                    text = q,
                    selected = query.equals(q, ignoreCase = true),
                    onClick = { onQuery(q) },
                    modifier = Modifier.restoreFocus("search/q/$q").onFocusChanged { if (it.isFocused) onFocusKey("search/q/$q") },
                )
            }
        }
        Text(
            text = when {
                query.isBlank() -> "Type with the remote, or pick a suggestion."
                results.isEmpty() -> "No matches for “$query”."
                else -> "Results for “$query”  ·  ${results.size}"
            },
            style = MaterialTheme.typography.titleSmall,
            color = Holiday.Frost,
            modifier = Modifier.padding(start = ContentStart, top = 14.dp, bottom = 2.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CardWidth + 14.dp),
            contentPadding = PaddingValues(start = ContentStart, end = 40.dp, top = 14.dp, bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(results, key = { it.id }) { t ->
                val key = "search/${t.id}"
                TitleCard(title = t, onClick = { onOpen(t, key) }, focusId = key, onFocused = { onFocusKey(key) })
            }
        }
    }
}
