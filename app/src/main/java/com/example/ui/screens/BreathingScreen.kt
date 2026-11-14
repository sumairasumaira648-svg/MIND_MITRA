package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private enum class BreathingPattern(
    val title: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val restSec: Int,
    val subtitle: String
) {
    BOX("Box 4-4-4-4", 4, 4, 4, 4, "Steady focus & grounding"),
    CALM_478("Calm 4-7-8", 4, 7, 8, 0, "Ease racing thoughts & tension"),
    GENTLE_SIGH("Gentle 4-6", 4, 0, 6, 0, "Quick soothing exhale")
}

private val groundingSteps = listOf(
    "5 things you can gently see around you",
    "4 things you can physically feel (chair, feet, fabric)",
    "3 soft sounds you can hear right now",
    "2 scents you notice in the air",
    "1 kind thought or slow breath for yourself"
)

@Composable
fun BreathingScreen(
    onBack: () -> Unit
) {
    var selectedPattern by remember { mutableStateOf(BreathingPattern.CALM_478) }
    var isRunning by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(selectedPattern.inhaleSec) }
    var completedCycles by remember { mutableIntStateOf(0) }
    val checkedGrounding = remember { mutableStateListOf(false, false, false, false, false) }

    val phases = remember(selectedPattern) {
        buildList {
            add("Inhale softly" to selectedPattern.inhaleSec)
            if (selectedPattern.holdSec > 0) add("Hold gently" to selectedPattern.holdSec)
            add("Exhale slowly" to selectedPattern.exhaleSec)
            if (selectedPattern.restSec > 0) add("Rest" to selectedPattern.restSec)
        }
    }

    LaunchedEffect(selectedPattern) {
        isRunning = false
        phaseIndex = 0
        secondsLeft = phases.first().second
    }

    LaunchedEffect(isRunning, selectedPattern) {
        while (isRunning) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else {
                val nextIndex = (phaseIndex + 1) % phases.size
                if (nextIndex == 0) completedCycles += 1
                phaseIndex = nextIndex
                secondsLeft = phases[nextIndex].second
            }
        }
    }

    val currentPhaseLabel = phases.getOrNull(phaseIndex)?.first ?: "Inhale softly"
    val targetScale = when {
        !isRunning -> 0.58f
        currentPhaseLabel.startsWith("Inhale") -> 1.0f
        currentPhaseLabel.startsWith("Hold") -> 1.0f
        else -> 0.52f
    }
    val orbScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "breathing_orb_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("breathing_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Breathing Sanctuary",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Give your nervous system a unhurried pause",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathingPattern.entries.forEach { pattern ->
                    FilterChip(
                        selected = selectedPattern == pattern,
                        onClick = { selectedPattern = pattern },
                        label = { Text(pattern.title) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = selectedPattern.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    val primaryColor = MaterialTheme.colorScheme.primary
                    val containerColor = MaterialTheme.colorScheme.primaryContainer

                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxRadius = size.minDimension / 2f
                            drawCircle(
                                color = containerColor.copy(alpha = 0.45f),
                                radius = maxRadius
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.85f),
                                        primaryColor.copy(alpha = 0.35f)
                                    )
                                ),
                                radius = maxRadius * orbScale
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isRunning) secondsLeft.toString() else "Ready",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isRunning) currentPhaseLabel else "Tap Start",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Completed cycles: $completedCycles",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("breathing_toggle_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRunning) "Pause Breathing" else "Begin Breathing")
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "5-4-3-2-1 Sensory Grounding",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tap each step slowly as you notice it around you:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    groundingSteps.forEachIndexed { index, step ->
                        val checked = checkedGrounding[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { checkedGrounding[index] = !checked }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
