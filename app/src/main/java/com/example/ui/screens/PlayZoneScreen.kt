package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameProgressEntity
import com.example.data.model.EmotionType
import com.example.data.model.MiniGameType
import com.example.data.model.PlayZoneCatalog

@Composable
fun PlayZoneScreen(
    gameStats: List<GameProgressEntity>,
    onRecordWin: (gameId: String, score: Int, achievements: List<String>, challengeId: String?) -> Unit,
    onWaterGarden: () -> Unit,
    onBack: () -> Unit
) {
    var activeGame by remember { mutableStateOf<MiniGameType?>(null) }

    BackHandler {
        if (activeGame != null) activeGame = null else onBack()
    }

    val unlockedAchievements = remember(gameStats) {
        gameStats.flatMap { it.achievementsUnlocked.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }
    val totalPlays = remember(gameStats) { gameStats.sumOf { it.playsCount } }
    val gardenStat = remember(gameStats) { gameStats.firstOrNull { it.gameId == MiniGameType.MOOD_GARDEN.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (activeGame != null) activeGame = null else onBack() },
                    modifier = Modifier.testTag("play_zone_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeGame?.title ?: "MindMitra Play Zone",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = activeGame?.subtitle ?: "Gentle mini-games for focus, reflection & calm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (activeGame == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Progress & Achievements Overview
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Your Sanctuary Progress",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$totalPlays mindful sessions played • ${unlockedAchievements.size}/${PlayZoneCatalog.achievements.size} badges unlocked • Garden Lv.${gardenStat?.gardenLevel ?: 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PlayZoneCatalog.achievements) { ach ->
                                    val unlocked = ach.id in unlockedAchievements
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (unlocked) MaterialTheme.colorScheme.surface
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(ach.iconEmoji, fontSize = 18.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = ach.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal
                                                )
                                                Text(
                                                    text = if (unlocked) "Unlocked" else ach.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Game Cards
                items(MiniGameType.entries) { game ->
                    val stat = gameStats.firstOrNull { it.gameId == game.id }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { activeGame = game }
                            .testTag("game_card_${game.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = gameIcon(game),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(game.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = game.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (stat != null && stat.playsCount > 0) {
                                    Text(
                                        text = "Played ${stat.playsCount}x • Best ${stat.bestScore}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Button(
                                onClick = { activeGame = game },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Play")
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                when (activeGame!!) {
                    MiniGameType.MEMORY_MATCH -> MemoryMatchGame(
                        onWin = { score ->
                            onRecordWin(MiniGameType.MEMORY_MATCH.id, score, listOf("ach_memory_master"), null)
                        }
                    )
                    MiniGameType.EMOTION_DETECTIVE -> EmotionDetectiveGame(
                        onComplete = { score ->
                            val badges = if (score >= 3) listOf("ach_emotion_detective") else emptyList()
                            onRecordWin(MiniGameType.EMOTION_DETECTIVE.id, score, badges, null)
                        }
                    )
                    MiniGameType.GRATITUDE_CHALLENGE -> GratitudeChallengeGame(
                        onComplete = {
                            onRecordWin(MiniGameType.GRATITUDE_CHALLENGE.id, 30, listOf("ach_gratitude_3"), "ch_gratitude_spark")
                        }
                    )
                    MiniGameType.WORD_PUZZLE -> WordPuzzleGame(
                        onSolved = { solvedCount ->
                            val badges = if (solvedCount >= 3) listOf("ach_word_unwind") else emptyList()
                            onRecordWin(MiniGameType.WORD_PUZZLE.id, solvedCount * 15, badges, null)
                        }
                    )
                    MiniGameType.BREATHING_GAME -> BreathBubbleGame(
                        onCycleMilestone = { cycles ->
                            onRecordWin(MiniGameType.BREATHING_GAME.id, cycles * 10, emptyList(), "ch_slow_breath")
                        }
                    )
                    MiniGameType.MOOD_GARDEN -> MoodGardenGame(
                        gardenLevel = gardenStat?.gardenLevel ?: 1,
                        waterCount = gardenStat?.gardenWaterCount ?: 0,
                        onWater = onWaterGarden
                    )
                }
            }
        }
    }
}

private fun gameIcon(game: MiniGameType): ImageVector = when (game) {
    MiniGameType.MEMORY_MATCH -> Icons.Rounded.Extension
    MiniGameType.EMOTION_DETECTIVE -> Icons.Rounded.Psychology
    MiniGameType.GRATITUDE_CHALLENGE -> Icons.Rounded.AutoAwesome
    MiniGameType.WORD_PUZZLE -> Icons.Rounded.Spellcheck
    MiniGameType.BREATHING_GAME -> Icons.Rounded.Air
    MiniGameType.MOOD_GARDEN -> Icons.Rounded.LocalFlorist
}

@Composable
private fun MemoryMatchGame(onWin: (Int) -> Unit) {
    val symbols = remember { listOf("🌿", "🕊️", "🌞", "🌸", "🍵", "🌙") }
    var cards by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var revealedIndices by remember { mutableStateOf(setOf<Int>()) }
    var matchedIndices by remember { mutableStateOf(setOf<Int>()) }
    var moves by remember { mutableIntStateOf(0) }
    var reportedWin by remember { mutableStateOf(false) }

    val resetGame = {
        cards = (symbols + symbols).shuffled()
        revealedIndices = emptySet()
        matchedIndices = emptySet()
        moves = 0
        reportedWin = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Moves: $moves • Matched: ${matchedIndices.size / 2}/6", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = resetGame) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }

        for (row in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (col in 0 until 4) {
                    val idx = row * 4 + col
                    val isMatched = idx in matchedIndices
                    val isShown = isMatched || idx in revealedIndices
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isMatched) {
                                if (revealedIndices.size == 2) {
                                    revealedIndices = setOf(idx)
                                } else if (idx !in revealedIndices) {
                                    val next = revealedIndices + idx
                                    revealedIndices = next
                                    if (next.size == 2) {
                                        moves++
                                        val list = next.toList()
                                        if (cards[list[0]] == cards[list[1]]) {
                                            val updatedMatched = matchedIndices + list[0] + list[1]
                                            matchedIndices = updatedMatched
                                            revealedIndices = emptySet()
                                            if (updatedMatched.size == cards.size && !reportedWin) {
                                                reportedWin = true
                                                onWin((100 - moves * 4).coerceAtLeast(25))
                                            }
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isMatched -> MaterialTheme.colorScheme.primaryContainer
                            isShown -> MaterialTheme.colorScheme.surface
                            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isShown) cards[idx] else "✦",
                                fontSize = if (isShown) 26.sp else 18.sp
                            )
                        }
                    }
                }
            }
        }

        if (matchedIndices.size == cards.size) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Peaceful Focus Complete!", style = MaterialTheme.typography.titleMedium)
                    Text("Finished in $moves moves. Progress & badge saved.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmotionDetectiveGame(onComplete: (Int) -> Unit) {
    val questions = PlayZoneCatalog.emotionDetectiveQuestions
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<EmotionType?>(null) }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Case Closed!", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text("You spotted $score out of ${questions.size} emotions accurately.", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = {
                    index = 0
                    score = 0
                    chosen = null
                    finished = false
                }) {
                    Text("Play Again")
                }
            }
        }
        return
    }

    val current = questions[index]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Clue ${index + 1} of ${questions.size} • Score: $score", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        LinearProgressIndicator(progress = { (index + 1).toFloat() / questions.size }, modifier = Modifier.fillMaxWidth())

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(current.scenario, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    current.options.forEach { opt ->
                        FilterChip(
                            selected = chosen == opt,
                            onClick = {
                                if (chosen == null) {
                                    chosen = opt
                                    if (opt == current.answer) score++
                                }
                            },
                            label = { Text(opt.displayName) }
                        )
                    }
                }
                if (chosen != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val right = chosen == current.answer
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (right) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (right) "Spot on — ${current.answer.displayName}" else "Closest match: ${current.answer.displayName}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(current.gentleInsight, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (index < questions.lastIndex) {
                                index++
                                chosen = null
                            } else {
                                finished = true
                                onComplete(score)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (index < questions.lastIndex) "Next Clue" else "Finish")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GratitudeChallengeGame(onComplete: () -> Unit) {
    val sparks = remember { mutableStateListOf<String>() }
    var customInput by remember { mutableStateOf("") }
    var completed by remember { mutableStateOf(false) }

    val quickIdeas = listOf("Warm tea/coffee", "A kind message", "Sunlight outside", "Taking a breath", "Good music", "Rest time")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Collect 3 tiny moments of gratitude today (${sparks.size}/3)", style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(progress = { sparks.size / 3f }, modifier = Modifier.fillMaxWidth())

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { customInput = it },
                placeholder = { Text("Name something small you appreciate…") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val trimmed = customInput.trim()
                    if (trimmed.isNotEmpty() && sparks.size < 3) {
                        sparks.add(trimmed)
                        customInput = ""
                        if (sparks.size == 3 && !completed) {
                            completed = true
                            onComplete()
                        }
                    }
                },
                enabled = customInput.isNotBlank() && sparks.size < 3
            ) {
                Text("Add")
            }
        }

        Text("Or tap a spark:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickIdeas.forEach { idea ->
                FilterChip(
                    selected = idea in sparks,
                    onClick = {
                        if (idea !in sparks && sparks.size < 3) {
                            sparks.add(idea)
                            if (sparks.size == 3 && !completed) {
                                completed = true
                                onComplete()
                            }
                        }
                    },
                    label = { Text(idea) }
                )
            }
        }

        sparks.forEachIndexed { idx, item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${idx + 1}. $item", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (completed) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = "3 Gratitude Sparks Collected! Daily challenge & Gratitude badge unlocked.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordPuzzleGame(onSolved: (Int) -> Unit) {
    val words = PlayZoneCatalog.mindfulWords
    var wordIdx by remember { mutableIntStateOf(0) }
    var solvedCount by remember { mutableIntStateOf(0) }
    val targetWord = words[wordIdx].first
    val hint = words[wordIdx].second

    var pool by remember(wordIdx) { mutableStateOf(targetWord.toList().shuffled()) }
    var pickedIndices by remember(wordIdx) { mutableStateOf(listOf<Int>()) }
    val guess = pickedIndices.map { pool[it] }.joinToString("")
    val isWordSolved = guess == targetWord

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Solved: $solvedCount • Calm Word ${wordIdx + 1}/${words.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Meaning: $hint", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = guess.padEnd(targetWord.length, '_').toCharArray().joinToString(" "),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pool.forEachIndexed { idx, ch ->
                        val used = idx in pickedIndices
                        FilterChip(
                            selected = used,
                            onClick = {
                                if (!used && !isWordSolved) {
                                    val next = pickedIndices + idx
                                    pickedIndices = next
                                    if (next.map { pool[it] }.joinToString("") == targetWord) {
                                        solvedCount++
                                        onSolved(solvedCount)
                                    }
                                }
                            },
                            label = { Text(ch.toString()) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pickedIndices = emptyList() }) {
                        Text("Clear")
                    }
                    Button(
                        onClick = {
                            wordIdx = (wordIdx + 1) % words.size
                        }
                    ) {
                        Text(if (isWordSolved) "Next Word" else "Skip Word")
                    }
                }
            }
        }
    }
}

