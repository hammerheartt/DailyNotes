package com.example.dailynotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.MAX_ITEM_TEXT_LENGTH
import com.example.dailynotes.data.SearchResult

private const val MAX_LINES_PER_RESULT = 3

/** Only draws the search. What is found is decided by search() in Models.kt. */
@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SearchResult>,
    onOpenBlock: (Block) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    BackHandler { onBack() }

    // New text means new results, so start at the top again.
    LaunchedEffect(query) {
        listState.scrollToItem(0)
    }

    Column(modifier = modifier) {
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onBack = onBack,
            modifier = Modifier.padding(12.dp)
        )

        if (results.isNotEmpty()) {
            // fill = false: only as high as the results. imePadding: it ends above the keyboard.
            Panel(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .closeKeyboardOnTouch()
                    .imePadding()
                    .padding(horizontal = 12.dp)
            ) {
                LazyColumn(state = listState) {
                    itemsIndexed(results) { index, result ->
                        if (index > 0) RowLine(Modifier.padding(horizontal = 20.dp))
                        ResultRow(result, onClick = { onOpenBlock(result.block) })
                    }
                }
            }
        } else if (query.isNotBlank()) {
            Text(
                text = "Nothing found.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Opens the keyboard, but not when you come back from a result.
    LaunchedEffect(Unit) {
        if (query.isEmpty()) focusRequester.requestFocus()
    }

    TextField(
        value = query,
        onValueChange = { onQueryChange(it.take(MAX_ITEM_TEXT_LENGTH)) },
        placeholder = { Text("Search") },
        leadingIcon = { IconAction(R.drawable.ic_back, "Back", onBack) },
        singleLine = true,
        // The results are already there, so the Search key only closes the keyboard.
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = CircleShape,
        colors = pillFieldColors(),
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester)
    )
}

/** Title and tab, and below them the tasks or note lines that were found. */
@Composable
private fun ResultRow(result: SearchResult, onClick: () -> Unit) {
    val block = result.block
    val grey = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (block.isActive) block.tab.label else "${block.tab.label}, paused",
                style = MaterialTheme.typography.labelMedium,
                color = grey,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        for (line in result.lines.take(MAX_LINES_PER_RESULT)) {
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = grey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}
