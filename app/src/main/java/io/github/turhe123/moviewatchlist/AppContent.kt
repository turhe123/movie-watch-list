package io.github.turhe123.moviewatchlist

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.random.Random

private fun storeFile(c: Context) = File(c.filesDir, "titles.txt")

private fun load(c: Context): List<Item> =
    runCatching { WatchLogic.decode(storeFile(c).takeIf { it.exists() }?.readText().orEmpty()) }
        .getOrDefault(emptyList())

@Composable
fun AppContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(load(context)) }
    fun change(new: List<Item>) {
        items = new
        runCatching { storeFile(context).writeText(WatchLogic.encode(new)) }
    }

    var adding by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun closeAdd() {
        focus.clearFocus()
        keyboard?.hide()
        adding = false
    }
    if (adding) {
        BackHandler { closeAdd() }
        AddScreen(
            modifier,
            onCancel = { closeAdd() },
            onSave = { title, isShow, note ->
                val r = WatchLogic.add(items, title, isShow, note, System.currentTimeMillis())
                if (r.error == null) { change(r.items); closeAdd() }
                r.error
            },
        )
    } else {
        ListScreen(modifier, items, ::change, onAdd = { adding = true })
    }
}

@Composable
private fun AddScreen(modifier: Modifier, onCancel: () -> Unit, onSave: (String, Boolean, String) -> AddError?) {
    var title by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var isShow by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("New title", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(WatchLogic.MAX_TITLE); error = null },
            label = { Text("Title") },
            isError = error != null,
            supportingText = { Text(error ?: "The film or show you want to watch.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !isShow, onClick = { isShow = false }, label = { Text("Movie") })
            FilterChip(selected = isShow, onClick = { isShow = true }, label = { Text("Show") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                error = when (onSave(title, isShow, note)) {
                    AddError.EmptyTitle -> "Enter a title"
                    AddError.Duplicate -> "Already on your list"
                    null -> null
                }
            }, modifier = Modifier.size(width = 120.dp, height = 48.dp)) { Text("Save") }
            OutlinedButton(onClick = onCancel, modifier = Modifier.size(width = 120.dp, height = 48.dp)) { Text("Cancel") }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(WatchLogic.MAX_NOTE) },
            label = { Text("Note") },
            supportingText = { Text("Optional, for example who recommended it.") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ListScreen(modifier: Modifier, items: List<Item>, change: (List<Item>) -> Unit, onAdd: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedId by rememberSaveable { mutableLongStateOf(-1L) }
    var rateId by rememberSaveable { mutableLongStateOf(-1L) }
    var deleteId by rememberSaveable { mutableLongStateOf(-1L) }
    val watchedTab = tab == 1
    val shown = WatchLogic.visible(items, watchedTab, query)
    val picked = items.firstOrNull { it.id == pickedId && !it.watched }
    val rating = items.firstOrNull { it.id == rateId }
    val doomed = items.firstOrNull { it.id == deleteId }

    Box(modifier.fillMaxSize().imePadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Text("Watch List", style = MaterialTheme.typography.titleLarge)
            TabRow(selectedTabIndex = tab) {
                Tab(selected = !watchedTab, onClick = { tab = 0; message = null }, text = { Text("To watch") },
                    modifier = Modifier.semantics { contentDescription = "To watch tab" })
                Tab(selected = watchedTab, onClick = { tab = 1; message = null }, text = { Text("Watched") },
                    modifier = Modifier.semantics { contentDescription = "Watched tab" })
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(WatchLogic.MAX_TITLE) },
                label = { Text("Search titles") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            if (!watchedTab) {
                OutlinedButton(
                    onClick = {
                        val p = WatchLogic.pick(WatchLogic.visible(items, false, ""), Random.nextInt())
                        if (p == null) message = "Add a title first" else { message = null; pickedId = p.id }
                    },
                    modifier = Modifier.padding(top = 4.dp).size(width = 200.dp, height = 48.dp),
                ) { Text("Pick one for me") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val total = WatchLogic.visible(items, watchedTab, "")
            if (total.isEmpty()) {
                Text(
                    if (watchedTab) "Nothing watched yet" else "Nothing to watch yet. Tap Add Title.",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    if (watchedTab) "Titles you mark as watched show up here with your rating."
                    else "Keep a list of films and shows to watch next, and rate them when you have seen them.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else if (shown.isEmpty()) {
                Text("No matches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("Long press a title to delete it.", style = MaterialTheme.typography.bodySmall) }
                    items(shown, key = { it.id }) { item ->
                        ItemRow(item, onWatched = { rateId = item.id },
                            onBack = { change(WatchLogic.unwatch(items, item.id)) },
                            onLongPress = { deleteId = item.id })
                    }
                    item { Box(Modifier.size(80.dp)) }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) { Text("Add Title") }
    }

    if (picked != null) {
        AlertDialog(
            onDismissRequest = { pickedId = -1L },
            title = { Text("Tonight: ${picked.title}") },
            confirmButton = {
                TextButton(onClick = {
                    pickedId = WatchLogic.pick(WatchLogic.visible(items, false, ""), Random.nextInt(), picked.id)?.id ?: -1L
                }) { Text("Pick again") }
            },
            dismissButton = { TextButton(onClick = { pickedId = -1L }) { Text("OK") } },
        )
    }
    if (rating != null) {
        RateDialog(rating.title,
            onSave = { stars -> change(WatchLogic.markWatched(items, rating.id, stars, System.currentTimeMillis())); rateId = -1L },
            onDismiss = { rateId = -1L })
    }
    if (doomed != null) {
        AlertDialog(
            onDismissRequest = { deleteId = -1L },
            title = { Text("Delete ${doomed.title}?") },
            text = { Text("This removes it from your list.") },
            confirmButton = { TextButton(onClick = { change(WatchLogic.delete(items, doomed.id)); deleteId = -1L }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteId = -1L }) { Text("Cancel") } },
        )
    }
}

private fun stars(n: Int) = "★".repeat(n) + "☆".repeat(5 - n)

@Composable
private fun ItemRow(item: Item, onWatched: () -> Unit, onBack: () -> Unit, onLongPress: () -> Unit) {
    Card(Modifier.fillMaxWidth().pointerInput(item.id) { detectTapGestures(onLongPress = { onLongPress() }) }) {
        Column(Modifier.padding(12.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(if (item.isShow) "Show" else "Movie", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.bodyMedium)
            if (item.watched) {
                val r = item.rating
                Text(
                    if (r > 0) stars(r) else "Not rated",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { contentDescription = if (r > 0) "$r stars" else "Not rated" },
                )
                Text("Watched on " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.watchedAt)),
                    style = MaterialTheme.typography.bodySmall)
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.size(width = 120.dp, height = 48.dp)
                        .semantics { contentDescription = "Move ${item.title} to To watch" },
                ) { Text("To watch") }
            } else {
                TextButton(
                    onClick = onWatched,
                    modifier = Modifier.size(width = 120.dp, height = 48.dp)
                        .semantics { contentDescription = "Mark ${item.title} watched" },
                ) { Text("Watched") }
            }
        }
    }
}

@Composable
private fun RateDialog(title: String, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var stars by rememberSaveable { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate $title") },
        text = {
            Column {
                Text("Tap a star from 1 to 5. Rating is optional.")
                Row(Modifier.padding(top = 8.dp)) {
                    for (n in 1..5) {
                        Box(
                            Modifier.size(48.dp).clickable { stars = n }
                                .semantics { contentDescription = "Star $n" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (n <= stars) "★" else "☆", style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(stars) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { onSave(0) }) { Text("Skip") } },
    )
}
