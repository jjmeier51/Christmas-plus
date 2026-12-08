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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import androidx.compose.ui.focus.FocusDirection
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.Title

private val quickSearches = listOf("Santa", "Grinch", "Scrooge", "Snow", "Elf", "Reindeer", "Romance", "Kids", "Free")

@Composable
fun SearchScreen(
    all: List<Title>,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (Title, String) -> Unit,
) {
    val results = remember(query, all) {
        if (query.equals("free", ignoreCase = true)) all.filter { it.isFree } else Shelves.search(all, query)
    }
    var fieldFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
        Row(Modifier.padding(horizontal = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo()
            Spacer(Modifier.width(32.dp))
            Box(
                Modifier
                    .width(560.dp)
                    .background(Holiday.Pine, RoundedCornerShape(50))
                    .border(2.dp, if (fieldFocused) Holiday.Gold else Holiday.PineLight, RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                if (query.isEmpty()) {
                    Text("🔍  Search titles, services, genres…", color = Holiday.Frost, fontSize = 20.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Holiday.Snow, fontSize = 20.sp),
                    cursorBrush = SolidColor(Holiday.Gold),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .restoreFocus("search/field")
                        .onFocusChanged { fieldFocused = it.isFocused },
                )
            }
        }
        Row(
            Modifier.padding(start = 48.dp, top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            quickSearches.forEach { q ->
                HolidayButton(
                    text = q,
                    selected = query.equals(q, ignoreCase = true),
                    onClick = { onQuery(q) },
                    modifier = Modifier.restoreFocus("search/q/$q"),
                )
            }
        }
        Text(
            text = when {
                query.isBlank() -> "Type with the remote, or pick a quick search above."
                results.isEmpty() -> "No matches for “$query”."
                else -> "${results.size} result${if (results.size == 1) "" else "s"}"
            },
            color = Holiday.Frost,
            fontSize = 16.sp,
            modifier = Modifier.padding(start = 48.dp, top = 18.dp, bottom = 4.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CardWidth + 18.dp),
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(results, key = { it.id }) { t ->
                val key = "search/${t.id}"
                TitleCard(title = t, onClick = { onOpen(t, key) }, focusId = key)
            }
        }
    }
}
