package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserEntity
import com.example.data.model.AvatarConfig
import com.example.data.model.AvatarMoodState
import com.example.data.model.EmotionType
import com.example.data.model.LanguageDetector
import com.example.data.model.SupportedLanguage
import com.example.domain.voice.VoiceCallManager
import com.example.ui.components.AiPreviewBanner
import com.example.ui.components.AnimatedCompanionAvatar
import com.example.ui.components.AvatarCustomizerSheet
import com.example.ui.components.CrisisSupportCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LanguageSelectorChip
import com.example.ui.components.avatarStateForEmotion
import kotlinx.coroutines.delay

@Composable
fun VoiceCallScreen(
    user: UserEntity,
    voiceCallManager: VoiceCallManager,
    activeLanguage: SupportedLanguage,
    transcriptHistory: List<Pair<Boolean, String>>,
    isMicMuted: Boolean,
    isSpeakerMuted: Boolean,
    isProcessing: Boolean,
    lastEmotion: EmotionType,
    crisisTriggered: Boolean,
    isPlaceholderMode: Boolean,
    placeholderNotice: String,
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onUpdateAvatar: (AvatarConfig) -> Unit,
    onToggleMicMute: () -> Unit,
    onToggleSpeakerMute: () -> Unit,
    onStartListening: (SupportedLanguage) -> Unit,
    onSendVoiceTextFallback: (String, SupportedLanguage) -> Unit,
    onEndCall: () -> Unit
) {
    BackHandler {
        onEndCall()
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceCallManager.stopListening()
            voiceCallManager.stopSpeaking()
        }
    }

    val context = LocalContext.current
    val isListening by voiceCallManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceCallManager.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by voiceCallManager.partialTranscript.collectAsStateWithLifecycle()
    val statusMessage by voiceCallManager.statusMessage.collectAsStateWithLifecycle()
    val speechAvailable by voiceCallManager.speechAvailable.collectAsStateWithLifecycle()
    val rmsLevel by voiceCallManager.rmsLevel.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        permissionDeniedNote = !granted
        if (granted) {
            onStartListening(activeLanguage)
        }
    }

    var callSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            callSeconds++
        }
    }
    val formattedTime = remember(callSeconds) {
        val m = callSeconds / 60
        val s = callSeconds % 60
        "%02d:%02d".format(m, s)
    }

    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAvatarCustomizer by remember { mutableStateOf(false) }
    var fallbackText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(transcriptHistory.size) {
        if (transcriptHistory.isNotEmpty()) {
            listState.animateScrollToItem(transcriptHistory.lastIndex)
        }
    }

    val avatarConfig = remember(user.avatarId, user.avatarAccentHex, user.avatarStyle) {
        AvatarConfig.fromUserFields(user.avatarId, user.avatarAccentHex, user.avatarStyle)
    }

    val avatarState = when {
        isListening -> AvatarMoodState.LISTENING
        isSpeaking -> AvatarMoodState.SPEAKING
        else -> avatarStateForEmotion(lastEmotion)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(16.dp)
    ) {
        // Top Call Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onEndCall,
                modifier = Modifier.testTag("voice_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave voice call")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("MindMitra Voice", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Live Sanctuary Call • $formattedTime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LanguageSelectorChip(
                    selectedLanguage = activeLanguage,
                    onClick = { showLanguagePicker = true }
                )
                IconButton(onClick = { showAvatarCustomizer = true }) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Customize avatar")
                }
            }
        }

        if (isPlaceholderMode) {
            Spacer(modifier = Modifier.height(6.dp))
            AiPreviewBanner(notice = placeholderNotice)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Animated Avatar Stage
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedCompanionAvatar(
                config = avatarConfig,
                state = avatarState,
                size = 148.dp,
                audioLevel = rmsLevel,
                modifier = Modifier
                    .clickable { showAvatarCustomizer = true }
                    .testTag("voice_call_avatar")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isListening -> "Listening (${activeLanguage.displayName})…"
                    isProcessing -> "Reflecting gently…"
                    isSpeaking -> "MindMitra is speaking…"
                    else -> statusMessage
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            if (partialTranscript.isNotBlank() && isListening) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\"$partialTranscript\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (permissionDeniedNote) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Microphone permission was denied. Enable it in settings or type a message below to hear spoken replies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            } else if (!speechAvailable) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Device speech recognition is unavailable here. You can still type below and listen via Text-to-Speech.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (crisisTriggered) {
            CrisisSupportCard()
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Live Transcript Panel
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            if (transcriptHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap the microphone below to speak naturally in English, Hindi, Hinglish, Urdu, Haryanvi, Punjabi, Bengali, Marathi, Tamil, or Telugu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transcriptHistory) { (fromUser, text) ->
                        val isUrdu = LanguageDetector.detect(text).primaryLanguage == SupportedLanguage.URDU ||
                            activeLanguage == SupportedLanguage.URDU
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (fromUser) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (fromUser) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick spoken-mode text bridge (always usable if mic isn't available on device/emulator)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = fallbackText,
                onValueChange = { fallbackText = it },
                placeholder = { Text("Or type to speak with MindMitra…") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("voice_text_input"),
                shape = RoundedCornerShape(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val msg = fallbackText.trim()
                    if (msg.isNotEmpty()) {
                        fallbackText = ""
                        onSendVoiceTextFallback(msg, activeLanguage)
                    }
                },
                enabled = fallbackText.isNotBlank() && !isProcessing,
                modifier = Modifier.testTag("voice_send_text_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send voice message")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Phone-call controls bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMicMute)
                    .testTag("voice_mic_mute_button"),
                shape = CircleShape,
                color = if (isMicMuted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isMicMuted) "Unmute microphone" else "Mute microphone",
                        tint = if (isMicMuted) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Primary Talk / Listen action
            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isProcessing) {
                        if (isListening) {
                            voiceCallManager.stopListening()
                        } else if (hasAudioPermission) {
                            onStartListening(activeLanguage)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    .testTag("voice_talk_button"),
                shape = CircleShape,
                color = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Tap to speak",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleSpeakerMute)
                    .testTag("voice_speaker_mute_button"),
                shape = CircleShape,
                color = if (isSpeakerMuted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSpeakerMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isSpeakerMuted) "Unmute speaker" else "Mute speaker",
                        tint = if (isSpeakerMuted) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onEndCall)
                    .testTag("voice_end_call_button"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "End voice call",
                        tint = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            currentLanguage = activeLanguage,
            includeAuto = true,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showAvatarCustomizer) {
        AvatarCustomizerSheet(
            currentConfig = avatarConfig,
            onSave = onUpdateAvatar,
            onDismiss = { showAvatarCustomizer = false }
        )
    }
}
