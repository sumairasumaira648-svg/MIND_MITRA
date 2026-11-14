package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.JournalEntryEntity
import com.example.data.model.MindMitraDefaults
import com.example.data.model.MoodType
import com.example.ui.components.AiPreviewBanner
import com.example.ui.components.MoodBadgeChip
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class DateFilter(val label: String) {
    ALL("All Dates"),
    WEEK("This Week"),
    MONTH("This Month")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    isSummarizing: Boolean,
    isPlaceholderMode: Boolean,
    placeholderNotice: String,
    onSaveEntry: (entryId: Long?, title: String, content: String, mood: MoodType, promptUsed: String?, onDone: (Long) -> Unit) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onSummarizeEntry: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMoodFilter by remember { mutableStateOf<MoodType?>(null) }
    var selectedDateFilter by remember { mutableStateOf(DateFilter.ALL) }

    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var editorTitle by remember { mutableStateOf("") }
    var editorContent by remember { mutableStateOf("") }
    var editorMood by remember { mutableStateOf(MoodType.NEUTRAL) }
    var editorPrompt by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(entries, searchQuery, selectedMoodFilter, selectedDateFilter) {
        val cutoff = when (selectedDateFilter) {
            DateFilter.ALL -> 0L
            DateFilter.WEEK -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }.timeInMillis
            DateFilter.MONTH -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }.timeInMillis
        }
        entries.filter { entry ->
            val matchesQuery = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.content.contains(searchQuery, ignoreCase = true)
            val matchesMood = selectedMoodFilter == null || MoodType.fromName(entry.mood) == selectedMoodFilter
            val matchesDate = entry.updatedAt >= cutoff
            matchesQuery && matchesMood && matchesDate
        }
    }

    // Keep live reference to currently edited entry so AI summary updates in real time
    val liveEditingEntry = editingEntry?.let { current ->
        entries.firstOrNull { it.id == current.id } ?: current
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEntry = null
                    editorTitle = ""
                    editorContent = ""
                    editorMood = MoodType.NEUTRAL
                    editorPrompt = null
                    isEditorOpen = true
                },
                modifier = Modifier.testTag("journal_new_entry_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Write journal entry")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Personal Journal",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "A private space to untangle thoughts, notice gratitude, and express freely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Guided Prompts Carousel
            item {
                Text(
                    text = "Guided Journaling Prompts",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MindMitraDefaults.guidedPrompts, key = { it.id }) { prompt ->
                        Surface(
                            modifier = Modifier
                                .width(236.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    editingEntry = null
                                    editorTitle = ""
                                    editorContent = ""
                                    editorMood = MoodType.NEUTRAL
                                    editorPrompt = prompt.question
                                    isEditorOpen = true
                                }
                                .testTag("guided_prompt_${prompt.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = prompt.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = prompt.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            // Search & Filters
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search your private entries…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_search_input"),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateFilter.entries.forEach { df ->
                        FilterChip(
                            selected = selectedDateFilter == df,
                            onClick = { selectedDateFilter = df },
                            label = { Text(df.label) }
                        )
                    }
                    MoodType.entries.forEach { mood ->
                        FilterChip(
                            selected = selectedMoodFilter == mood,
                            onClick = {
                                selectedMoodFilter = if (selectedMoodFilter == mood) null else mood
                            },
                            label = { Text(mood.displayName) }
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (entries.isEmpty()) "Your pages are waiting" else "No entries match those filters",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap a guided prompt above or the + button to write privately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filteredEntries, key = { it.id }) { entry ->
                val mood = MoodType.fromName(entry.mood)
                val formattedDate = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
                    .format(Date(entry.updatedAt))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            editingEntry = entry
                            editorTitle = entry.title
                            editorContent = entry.content
                            editorMood = mood
                            editorPrompt = entry.promptUsed
                            isEditorOpen = true
                        }
                        .testTag("journal_entry_card_${entry.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MoodBadgeChip(mood = mood)
                            Row {
                                IconButton(onClick = {
                                    editingEntry = entry
                                    editorTitle = entry.title
                                    editorContent = entry.content
                                    editorMood = mood
                                    editorPrompt = entry.promptUsed
                                    isEditorOpen = true
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit entry")
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry")
                                }
                            }
                        }
                        if (!entry.promptUsed.isNullOrBlank()) {
                            Text(
                                text = "Prompt: ${entry.promptUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!entry.aiSummary.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = entry.aiSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    // Editor Bottom Sheet
    if (isEditorOpen) {
        ModalBottomSheet(onDismissRequest = { isEditorOpen = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (liveEditingEntry == null) "New Reflection" else "Edit Reflection",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (!editorPrompt.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Guided Prompt: $editorPrompt",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = editorTitle,
                    onValueChange = { editorTitle = it },
                    label = { Text("Entry Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Text(
                    text = "Attach Mood Label",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodType.entries.forEach { mood ->
                        FilterChip(
                            selected = editorMood == mood,
                            onClick = { editorMood = mood },
                            label = { Text(mood.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = editorContent,
                    onValueChange = { editorContent = it },
                    label = { Text("Your Thoughts") },
                    placeholder = { Text("Write openly — only you can see this…") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_content_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Button(
                    onClick = {
                        onSaveEntry(
                            liveEditingEntry?.id,
                            editorTitle,
                            editorContent,
                            editorMood,
                            editorPrompt
                        ) { savedId ->
                            editingEntry = entries.firstOrNull { it.id == savedId }
                                ?: JournalEntryEntity(
                                    id = savedId,
                                    userId = 0,
                                    title = editorTitle.ifBlank { "Untitled Reflection" },
                                    content = editorContent,
                                    mood = editorMood.name,
                                    promptUsed = editorPrompt
                                )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("journal_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Privately")
                }

                // On-demand AI summary ONLY when requested by user
                if (liveEditingEntry != null && liveEditingEntry.id > 0L) {
                    if (isPlaceholderMode) {
                        AiPreviewBanner(notice = placeholderNotice)
                    }
                    OutlinedButton(
                        onClick = { onSummarizeEntry(liveEditingEntry.id) },
                        enabled = !isSummarizing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("journal_summarize_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isSummarizing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Summarize This Entry (On Request)")
                        }
                    }

                    if (!liveEditingEntry.aiSummary.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = liveEditingEntry.aiSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
