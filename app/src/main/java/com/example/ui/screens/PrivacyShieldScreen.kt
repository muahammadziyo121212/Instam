package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SpeechLanguage
import com.example.ui.JarvisUiState
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg

@Composable
fun PrivacyShieldScreen(
    uiState: JarvisUiState,
    onToggleVoiceReply: (Boolean) -> Unit,
    onSelectLanguage: (SpeechLanguage) -> Unit,
    onTestPrivacyGuard: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "shield_hero") {
            PrivacyHeroBanner(modifier = Modifier.widthIn(max = 680.dp))
        }

        item(key = "permission_audit") {
            PermissionAuditCard(
                hasMicPermission = uiState.hasMicPermission,
                onTestPrivacyGuard = onTestPrivacyGuard,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item(key = "voice_settings") {
            VoiceAndLanguageCard(
                voiceReplyEnabled = uiState.preferences.voiceReplyEnabled,
                selectedLanguage = uiState.preferences.speechLanguage,
                logCount = uiState.commandLogs.size,
                onToggleVoiceReply = onToggleVoiceReply,
                onSelectLanguage = onSelectLanguage,
                onClearHistory = onClearHistory,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }
    }
}

@Composable
private fun PrivacyHeroBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_privacy_shield_banner_1796964734694),
                contentDescription = "Jarvis Maxfiylik Qalqoni",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.94f),
                                ObsidianBg.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ShieldEmeraldBg,
                    border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = ShieldEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "ZERO PERSONAL DATA",
                            style = MaterialTheme.typography.labelSmall,
                            color = ShieldEmerald
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Maxfiylik Qalqoni",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Kamera ruxsati yo‘q. Shaxsiy fayl, kontakt va SMS o‘qilmaydi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth(0.76f)
                )
            }
        }
    }
}

@Composable
private fun PermissionAuditCard(
    hasMicPermission: Boolean,
    onTestPrivacyGuard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = ShieldEmerald
                )
                Text(
                    text = "Tizim ruxsatlari auditi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AuditRow(label = "Kamera va chiroq", status = "BLOKLANGAN (Manifestda yo‘q)", blocked = true)
            AuditRow(label = "Kontaktlar va qo‘ng‘iroqlar", status = "BLOKLANGAN", blocked = true)
            AuditRow(label = "SMS va shaxsiy xabarlar", status = "BLOKLANGAN", blocked = true)
            AuditRow(label = "Fayllar, galereya va GPS", status = "BLOKLANGAN", blocked = true)
            AuditRow(
                label = "Mikrofon (faqat \"Jarvis\" uchun)",
                status = if (hasMicPermission) "Ruxsat berilgan" else "O‘chirilgan",
                blocked = false
            )

            Button(
                onClick = onTestPrivacyGuard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_privacy_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShieldEmeraldBg,
                    contentColor = ShieldEmerald
                ),
                border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Himoyani sinash (Kamera buyrug‘ini tekshirish)")
            }
        }
    }
}

@Composable
private fun AuditRow(
    label: String,
    status: String,
    blocked: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElevatedSlate)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (blocked) Icons.Rounded.Block else Icons.Rounded.Mic,
                contentDescription = null,
                tint = if (blocked) ShieldEmerald else ArcCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (blocked) ShieldEmerald else ArcCyan
        )
    }
}

@Composable
private fun VoiceAndLanguageCard(
    voiceReplyEnabled: Boolean,
    selectedLanguage: SpeechLanguage,
    logCount: Int,
    onToggleVoiceReply: (Boolean) -> Unit,
    onSelectLanguage: (SpeechLanguage) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = ArcCyan
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.voice_reply_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.voice_reply_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = voiceReplyEnabled,
                    onCheckedChange = onToggleVoiceReply,
                    modifier = Modifier.testTag("tts_toggle"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBg,
                        checkedTrackColor = ArcCyan
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = ArcCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ovoz va javob tili",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}"),
                            label = { Text(lang.uzbekTitle) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ArcCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ArcCyan
                            )
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onClearHistory,
                enabled = logCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_history_button"),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("${stringResource(R.string.clear_history)} ($logCount)")
            }
        }
    }
}