@Composable
private fun BreathBubbleGame(onCycleMilestone: (Int) -> Unit) {
    var isHolding by remember { mutableStateOf(false) }
    var cycles by remember { mutableIntStateOf(0) }
    val bubbleScale by animateFloatAsState(
        targetValue = if (isHolding) 1f else 0.45f,
        animationSpec = tween(durationMillis = if (isHolding) 3500 else 4500),
        label = "breath_bubble"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isHolding) "Hold softly & inhale slowly…" else "Press & hold the bubble to inhale, release to exhale",
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .size(230.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            tryAwaitRelease()
                            isHolding = false
                            cycles++
                            onCycleMilestone(cycles)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2.2f
                drawCircle(
                    color = primary.copy(alpha = 0.14f),
                    radius = maxR,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.65f), primary.copy(alpha = 0.85f))),
                    radius = maxR * bubbleScale,
                    center = center
                )
            }
            Text(
                text = if (isHolding) "Inhale" else "Hold",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "Calm Breath Cycles Completed: $cycles",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun MoodGardenGame(
    gardenLevel: Int,
    waterCount: Int,
    onWater: () -> Unit
) {
    val stageName = when {
        gardenLevel >= 4 -> "Radiant Sanctuary Grove"
        gardenLevel == 3 -> "Blooming Sanctuary"
        gardenLevel == 2 -> "Growing Sprout"
        else -> "Peaceful Seedling"
    }
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Garden Level $gardenLevel • $stageName", style = MaterialTheme.typography.titleMedium)
                Text("Watered $waterCount times", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(14.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    // Soil hill
                    drawOval(
                        color = Color(0xFF8C6D5A).copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.15f, h * 0.72f),
                        size = androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.22f)
                    )
                    val plantCount = gardenLevel.coerceIn(1, 5)
                    for (i in 0 until plantCount) {
                        val x = w * (0.28f + i * (0.44f / maxOf(plantCount - 1, 1)))
                        val stemH = h * (0.26f + (i % 2) * 0.08f + minOf(gardenLevel, 4) * 0.05f)
                        drawLine(
                            color = primary,
                            start = Offset(x, h * 0.8f),
                            end = Offset(x, h * 0.8f - stemH),
                            strokeWidth = 6f
                        )
                        drawCircle(
                            color = primary.copy(alpha = 0.8f),
                            radius = 16f,
                            center = Offset(x - 14f, h * 0.8f - stemH * 0.55f)
                        )
                        if (gardenLevel >= 2) {
                            drawCircle(
                                color = accent,
                                radius = if (gardenLevel >= 3) 20f else 13f,
                                center = Offset(x, h * 0.8f - stemH)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onWater,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("water_garden_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Water Mood Garden (+1 Care Drop)")
                }
            }
        }
    }
}
