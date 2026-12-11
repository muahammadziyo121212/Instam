package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JarvisEngineState
import com.example.model.JarvisLogEntry
import com.example.ui.JarvisUiState
import com.example.ui.components.JarvisVoiceOrb
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HudHomeScreen(
    uiState: JarvisUiState,
    onMicOrbClick: () -> Unit,
    onToggleBackgroundWake: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onInputDraftChange: (String) -> Unit,
    onSubmitCommand: () -> Unit,
    onRunPresetCommand: (String) -> Unit,
    onOpenPrivacyTab: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 720.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HudTopHeader(uiState = uiState, onOpenPrivacyTab = onOpenPrivacyTab)
                    PermissionAlertBanners(
                        uiState = uiState,
                        onRequestMicPermission = onRequestMicPermission,
                        onRequestNotificationPermission = onRequestNotificationPermission
                    )
                    BackgroundWakeSwitchCard(
                        enabled = uiState.preferences.backgroundWakeEnabled,
                        serviceRunning = uiState.serviceRunning,
                        micGranted = uiState.hasMicPermission,
                        onToggle = onToggleBackgroundWake
                    )
                    OrbCenterStage(
                        uiState = uiState,
                        onMicOrbClick = onMicOrbClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
                    ErrorBanner(
                        errorMessage = uiState.errorMessage,
                        onDismiss = onDismissError
                    )
                    CommandStreamList(
                        logs = uiState.commandLogs,
                        onRunPresetCommand = onRunPresetCommand,
                        modifier = Modifier.weight(1f)
                    )
                    CommandInputBar(
                        draft = uiState.inputDraft,
                        isThinking = uiState.engineState == JarvisEngineState.THINKING,
                        onDraftChange = onInputDraftChange,
                        onSend = onSubmitCommand
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudTopHeader(uiState = uiState, onOpenPrivacyTab = onOpenPrivacyTab)

                PermissionAlertBanners(
                    uiState = uiState,
                    onRequestMicPermission = onRequestMicPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )

                ErrorBanner(
                    errorMessage = uiState.errorMessage,
                    onDismiss = onDismissError
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "orb_stage") {
                        OrbCenterStage(
                            uiState = uiState,
                            onMicOrbClick = onMicOrbClick
                        )
                    }

                    item(key = "wake_toggle") {
                        BackgroundWakeSwitchCard(
                            enabled = uiState.preferences.backgroundWakeEnabled,
                            serviceRunning = uiState.serviceRunning,
                            micGranted = uiState.hasMicPermission,
                            onToggle = onToggleBackgroundWake
                        )
                    }

                    if (uiState.commandLogs.isEmpty()) {
                        item(key = "empty_presets") {
                            EmptyCommandPresetsCard(onRunPresetCommand = onRunPresetCommand)
                        }
                    } else {
                        item(key = "logs_header") {
                            Text(
                                text = "SO‘NGGI BUYRUQLAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(
                            items = uiState.commandLogs,
                            key = { it.id }
                        ) { entry ->
                            CommandLogCard(entry = entry)
                        }
                    }
                }

                CommandInputBar(
                    draft = uiState.inputDraft,
                    isThinking = uiState.engineState == JarvisEngineState.THINKING,
                    onDraftChange = onInputDraftChange,
                    onSend = onSubmitCommand
                )
            }
        }
    }
}

@Composable
private fun HudTopHeader(
    uiState: JarvisUiState,
    onOpenPrivacyTab: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            when (uiState.engineState) {
                                JarvisEngineState.WAKE_STANDBY,
                                JarvisEngineState.LISTENING_COMMAND -> ArcCyan
                                JarvisEngineState.THINKING -> AmberPulse
                                JarvisEngineState.SPEAKING -> ShieldEmerald
                                JarvisEngineState.ERROR -> AlertCrimson
                                JarvisEngineState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "JARVIS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = when (uiState.engineState) {
                    JarvisEngineState.IDLE -> "Kutish rejimi o‘chirilgan"
                    JarvisEngineState.WAKE_STANDBY -> "Kutmoqda: \"Jarvis\" deb ayting"
                    JarvisEngineState.LISTENING_COMMAND -> "Buyrug‘ingizni tinglamoqda…"
                    JarvisEngineState.THINKING -> "Tahlil qilmoqda…"
                    JarvisEngineState.SPEAKING -> "Ovozli javob bermoqda…"
                    JarvisEngineState.ERROR -> "Aloqa xatosi"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            modifier = Modifier
                .testTag("privacy_pill_button")
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onOpenPrivacyTab),
            shape = RoundedCornerShape(50),
            color = ShieldEmeraldBg,
            border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = stringResource(R.string.privacy_badge_safe),
                    tint = ShieldEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Kamera yopiq",
                    style = MaterialTheme.typography.labelMedium,
                    color = ShieldEmerald
                )
            }
        }
    }
}

