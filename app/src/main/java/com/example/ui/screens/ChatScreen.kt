package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.UserEntity
import com.example.data.model.AvatarConfig
import com.example.data.model.AvatarMoodState
import com.example.data.model.EmotionType
import com.example.data.model.ExpressiveCatalog
import com.example.data.model.LanguageDetector
import com.example.data.model.SupportedLanguage
import com.example.ui.components.AiPreviewBanner
import com.example.ui.components.AnimatedCompanionAvatar
import com.example.ui.components.AvatarCustomizerSheet
import com.example.ui.components.CrisisSupportCard
import com.example.ui.components.EmotionPill
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LanguageSelectorChip
import com.example.ui.components.avatarStateForEmotion
import com.example.ui.components.emotionIconFor

private val starterPrompts = listOf(
    "I feel lonely today.",
    "I am stressed about my exams.",
    "Aaj bahut tension ho rahi hai yaar 😔",
    "I had a really good day today!"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    user: UserEntity,
    sessions: List<ChatSessionEntity>,
    activeSessionId: Long?,
    messages: List<ChatMessageEntity>,
    isSending: Boolean,
    isPlaceholderMode: Boolean,
    placeholderNotice: String,
    activeLanguage: SupportedLanguage,
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onUpdateAvatar: (AvatarConfig) -> Unit,
    onOpenVoiceCall: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onNewSession: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onReactToMessage: (Long, String?) -> Unit,
    onCorrectEmotion: (Long, EmotionType) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showSessionsSheet by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAvatarCustomizer by remember { mutableStateOf(false) }
    var showExpressiveTray by remember { mutableStateOf(false) }
    var expressiveTab by remember { mutableStateOf(0) } // 0 = Emojis, 1 = Stickers
    var selectedEmojiCategory by remember { mutableStateOf(ExpressiveCatalog.emojiCategories.first()) }
    var reactingToMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var inspectingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val hasCrisisInConversation = remember(messages) {
        messages.any { it.isCrisisResponse }
    }

    val avatarConfig = remember(user.avatarId, user.avatarAccentHex, user.avatarStyle) {
        AvatarConfig.fromUserFields(user.avatarId, user.avatarAccentHex, user.avatarStyle)
    }

    val latestUserEmotion = remember(messages) {
        val lastUser = messages.lastOrNull { it.isFromUser }
        val name = lastUser?.userCorrectedEmotion ?: lastUser?.detectedEmotion
        EmotionType.entries.firstOrNull { it.name == name }
    }

    val headerAvatarState = when {
        isSending -> AvatarMoodState.SPEAKING
        else -> avatarStateForEmotion(latestUserEmotion)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedCompanionAvatar(
                        config = avatarConfig,
                        state = headerAvatarState,
                        size = 44.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showAvatarCustomizer = true }
                            .testTag("chat_header_avatar")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MindMitra Companion",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (user.memoryConsent) "Memory on • Tap avatar to style"
                            else "Memory paused • Tap avatar to style",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LanguageSelectorChip(
                        selectedLanguage = activeLanguage,
                        onClick = { showLanguagePicker = true }
                    )
                    IconButton(
                        onClick = onOpenVoiceCall,
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = "Start voice call",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showSessionsSheet = true },
                        modifier = Modifier.testTag("chat_history_button")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Conversation history")
                    }
                    IconButton(
                        onClick = onNewSession,
                        modifier = Modifier.testTag("chat_new_session_button")
                    ) {
                        Icon(Icons.Rounded.AddComment, contentDescription = "New conversation")
                    }
                }

                if (isPlaceholderMode) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AiPreviewBanner(notice = placeholderNotice)
                }
            }
        }

        // Messages area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasCrisisInConversation) {
                item {
                    CrisisSupportCard()
                }
            }

            if (messages.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "A quiet, judgment-free space",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Share in English, Hindi, Hinglish, Urdu, Haryanvi, Punjabi, Bengali, Marathi, Tamil, or Telugu. Add emojis or stickers — MindMitra senses the emotion behind them.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Try starting with:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(starterPrompts) { prompt ->
                                    AssistChip(
                                        onClick = { onSendMessage(prompt, null) },
                                        label = { Text(prompt) },
                                        modifier = Modifier.testTag("starter_prompt_chip")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    avatarConfig = avatarConfig,
                    onInspectEmotion = { inspectingMessage = msg },
                    onOpenReactionPicker = { reactingToMessage = msg }
                )
            }

            if (isSending) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedCompanionAvatar(
                            config = avatarConfig,
                            state = AvatarMoodState.SPEAKING,
                            size = 32.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "MindMitra is reflecting with you…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expressive Emoji & Sticker Tray
        AnimatedVisibility(visible = showExpressiveTray) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = expressiveTab == 0,
                            onClick = { expressiveTab = 0 },
                            label = { Text("Emojis") },
                            modifier = Modifier.testTag("expressive_tab_emojis")
                        )
                        FilterChip(
                            selected = expressiveTab == 1,
                            onClick = { expressiveTab = 1 },
                            label = { Text("Stickers") },
                            modifier = Modifier.testTag("expressive_tab_stickers")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    if (expressiveTab == 0) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ExpressiveCatalog.emojiCategories) { cat ->
                                FilterChip(
                                    selected = selectedEmojiCategory == cat,
                                    onClick = { selectedEmojiCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val emojis = ExpressiveCatalog.wellnessEmojis.filter { it.category == selectedEmojiCategory }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(emojis) { item ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { inputText += item.emoji },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(item.emoji, fontSize = 22.sp)
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ExpressiveCatalog.stickers, key = { it.id }) { sticker ->
                                Surface(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !isSending) {
                                            showExpressiveTray = false
                                            onSendMessage("", sticker.id)
                                        }
                                        .testTag("sticker_item_${sticker.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = sticker.accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, sticker.accentColor.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(sticker.emojiBadge, fontSize = 26.sp)
                                        Text(
                                            text = sticker.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sticker.caption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Disclaimer + Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.wellness_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                val inputRtl = activeLanguage.isRtl ||
                    LanguageDetector.detect(inputText).primaryLanguage == SupportedLanguage.URDU

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showExpressiveTray = !showExpressiveTray },
                        modifier = Modifier.testTag("chat_expressive_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEmotions,
                            contentDescription = "Open emojis and stickers",
                            tint = if (showExpressiveTray) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (inputRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Share how you're feeling…") },
                            maxLines = 4,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input"),
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = inputText.isNotBlank() && !isSending) {
                                val text = inputText
                                inputText = ""
                                onSendMessage(text, null)
                            }
                            .testTag("chat_send_button"),
                        shape = CircleShape,
                        color = if (inputText.isNotBlank() && !isSending) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message",
                                tint = if (inputText.isNotBlank() && !isSending) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Quick Reaction Modal Sheet
    reactingToMessage?.let { targetMsg ->
        ModalBottomSheet(onDismissRequest = { reactingToMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("React to Message", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ExpressiveCatalog.quickReactions.forEach { emoji ->
                        val isSelected = targetMsg.reactionEmoji == emoji
                        Surface(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onReactToMessage(targetMsg.id, if (isSelected) null else emoji)
                                    reactingToMessage = null
                                }
                                .testTag("quick_react_$emoji"),
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 24.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }

    // Emotion Inspection & Correction Modal Sheet
    inspectingMessage?.let { msg ->
        val activeEmotionName = msg.userCorrectedEmotion ?: msg.detectedEmotion ?: EmotionType.NEUTRAL.name
        val activeEmotion = EmotionType.entries.firstOrNull { it.name == activeEmotionName } ?: EmotionType.NEUTRAL

        ModalBottomSheet(onDismissRequest = { inspectingMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = activeEmotion.color
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Emotion Reflection Engine",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg.emotionExplanation ?: activeEmotion.gentleNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Does another emotion fit closer to how you meant it? Tap to update:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmotionType.entries.forEach { option ->
                        val selected = option == activeEmotion
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onCorrectEmotion(msg.id, option)
                                inspectingMessage = null
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = emotionIconFor(option),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = option.color
                                )
                            },
                            label = { Text(option.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Chat Sessions Sheet
    if (showSessionsSheet) {
        ModalBottomSheet(onDismissRequest = { showSessionsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Conversations",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = {
                        onNewSession()
                        showSessionsSheet = false
                    }) {
                        Text("+ New Chat")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (sessions.isEmpty()) {
                    Text(
                        text = "No past conversations yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sessions.forEach { session ->
                        val isCurrent = session.id == activeSessionId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectSession(session.id)
                                    showSessionsSheet = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = session.lastMessagePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteSession(session.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete conversation",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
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

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    avatarConfig: AvatarConfig,
    onInspectEmotion: () -> Unit,
    onOpenReactionPicker: () -> Unit
) {
    val isUser = message.isFromUser
    val isUrdu = SupportedLanguage.fromCode(message.detectedLanguage).isRtl ||
        LanguageDetector.detect(message.content).primaryLanguage == SupportedLanguage.URDU
    val sticker = ExpressiveCatalog.stickerById(message.stickerId)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.widthIn(max = 340.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (!isUser) {
                AnimatedCompanionAvatar(
                    config = avatarConfig,
                    state = AvatarMoodState.IDLE,
                    size = 30.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                if (sticker != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = sticker.accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, sticker.accentColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(sticker.emojiBadge, fontSize = 34.sp)
                            Text(sticker.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = sticker.caption,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (message.content != "${sticker.emojiBadge} ${sticker.title}".trim()) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                if (sticker == null || message.content != "${sticker.emojiBadge} ${sticker.title}".trim()) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Surface(
                            modifier = Modifier.clickable(onClick = onOpenReactionPicker),
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (isUser) 20.dp else 6.dp,
                                bottomEnd = if (isUser) 6.dp else 20.dp
                            ),
                            color = if (isUser) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isUser && (message.userCorrectedEmotion != null || message.detectedEmotion != null)) {
                val activeName = message.userCorrectedEmotion ?: message.detectedEmotion
                val emotion = EmotionType.entries.firstOrNull { it.name == activeName } ?: EmotionType.NEUTRAL
                EmotionPill(
                    emotion = emotion,
                    confidence = message.emotionConfidence,
                    isCorrectedByUser = message.userCorrectedEmotion != null,
                    onClick = onInspectEmotion
                )
            }
            if (!message.reactionEmoji.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenReactionPicker),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = message.reactionEmoji,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenReactionPicker,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddReaction,
                        contentDescription = "Add reaction",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
