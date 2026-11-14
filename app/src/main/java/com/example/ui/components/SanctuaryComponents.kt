package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Support
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MoodEntryEntity
import com.example.data.model.EmotionType
import com.example.data.model.MoodType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun moodIconFor(mood: MoodType): ImageVector = when (mood) {
    MoodType.VERY_HAPPY -> Icons.Rounded.WbSunny
    MoodType.HAPPY -> Icons.Rounded.SentimentVerySatisfied
    MoodType.NEUTRAL -> Icons.Rounded.SentimentNeutral
    MoodType.SAD -> Icons.Rounded.WaterDrop
    MoodType.STRESSED -> Icons.Rounded.Bolt
    MoodType.ANXIOUS -> Icons.Rounded.Waves
    MoodType.ANGRY -> Icons.Rounded.LocalFireDepartment
    MoodType.OVERWHELMED -> Icons.Rounded.Cloud
}

fun emotionIconFor(emotion: EmotionType): ImageVector = when (emotion) {
    EmotionType.HAPPINESS -> Icons.Rounded.SentimentVerySatisfied
    EmotionType.SADNESS -> Icons.Rounded.SentimentDissatisfied
    EmotionType.ANGER -> Icons.Rounded.LocalFireDepartment
    EmotionType.ANXIETY -> Icons.Rounded.Waves
    EmotionType.STRESS -> Icons.Rounded.Bolt
    EmotionType.FEAR -> Icons.Rounded.Cloud
    EmotionType.LONELINESS -> Icons.Rounded.Favorite
    EmotionType.EXCITEMENT -> Icons.Rounded.AutoAwesome
    EmotionType.CONFUSION -> Icons.Rounded.Psychology
    EmotionType.NEUTRAL -> Icons.Rounded.Spa
}

@Composable
fun AiPreviewBanner(
    notice: String = stringResource(R.string.ai_preview_notice),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_preview_notice_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "AI mode notice",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
fun CrisisSupportCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crisis_support_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Support,
                    contentDescription = "Immediate support",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.crisis_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.crisis_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun EmotionPill(
    emotion: EmotionType,
    confidence: Float?,
    isCorrectedByUser: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = confidence?.let { (it * 100).toInt() }
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = emotion.color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, emotion.color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = emotionIconFor(emotion),
                contentDescription = emotion.displayName,
                tint = emotion.color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = buildString {
                    append(emotion.displayName)
                    if (!isCorrectedByUser && pct != null) {
                        append(" • $pct%")
                    } else if (isCorrectedByUser) {
                        append(" • Edited")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = emotion.color,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Inspect or adjust emotion",
                tint = emotion.color.copy(alpha = 0.8f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun MoodSparklineCanvas(
    entries: List<MoodEntryEntity>,
    modifier: Modifier = Modifier
) {
    val recent = entries.take(10).reversed()
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.outlineVariant

    if (recent.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Check in daily to see your gentle mood rhythm here",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 16.dp.toPx()
            val padY = 14.dp.toPx()
            val usableW = (w - padX * 2).coerceAtLeast(1f)
            val usableH = (h - padY * 2).coerceAtLeast(1f)

            // Subtle horizontal guide lines
            for (level in 1..5) {
                val y = padY + usableH * (1f - (level - 1) / 4f)
                drawLine(
                    color = surfaceVariant.copy(alpha = 0.6f),
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val points = recent.mapIndexed { idx, entry ->
                val mood = MoodType.fromName(entry.mood)
                val x = if (recent.size == 1) w / 2f else padX + usableW * (idx.toFloat() / (recent.size - 1))
                val y = padY + usableH * (1f - (mood.score - 1) / 4f)
                Triple(Offset(x, y), mood.color, mood)
            }

            if (points.size > 1) {
                val path = Path().apply {
                    moveTo(points.first().first.x, points.first().first.y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1].first
                        val curr = points[i].first
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(points.last().first.x, h - padY)
                    lineTo(points.first().first.x, h - padY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.22f),
                            primaryColor.copy(alpha = 0.0f)
                        )
                    )
                )
                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            points.forEach { (pt, color, _) ->
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = color,
                    radius = 4.2.dp.toPx(),
                    center = pt
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
            Text(
                text = fmt.format(Date(recent.first().timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Latest: ${MoodType.fromName(recent.last().mood).displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun MoodBadgeChip(mood: MoodType, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = mood.color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(mood.color, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = mood.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = mood.color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