@Composable
private fun OrbCenterStage(
    uiState: JarvisUiState,
    onMicOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        JarvisVoiceOrb(
            engineState = uiState.engineState,
            soundLevelDb = uiState.soundLevelDb,
            hasMicPermission = uiState.hasMicPermission,
            onClick = onMicOrbClick
        )

        Spacer(modifier = Modifier.height(10.dp))

        val transcriptText = when {
            uiState.partialTranscript.isNotBlank() -> "\"${uiState.partialTranscript}\""
            !uiState.hasMicPermission -> "Ovozli boshqaruv uchun mikrofonga ruxsat bering"
            !uiState.speechRecognizerAvailable -> "Qurilmada ovoz tanish xizmati topilmadi — pastdan yozing"
            uiState.serviceRunning -> "Orqa fonda faol • Istalgan ilovadan \"Jarvis\" deng"
            else -> "Buyruq berish uchun markazni bosing yoki pastdan yozing"
        }

        Text(
            text = transcriptText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.partialTranscript.isNotBlank()) {
                ArcCyan
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun BackgroundWakeSwitchCard(
    enabled: Boolean,
    serviceRunning: Boolean,
    micGranted: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (serviceRunning) ArcCyan.copy(alpha = 0.45f) else BorderSlate
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (serviceRunning) ArcCyan.copy(alpha = 0.16f) else ElevatedSlate,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Hearing,
                            contentDescription = null,
                            tint = if (serviceRunning) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.background_wake_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (!micGranted) {
                            "Mikrofon ruxsati kutilmoqda"
                        } else if (serviceRunning) {
                            "Faol: ilovadan chiqqanda ham \"Jarvis\" ishlaydi"
                        } else {
                            stringResource(R.string.background_wake_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("background_wake_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = ArcCyan
                )
            )
        }
    }
}

@Composable
private fun PermissionAlertBanners(
    uiState: JarvisUiState,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    AnimatedVisibility(visible = !uiState.hasMicPermission) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
            border = BorderStroke(1.dp, AmberPulse.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = AmberPulse
                    )
                    Text(
                        text = stringResource(R.string.mic_permission_needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRequestMicPermission,
                    modifier = Modifier.testTag("grant_mic_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianBg)
                ) {
                    Text("Ruxsat")
                }
            }
        }
    }

    AnimatedVisibility(visible = uiState.hasMicPermission && !uiState.hasNotificationPermission) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = ArcCyan
                    )
                    Text(
                        text = stringResource(R.string.notif_permission_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRequestNotificationPermission,
                    modifier = Modifier.testTag("grant_notif_button")
                ) {
                    Text("Yoqish")
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    errorMessage: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AlertCrimsonBg),
            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AlertCrimson
                    )
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Yopish",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandStreamList(
    logs: List<JarvisLogEntry>,
    onRunPresetCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (logs.isEmpty()) {
            item(key = "empty_presets_wide") {
                EmptyCommandPresetsCard(onRunPresetCommand = onRunPresetCommand)
            }
        } else {
            items(items = logs, key = { it.id }) { entry ->
                CommandLogCard(entry = entry)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyCommandPresetsCard(
    onRunPresetCommand: (String) -> Unit
) {
    val presets = listOf(
        "Batareya necha foiz?",
        "Soat necha bo‘ldi?",
        "Ovozni biroz ko‘tar",
        "5 daqiqaga taymer qo‘y",
        "Wi-Fi sozlamalarini och"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = ArcCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Jarvis tayyor — sinab ko‘ring:",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Yoki istalgan ilovada \"Jarvis, ovozni pasaytir\" deb gapiring. Kamera va shaxsiy fayllar doimo yopiq.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEachIndexed { index, prompt ->
                    AssistChip(
                        onClick = { onRunPresetCommand(prompt) },
                        modifier = Modifier.testTag("preset_chip_$index"),
                        label = { Text(prompt) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ElevatedSlate,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, BorderSlate)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandLogCard(entry: JarvisLogEntry) {
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
    val isBlocked = entry.actionOutcome.blockedForPrivacy

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isBlocked) AlertCrimsonBg else MidnightSurface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isBlocked) AlertCrimson.copy(alpha = 0.55f) else BorderSlate
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.source.uzbekLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcCyan
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = entry.userPrompt,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = entry.jarvisReply,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isBlocked) AlertCrimson.copy(alpha = 0.16f) else ShieldEmeraldBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isBlocked) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isBlocked) AlertCrimson else ShieldEmerald,
                        modifier = Modifier.size(15.dp)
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

@Composable
private fun CommandInputBar(
    draft: String,
    isThinking: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier
                .weight(1f)
                .testTag("command_input"),
            placeholder = {
                Text(
                    text = stringResource(R.string.input_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MidnightSurface,
                unfocusedContainerColor = MidnightSurface,
                focusedBorderColor = ArcCyan,
                unfocusedBorderColor = BorderSlate
            )
        )

        FilledIconButton(
            onClick = onSend,
            enabled = draft.isNotBlank() && !isThinking,
            modifier = Modifier
                .size(52.dp)
                .testTag("send_command_button"),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = ArcCyan,
                contentColor = ObsidianBg,
                disabledContainerColor = ElevatedSlate
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.send_command)
            )
        }
    }
}
