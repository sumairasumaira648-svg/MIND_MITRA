package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.MoodEntryEntity
import com.example.data.model.MoodType
import com.example.data.repository.MoodInsights
import com.example.ui.components.MoodBadgeChip
import com.example.ui.components.moodIconFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodTrackerScreen(
    moodEntries: List<MoodEntryEntity>,
    insights: MoodInsights,
    onLogMood: (MoodType, String) -> Unit,
    onDeleteMood: (Long) -> Unit,
    onExploreInChat: (String) -> Unit,
    onOpenJournal: () -> Unit
) {
    var selectedMood by remember { mutableStateOf(MoodType.HAPPY) }
    var noteText by remember { mutableStateOf("") }
    var showMonthlyChart by remember { mutableStateOf(false) }
    var selectedCalendarDayKey by remember { mutableStateOf<String?>(null) }

    val entriesByDay = remember(moodEntries) {
        moodEntries.groupBy { it.dayKey }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Mood Tracker",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "Notice how your emotions shift over days and weeks — with curiosity, not judgment.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Log Daily Mood Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "How are you feeling today?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoodType.entries.forEach { mood ->
                            val isSelected = selectedMood == mood
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedMood = mood }
                                    .testTag("mood_option_${mood.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) mood.color.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) mood.color else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = moodIconFor(mood),
                                        contentDescription = null,
                                        tint = mood.color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mood.displayName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Optional personal note or observation") },
                        placeholder = { Text("What feels present in your day?") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mood_note_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onLogMood(selectedMood, noteText)
                            noteText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_mood_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Mood Check-In")
                    }
                }
            }
        }

        // 2. Personal Observations & Gentle Insights
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Personal Observation",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = insights.observationText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (insights.totalCheckInsThisWeek > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onExploreInChat("I've noticed feeling ${insights.dominantMood?.displayName?.lowercase() ?: "mixed"} lately and want to reflect on what might be contributing.")
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Explore in Chat")
                            }
                            OutlinedButton(
                                onClick = onOpenJournal,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Journal About It")
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly vs Monthly Interactive Mood Chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showMonthlyChart) "30-Day Mood Distribution" else "Weekly Mood Analysis",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showMonthlyChart,
                            onClick = { showMonthlyChart = false },
                            label = { Text("Weekly") }
                        )
                        FilterChip(
                            selected = showMonthlyChart,
                            onClick = { showMonthlyChart = true },
                            label = { Text("Monthly") }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    MoodDistributionChart(
                        entries = moodEntries,
                        daysWindow = if (showMonthlyChart) 30 else 7
                    )
                }
            }
        }

        // 4. Mood Calendar
        item {
            MoodCalendarCard(
                entriesByDay = entriesByDay,
                selectedDayKey = selectedCalendarDayKey,
                onSelectDay = { key ->
                    selectedCalendarDayKey = if (selectedCalendarDayKey == key) null else key
                }
            )
        }

        // 5. Mood History
        item {
            val filteredHistory = if (selectedCalendarDayKey != null) {
                moodEntries.filter { it.dayKey == selectedCalendarDayKey }
            } else {
                moodEntries
            }
            Text(
                text = if (selectedCalendarDayKey != null) "Entries on $selectedCalendarDayKey"
                else "Mood History",
                style = MaterialTheme.typography.titleMedium
            )
            if (filteredHistory.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No mood entries recorded for this view yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val visibleHistory = if (selectedCalendarDayKey != null) {
            moodEntries.filter { it.dayKey == selectedCalendarDayKey }
        } else {
            moodEntries
        }

        items(visibleHistory, key = { it.id }) { entry ->
            val mood = MoodType.fromName(entry.mood)
            val dateStr = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
                .format(Date(entry.timestamp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(mood.color.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = moodIconFor(mood),
                            contentDescription = mood.displayName,
                            tint = mood.color
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        MoodBadgeChip(mood = mood)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (entry.note.isNotBlank()) {
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteMood(entry.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete mood entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MoodDistributionChart(
    entries: List<MoodEntryEntity>,
    daysWindow: Int
) {
    val cutoff = remember(daysWindow) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -(daysWindow - 1))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
        }.timeInMillis
    }
    val windowEntries = remember(entries, cutoff) { entries.filter { it.timestamp >= cutoff } }
    val counts = remember(windowEntries) {
        MoodType.entries.map { mood ->
            mood to windowEntries.count { MoodType.fromName(it.mood) == mood }
        }
    }
    val maxCount = (counts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    if (windowEntries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No check-ins in the last $daysWindow days yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val barCount = counts.size
            val slotW = size.width / barCount
            val barW = slotW * 0.56f
            val maxBarH = size.height - 16.dp.toPx()

            counts.forEachIndexed { idx, (mood, count) ->
                val x = idx * slotW + (slotW - barW) / 2f
                val hRatio = count.toFloat() / maxCount.toFloat()
                val barH = (maxBarH * hRatio).coerceAtLeast(if (count > 0) 10.dp.toPx() else 4.dp.toPx())
                val y = size.height - barH

                drawRoundRect(
                    color = if (count > 0) mood.color else mood.color.copy(alpha = 0.18f),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            counts.forEach { (mood, count) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = mood.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodCalendarCard(
    entriesByDay: Map<String, List<MoodEntryEntity>>,
    selectedDayKey: String?,
    onSelectDay: (String) -> Unit
) {
    val cal = remember { Calendar.getInstance() }
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val daysInMonth = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val firstDayOffset = remember {
        val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        c.get(Calendar.DAY_OF_WEEK) - 1
    }

    val cells = remember(daysInMonth, firstDayOffset) {
        val list = mutableListOf<Pair<Int?, String?>>()
        repeat(firstDayOffset) { list.add(null to null) }
        for (day in 1..daysInMonth) {
            val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, day) }
            list.add(day to dayFmt.format(c.time))
        }
        while (list.size % 7 != 0) list.add(null to null)
        list
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mood Calendar • $monthTitle",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(
                        text = d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { (dayNum, key) ->
                        if (dayNum == null || key == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val dayEntries = entriesByDay[key].orEmpty()
                            val mood = dayEntries.firstOrNull()?.let { MoodType.fromName(it.mood) }
                            val isSelected = selectedDayKey == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            mood != null -> mood.color.copy(alpha = 0.16f)
                                            else -> MaterialTheme.colorScheme.background
                                        }
                                    )
                                    .clickable { onSelectDay(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (mood != null) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (mood != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(mood.color, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
