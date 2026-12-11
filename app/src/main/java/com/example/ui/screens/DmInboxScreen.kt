package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DmMessage
import com.example.model.DmSenderRole
import com.example.model.DmThread
import com.example.model.JarvisEngineState
import com.example.model.JarvisLogEntry
import com.example.model.SpeechLanguage
import com.example.ui.CreatorStudioUiState
import com.example.ui.JarvisUiState
import com.example.ui.components.InstagramRingAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.InstaMagenta
import com.example.ui.theme.InstaOrange
import com.example.ui.theme.InstaPurple
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg

@Composable
fun DmInboxScreen(
    creatorState: CreatorStudioUiState,
    jarvisState: JarvisUiState,
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onCreateThread: (String, String, String) -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onGenerateAiDraft: (String, String, SpeechLanguage) -> Unit,
    onSendJarvisCommand: (String) -> Unit,
    onTriggerJarvisVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var jarvisChatOpen by rememberSaveable { mutableStateOf(false) }
    var showNewDmDialog by rememberSaveable { mutableStateOf(false) }

    val activeThread = creatorState.dmThreads.firstOrNull { it.id == creatorState.activeDmThreadId }

    if (jarvisChatOpen) {
        BackHandler { jarvisChatOpen = false }
        JarvisDirectChatPane(
            jarvisState = jarvisState,
            onBack = { jarvisChatOpen = false },
            onSendCommand = onSendJarvisCommand,
            onTriggerVoice = onTriggerJarvisVoice,
            modifier = modifier
        )
        return
    }

    if (activeThread != null) {
        BackHandler { onCloseThread() }
        DmThreadConversationPane(
            thread = activeThread,
            messages = creatorState.activeDmMessages,
            draft = creatorState.dmDraftText,
            isGeneratingAi = creatorState.isGeneratingAi,
            language = jarvisState.preferences.speechLanguage,
            onBack = onCloseThread,
            onDraftChange = onDraftChange,
            onSendMessage = { onSendMessage(activeThread.id, creatorState.dmDraftText) },
            onGenerateAiDraft = {
                val lastPeerMsg = creatorState.activeDmMessages
                    .lastOrNull { DmSenderRole.fromWire(it.senderRole) == DmSenderRole.PEER }
                    ?.body
                    ?: activeThread.lastMessage
                onGenerateAiDraft(activeThread.peerName, lastPeerMsg, jarvisState.preferences.speechLanguage)
            },
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "dm_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = creatorState.profile.username.ifBlank { "jarvis_creator" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Direct Messages & Jarvis AI Chat",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showNewDmDialog = true },
                        modifier = Modifier.testTag("new_dm_button"),
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Yangi DM")
                    }
                }
            }

            item(key = "pinned_jarvis_chat") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_jarvis_dm_chat")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { jarvisChatOpen = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(ArcCyan, InstaPurple, InstaMagenta))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Jarvis AI",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Jarvis AI Yordamchi",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ArcCyan
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ShieldEmeraldBg
                                ) {
                                    Text(
                                        text = "MAXFIY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShieldEmerald,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = jarvisState.commandLogs.firstOrNull()?.jarvisReply
                                    ?: "Ilovadan turib yozing: ovoz, taymer, sozlamalar yoki savollar…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "threads_label") {
                Text(
                    text = "XABARLAR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (creatorState.dmThreads.isEmpty()) {
                item(key = "dm_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Text(
                            text = "Hali DM suhbatlar yo‘q. «Yangi DM» tugmasini bosing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(items = creatorState.dmThreads, key = { it.id }) { thread ->
                    DmThreadRow(
                        thread = thread,
                        onClick = { onOpenThread(thread.id) }
                    )
                }
            }
        }
    }

    if (showNewDmDialog) {
        NewDmDialog(
            onDismiss = { showNewDmDialog = false },
            onCreate = { name, handle, msg ->
                onCreateThread(name, handle, msg)
                showNewDmDialog = false
            }
        )
    }
}

