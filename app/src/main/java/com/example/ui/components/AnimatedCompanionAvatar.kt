package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarAccentTheme
import com.example.data.model.AvatarAccessory
import com.example.data.model.AvatarConfig
import com.example.data.model.AvatarMoodState
import com.example.data.model.AvatarPreset
import com.example.data.model.EmotionType
import com.example.data.model.SupportedLanguage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun avatarStateForEmotion(emotion: EmotionType?): AvatarMoodState = when (emotion) {
    EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> AvatarMoodState.HAPPY
    EmotionType.SADNESS, EmotionType.LONELINESS -> AvatarMoodState.EMPATHETIC
    EmotionType.ANXIETY, EmotionType.STRESS, EmotionType.FEAR -> AvatarMoodState.CALMING
    else -> AvatarMoodState.IDLE
}

@Composable
fun AnimatedCompanionAvatar(
    config: AvatarConfig,
    state: AvatarMoodState = AvatarMoodState.IDLE,
    size: Dp = 56.dp,
    audioLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_motion")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val speakPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speak"
    )
    val blinkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )

    val primary = config.accent.primaryColor
    val secondary = config.accent.secondaryColor
    val faceTint = config.accent.faceTint

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f + (breathPhase - 0.5f) * h * 0.03f)
        val baseRadius = minOf(w, h) * 0.34f

        // Listening / Speaking outer aura rings
        if (state == AvatarMoodState.LISTENING || state == AvatarMoodState.SPEAKING || state == AvatarMoodState.CELEBRATING) {
            val boost = if (state == AvatarMoodState.LISTENING) (0.14f + audioLevel * 0.18f) else (0.12f + speakPhase * 0.12f)
            drawCircle(
                color = primary.copy(alpha = 0.14f),
                radius = baseRadius * (1.28f + boost),
                center = center
            )
            drawCircle(
                color = primary.copy(alpha = 0.24f),
                radius = baseRadius * (1.12f + boost * 0.6f),
                center = center,
                style = Stroke(width = (w * 0.022f).coerceAtLeast(1.5f))
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.7f), Color.Transparent),
                    center = center,
                    radius = baseRadius * 1.35f
                ),
                radius = baseRadius * 1.35f,
                center = center
            )
        }

        // Character silhouette by preset
        when (config.preset) {
            AvatarPreset.LOTUS -> {
                // Soft side petals
                drawCircle(
                    color = primary.copy(alpha = 0.32f),
                    radius = baseRadius * 0.72f,
                    center = Offset(center.x - baseRadius * 0.45f, center.y + baseRadius * 0.2f)
                )
                drawCircle(
                    color = primary.copy(alpha = 0.32f),
                    radius = baseRadius * 0.72f,
                    center = Offset(center.x + baseRadius * 0.45f, center.y + baseRadius * 0.2f)
                )
                drawCircle(
                    brush = Brush.verticalGradient(listOf(secondary, primary.copy(alpha = 0.85f))),
                    radius = baseRadius,
                    center = center
                )
            }
            AvatarPreset.SPROUT -> {
                drawCircle(
                    brush = Brush.verticalGradient(listOf(secondary, primary.copy(alpha = 0.9f))),
                    radius = baseRadius * 0.96f,
                    center = center
                )
                // Top leaf sprout
                val stemTop = Offset(center.x, center.y - baseRadius * 1.18f)
                drawLine(
                    color = primary,
                    start = Offset(center.x, center.y - baseRadius * 0.88f),
                    end = stemTop,
                    strokeWidth = (w * 0.045f).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
                drawOval(
                    color = primary,
                    topLeft = Offset(stemTop.x - baseRadius * 0.34f, stemTop.y - baseRadius * 0.14f),
                    size = Size(baseRadius * 0.36f, baseRadius * 0.22f)
                )
                drawOval(
                    color = primary.copy(alpha = 0.85f),
                    topLeft = Offset(stemTop.x, stemTop.y - baseRadius * 0.16f),
                    size = Size(baseRadius * 0.36f, baseRadius * 0.22f)
                )
            }
            AvatarPreset.CLOUD -> {
                drawCircle(color = secondary, radius = baseRadius * 0.64f, center = Offset(center.x - baseRadius * 0.48f, center.y + baseRadius * 0.15f))
                drawCircle(color = secondary, radius = baseRadius * 0.64f, center = Offset(center.x + baseRadius * 0.48f, center.y + baseRadius * 0.15f))
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), secondary)),
                    radius = baseRadius * 0.95f,
                    center = center
                )
                drawCircle(
                    color = primary.copy(alpha = 0.35f),
                    radius = baseRadius * 0.95f,
                    center = center,
                    style = Stroke(width = (w * 0.025f).coerceAtLeast(1.5f))
                )
            }
            AvatarPreset.STAR -> {
                val starPath = Path()
                val outerR = baseRadius * 1.14f
                val innerR = baseRadius * 0.82f
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * (PI / 5.0)
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = center.x + (cos(angle) * r).toFloat()
                    val y = center.y + (sin(angle) * r).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                drawPath(
                    path = starPath,
                    brush = Brush.verticalGradient(listOf(secondary, primary.copy(alpha = 0.78f)))
                )
            }
        }

        // Accessories
        when (config.accessory) {
            AvatarAccessory.HALO -> {
                drawOval(
                    color = primary.copy(alpha = 0.7f),
                    topLeft = Offset(center.x - baseRadius * 0.56f, center.y - baseRadius * 1.18f),
                    size = Size(baseRadius * 1.12f, baseRadius * 0.24f),
                    style = Stroke(width = (w * 0.03f).coerceAtLeast(1.5f))
                )
            }
            AvatarAccessory.SPARKLE -> {
                val sp = Offset(center.x + baseRadius * 0.85f, center.y - baseRadius * 0.82f)
                val r = baseRadius * 0.16f
                drawLine(primary, Offset(sp.x - r, sp.y), Offset(sp.x + r, sp.y), strokeWidth = 2.5f, cap = StrokeCap.Round)
                drawLine(primary, Offset(sp.x, sp.y - r), Offset(sp.x, sp.y + r), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
            AvatarAccessory.LEAF -> {
                if (config.preset != AvatarPreset.SPROUT) {
                    drawOval(
                        color = primary,
                        topLeft = Offset(center.x + baseRadius * 0.24f, center.y - baseRadius * 1.08f),
                        size = Size(baseRadius * 0.36f, baseRadius * 0.2f)
                    )
                }
            }
            AvatarAccessory.GLASSES, AvatarAccessory.NONE -> Unit
        }

        // Cheeks
        val cheekColor = Color(0xFFE9968A).copy(alpha = if (state == AvatarMoodState.HAPPY || state == AvatarMoodState.CELEBRATING) 0.55f else 0.32f)
        drawCircle(cheekColor, radius = baseRadius * 0.14f, center = Offset(center.x - baseRadius * 0.44f, center.y + baseRadius * 0.16f))
        drawCircle(cheekColor, radius = baseRadius * 0.14f, center = Offset(center.x + baseRadius * 0.44f, center.y + baseRadius * 0.16f))

        // Eyes
        val eyeOffsetX = baseRadius * 0.3f
        val eyeY = center.y - baseRadius * 0.08f
        val isBlinking = blinkPhase > 0.94f && state != AvatarMoodState.SPEAKING
        val eyeStroke = (w * 0.042f).coerceAtLeast(1.8f)

        if (isBlinking || state == AvatarMoodState.CALMING) {
            // Peaceful closed / soft curved eyes
            drawArc(
                color = faceTint,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - eyeOffsetX - baseRadius * 0.11f, eyeY - baseRadius * 0.06f),
                size = Size(baseRadius * 0.22f, baseRadius * 0.14f),
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = faceTint,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x + eyeOffsetX - baseRadius * 0.11f, eyeY - baseRadius * 0.06f),
                size = Size(baseRadius * 0.22f, baseRadius * 0.14f),
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
        } else if (state == AvatarMoodState.HAPPY || state == AvatarMoodState.CELEBRATING) {
            // Joyful upward crescent eyes
            drawArc(
                color = faceTint,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - eyeOffsetX - baseRadius * 0.11f, eyeY - baseRadius * 0.05f),
                size = Size(baseRadius * 0.22f, baseRadius * 0.16f),
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = faceTint,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x + eyeOffsetX - baseRadius * 0.11f, eyeY - baseRadius * 0.05f),
                size = Size(baseRadius * 0.22f, baseRadius * 0.16f),
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
        } else {
            val eyeR = baseRadius * (if (state == AvatarMoodState.LISTENING) 0.105f else 0.09f)
            drawCircle(faceTint, radius = eyeR, center = Offset(center.x - eyeOffsetX, eyeY))
            drawCircle(faceTint, radius = eyeR, center = Offset(center.x + eyeOffsetX, eyeY))
            drawCircle(Color.White.copy(alpha = 0.8f), radius = eyeR * 0.35f, center = Offset(center.x - eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            drawCircle(Color.White.copy(alpha = 0.8f), radius = eyeR * 0.35f, center = Offset(center.x + eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.25f))
        }

        if (config.accessory == AvatarAccessory.GLASSES) {
            val glassR = baseRadius * 0.21f
            drawCircle(faceTint.copy(alpha = 0.75f), radius = glassR, center = Offset(center.x - eyeOffsetX, eyeY), style = Stroke(eyeStroke * 0.75f))
            drawCircle(faceTint.copy(alpha = 0.75f), radius = glassR, center = Offset(center.x + eyeOffsetX, eyeY), style = Stroke(eyeStroke * 0.75f))
            drawLine(faceTint.copy(alpha = 0.75f), Offset(center.x - eyeOffsetX + glassR, eyeY), Offset(center.x + eyeOffsetX - glassR, eyeY), strokeWidth = eyeStroke * 0.75f)
        }

        // Mouth by state
        val mouthY = center.y + baseRadius * 0.24f
        when (state) {
            AvatarMoodState.SPEAKING -> {
                val openH = baseRadius * (0.12f + speakPhase * 0.16f)
                drawRoundRect(
                    color = faceTint,
                    topLeft = Offset(center.x - baseRadius * 0.14f, mouthY - openH / 2f),
                    size = Size(baseRadius * 0.28f, openH),
                    cornerRadius = CornerRadius(openH, openH)
                )
            }
            AvatarMoodState.LISTENING -> {
                drawCircle(
                    color = faceTint,
                    radius = baseRadius * 0.08f,
                    center = Offset(center.x, mouthY + baseRadius * 0.03f),
                    style = Stroke(width = eyeStroke * 0.85f)
                )
            }
            AvatarMoodState.EMPATHETIC -> {
                drawArc(
                    color = faceTint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.16f, mouthY - baseRadius * 0.04f),
                    size = Size(baseRadius * 0.32f, baseRadius * 0.14f),
                    style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
                )
            }
            else -> {
                drawArc(
                    color = faceTint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.2f, mouthY - baseRadius * 0.08f),
                    size = Size(baseRadius * 0.4f, baseRadius * 0.22f),
                    style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AvatarCustomizerSheet(
    currentConfig: AvatarConfig,
    onSave: (AvatarConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var draftConfig by remember(currentConfig) { mutableStateOf(currentConfig) }
    var previewState by remember { mutableStateOf(AvatarMoodState.IDLE) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Customize MindMitra Avatar", style = MaterialTheme.typography.headlineSmall)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedCompanionAvatar(
                        config = draftConfig,
                        state = previewState,
                        size = 112.dp,
                        audioLevel = 0.65f
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = draftConfig.preset.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = draftConfig.preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AvatarMoodState.IDLE to "Calm",
                            AvatarMoodState.LISTENING to "Listening",
                            AvatarMoodState.SPEAKING to "Speaking",
                            AvatarMoodState.HAPPY to "Happy"
                        ).forEach { (st, label) ->
                            FilterChip(
                                selected = previewState == st,
                                onClick = { previewState = st },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            Text("Companion Character", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = draftConfig.preset == preset,
                        onClick = { draftConfig = draftConfig.copy(preset = preset) },
                        label = { Text(preset.displayName) }
                    )
                }
            }

            Text("Sanctuary Color Aura", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarAccentTheme.entries.forEach { accent ->
                    val selected = draftConfig.accent == accent
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { draftConfig = draftConfig.copy(accent = accent) }
                            .testTag("avatar_accent_${accent.id.lowercase()}"),
                        shape = CircleShape,
                        color = accent.primaryColor,
                        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onBackground) else null
                    ) {}
                }
            }

            Text("Detail & Accessory", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarAccessory.entries.forEach { acc ->
                    FilterChip(
                        selected = draftConfig.accessory == acc,
                        onClick = { draftConfig = draftConfig.copy(accessory = acc) },
                        label = { Text(acc.displayName) }
                    )
                }
            }

            Button(
                onClick = {
                    onSave(draftConfig)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_avatar_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Companion Style")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun LanguageSelectorChip(
    selectedLanguage: SupportedLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("language_selector_chip"),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Select language",
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = selectedLanguage.nativeName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LanguagePickerSheet(
    currentLanguage: SupportedLanguage,
    includeAuto: Boolean = true,
    onSelect: (SupportedLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val options = if (includeAuto) SupportedLanguage.selectableLanguages else SupportedLanguage.explicitLanguages
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("Choose Conversation Language", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Auto-detect adapts to English, Hindi, Hinglish, Urdu (RTL), Haryanvi, Punjabi, Bengali, Marathi, Tamil & Telugu — even when mixed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { lang ->
                    FilterChip(
                        selected = lang == currentLanguage,
                        onClick = {
                            onSelect(lang)
                            onDismiss()
                        },
                        label = {
                            Text(
                                if (lang == SupportedLanguage.AUTO || lang.displayName == lang.nativeName) {
                                    lang.displayName
                                } else {
                                    "${lang.displayName} (${lang.nativeName})"
                                }
                            )
                        },
                        modifier = Modifier.testTag("lang_option_${lang.code.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