@Composable
private fun DmThreadRow(
    thread: DmThread,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dm_thread_${thread.id}")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InstagramRingAvatar(
                initials = thread.peerName,
                size = 52.dp,
                hasStoryRing = thread.unreadCount > 0
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = thread.peerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (thread.unreadCount > 0) {
                        Badge(containerColor = InstaMagenta) {
                            Text(thread.unreadCount.toString(), color = Color.White)
                        }
                    }
                }
                Text(
                    text = "@${thread.peerHandle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcCyan
                )
                Text(
                    text = thread.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (thread.unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (thread.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DmThreadConversationPane(
    thread: DmThread,
    messages: List<DmMessage>,
    draft: String,
    isGeneratingAi: Boolean,
    language: SpeechLanguage,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onGenerateAiDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("dm_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga")
                }
                InstagramRingAvatar(initials = thread.peerName, size = 38.dp, hasStoryRing = true)
                Column {
                    Text(
                        text = thread.peerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${thread.peerHandle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AssistChip(
                onClick = onGenerateAiDraft,
                enabled = !isGeneratingAi,
                modifier = Modifier.testTag("ai_dm_reply_chip"),
                label = {
                    if (isGeneratingAi) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ArcCyan)
                    } else {
                        Text("AI javob")
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = InstaOrange,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(containerColor = ElevatedSlate),
                border = BorderStroke(1.dp, InstaOrange.copy(alpha = 0.5f))
            )
        }
        HorizontalDivider(color = BorderSlate)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = messages, key = { it.id }) { msg ->
                val isMe = DmSenderRole.fromWire(msg.senderRole) != DmSenderRole.PEER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 280.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMe) 18.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 18.dp
                        ),
                        color = if (isMe) Color.Transparent else ElevatedSlate,
                        border = if (isMe) null else BorderStroke(1.dp, BorderSlate)
                    ) {
                        Box(
                            modifier = Modifier.then(
                                if (isMe) {
                                    Modifier.background(
                                        Brush.linearGradient(listOf(InstaPurple, InstaMagenta))
                                    )
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = { Text("Xabar yozing…") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dm_message_input"),
                shape = RoundedCornerShape(22.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendMessage() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = InstaMagenta,
                    unfocusedBorderColor = BorderSlate,
                    focusedContainerColor = ObsidianBg,
                    unfocusedContainerColor = ObsidianBg
                )
            )
            FilledIconButton(
                onClick = onSendMessage,
                enabled = draft.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dm_send_button"),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = InstaMagenta,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Yuborish")
            }
        }
    }
}

@Composable
private fun JarvisDirectChatPane(
    jarvisState: JarvisUiState,
    onBack: () -> Unit,
    onSendCommand: (String) -> Unit,
    onTriggerVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val chronologicalLogs = remember(jarvisState.commandLogs) {
        jarvisState.commandLogs.reversed()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("jarvis_chat_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga")
                }
                Column {
                    Text(
                        text = "Jarvis AI Chat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArcCyan
                    )
                    Text(
                        text = if (jarvisState.engineState == JarvisEngineState.THINKING) {
                            "O‘ylamoqda…"
                        } else {
                            "Telefon boshqaruvi va AI suhbat"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ShieldEmeraldBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.VideocamOff, contentDescription = null, tint = ShieldEmerald, modifier = Modifier.size(14.dp))
                    Text("Kamera yopiq", style = MaterialTheme.typography.labelSmall, color = ShieldEmerald)
                }
            }
        }
        HorizontalDivider(color = BorderSlate)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (chronologicalLogs.isEmpty()) {
                item(key = "jarvis_welcome") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedSlate,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Salom! Men Jarvisman.",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ilovadan turib yozishingiz yoki tashqarida «Jarvis» deb aytishingiz mumkin. Masalan: «Ovozni ko‘tar», «Wi-Fi och», «Reels uchun g‘oya ber».",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(items = chronologicalLogs, key = { it.id }) { entry ->
                    JarvisChatTurn(entry = entry)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onTriggerVoice,
                enabled = jarvisState.hasMicPermission,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Ovozli buyruq",
                    tint = if (jarvisState.hasMicPermission) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Jarvisga yozing…") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("jarvis_chat_input"),
                shape = RoundedCornerShape(22.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val cmd = draft.trim()
                    if (cmd.isNotEmpty()) {
                        onSendCommand(cmd)
                        draft = ""
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ArcCyan,
                    unfocusedBorderColor = BorderSlate,
                    focusedContainerColor = ObsidianBg,
                    unfocusedContainerColor = ObsidianBg
                )
            )
            FilledIconButton(
                onClick = {
                    val cmd = draft.trim()
                    if (cmd.isNotEmpty()) {
                        onSendCommand(cmd)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank() && jarvisState.engineState != JarvisEngineState.THINKING,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("jarvis_chat_send"),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ArcCyan,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Yuborish")
            }
        }
    }
}

@Composable
private fun JarvisChatTurn(entry: JarvisLogEntry) {
    val isBlocked = entry.actionOutcome.blockedForPrivacy
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // User prompt bubble
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                modifier = Modifier.widthIn(max = 280.dp),
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                color = ArcCyan.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f))
            ) {
                Text(
                    text = entry.userPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Jarvis reply bubble
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                color = if (isBlocked) AlertCrimsonBg else ElevatedSlate,
                border = BorderStroke(1.dp, if (isBlocked) AlertCrimson.copy(alpha = 0.55f) else BorderSlate)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.jarvisReply,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isBlocked) AlertCrimson else ShieldEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${entry.actionType.uzbekLabel} • ${entry.actionOutcome.detailMessage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBlocked) AlertCrimson else ShieldEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewDmDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit
) {
    var peerName by remember { mutableStateOf("") }
    var peerHandle by remember { mutableStateOf("") }
    var firstMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Yangi DM boshlash") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = peerName,
                    onValueChange = { peerName = it },
                    label = { Text("Ism (masalan: Azizbek)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = peerHandle,
                    onValueChange = { peerHandle = it },
                    label = { Text("Username (masalan: aziz_media)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = firstMsg,
                    onValueChange = { firstMsg = it },
                    label = { Text("Birinchi xabar") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(peerName, peerHandle, firstMsg) },
                enabled = peerName.isNotBlank() && firstMsg.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = InstaMagenta, contentColor = Color.White)
            ) {
                Text("Yuborish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        }
    )
}
