package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.model.CreatorPost
import com.example.model.SpeechLanguage
import com.example.ui.CreatorStudioUiState
import com.example.ui.JarvisUiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.InstagramRingAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.InstaBlue
import com.example.ui.theme.InstaMagenta
import com.example.ui.theme.InstaOrange
import com.example.ui.theme.InstaPurple
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAnalyticsScreen(
    creatorState: CreatorStudioUiState,
    jarvisState: JarvisUiState,
    onUpdateProfile: (String, String, String) -> Unit,
    onOpenInstagramTokenDialog: () -> Unit,
    onRefreshInstagram: () -> Unit,
    onToggleLiveInstagram: (Boolean) -> Unit,
    onDisconnectInstagram: () -> Unit,
    onToggleBackgroundWake: (Boolean) -> Unit,
    onToggleVoiceReply: (Boolean) -> Unit,
    onSelectLanguage: (SpeechLanguage) -> Unit,
    onOpenJarvisHud: () -> Unit,
    onTestPrivacyGuard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }

    val profile = creatorState.profile
    val analytics = creatorState.analytics

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Instagram-style Creator Profile Header
        item(key = "profile_header") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        InstagramRingAvatar(
                            initials = profile.displayName,
                            size = 74.dp,
                            hasStoryRing = true,
                            avatarUrl = profile.avatarUrl
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatNumber(
                                value = "${analytics.totalPosts + analytics.totalReels}",
                                label = "Kontent"
                            )
                            ProfileStatNumber(
                                value = "${profile.followersCount}",
                                label = "Kuzatuvchi"
                            )
                            ProfileStatNumber(
                                value = "${profile.followingCount}",
                                label = "Obuna"
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan
                        )
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button"),
                            border = BorderStroke(1.dp, BorderSlate)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Profilni tahrirlash")
                        }

                        OutlinedButton(
                            onClick = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            modifier = Modifier.testTag("sign_out_button"),
                            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Chiqish", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Chiqish")
                        }
                    }
                }
            }
        }

        // 1b. Instagram Professional API Token Connection Card
        item(key = "instagram_professional_api") {
            val ig = creatorState.instagramStatus
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(
                    1.dp,
                    if (ig.connected) InstaMagenta.copy(alpha = 0.7f) else BorderSlate
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = InstaOrange)
                            Column {
                                Text(
                                    text = "Instagram Professional Token",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (ig.connected) {
                                        "@${ig.igUsername} • ${ig.accountType}"
                                    } else {
                                        "Creator / Business akkaunt tokenini ulang"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ig.connected) ShieldEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (ig.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = InstaMagenta
                            )
                        }
                    }

                    if (ig.connected) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedSlate
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Token: ${ig.maskedToken} ${ig.lastSyncedLabel?.let { "• $it" }.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcCyan
                                )
                                ig.capabilityNote?.let { note ->
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jonli Instagram maʼlumotlari",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = ig.activeModeLive,
                                onCheckedChange = onToggleLiveInstagram,
                                modifier = Modifier.testTag("live_instagram_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = InstaMagenta
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenInstagramTokenDialog,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_ig_token_dialog_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InstaMagenta,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (ig.connected) "Tokenni yangilash" else "Token ulash")
                        }

                        if (ig.connected) {
                            OutlinedButton(
                                onClick = onRefreshInstagram,
                                enabled = !ig.isSyncing,
                                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Sinxronlash", tint = ArcCyan)
                            }
                            OutlinedButton(
                                onClick = onDisconnectInstagram,
                                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = "Uzish", tint = AlertCrimson)
                            }
                        }
                    }
                }
            }
        }

        // 2. Creator Statistika Dashboard
        item(key = "creator_analytics") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, InstaMagenta.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = InstaMagenta)
                            Text(
                                text = "Statistika (Creator Analytics)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = InstaMagenta.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${analytics.totalStories} Story • ${analytics.totalReels} Reels",
                                style = MaterialTheme.typography.labelSmall,
                                color = InstaMagenta,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiBox(
                            title = "Ko‘rishlar",
                            value = "${analytics.totalViews}",
                            accent = ArcCyan,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiBox(
                            title = "Layklar",
                            value = "${analytics.totalLikes}",
                            accent = InstaMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiBox(
                            title = "Izohlar",
                            value = "${analytics.totalComments}",
                            accent = InstaOrange,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiBox(
                            title = "Engagement",
                            value = "%.1f%%".format(analytics.engagementRatePercent),
                            accent = ShieldEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Reach Bar Chart via Compose Canvas
                    Text(
                        text = "So‘nggi post va Reels qamrovi (Reach)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ReachDistributionChart(
                        posts = creatorState.posts.take(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    )

                    analytics.topHookPost?.let { top ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedSlate,
                            border = BorderStroke(1.dp, InstaOrange.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InstaOrange)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ENG YAXSHI HOOK • ${top.viewsCount} ko‘rish",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InstaOrange
                                    )
                                    Text(
                                        text = top.hookText.ifBlank { top.caption },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Jarvis Fon Boshqaruvi & Ovoz Sozlamalari
        item(key = "jarvis_controls") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ArcCyan)
                            Text(
                                text = "Jarvis Ovozli Boshqaruv",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = onOpenJarvisHud,
                            modifier = Modifier.testTag("profile_open_jarvis_hud")
                        ) {
                            Text("Ovoz HUD ›", color = ArcCyan)
                        }
                    }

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
                            Icon(Icons.Rounded.Hearing, contentDescription = null, tint = ArcCyan)
                            Column {
                                Text("Ilovadan tashqarida «Jarvis» tinglash", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (jarvisState.serviceRunning) "Faol: fon rejimida tinglamoqda" else "O‘chirilgan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = jarvisState.preferences.backgroundWakeEnabled,
                            onCheckedChange = onToggleBackgroundWake,
                            modifier = Modifier.testTag("profile_wake_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ArcCyan)
                        )
                    }

                    HorizontalDivider(color = BorderSlate)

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
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = ArcCyan)
                            Column {
                                Text("Ovozli javob (TTS)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Jarvis javoblarni ovoz chiqarib o‘qiydi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = jarvisState.preferences.voiceReplyEnabled,
                            onCheckedChange = onToggleVoiceReply,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ArcCyan)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpeechLanguage.entries.forEach { lang ->
                            val selected = jarvisState.preferences.speechLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.uzbekTitle) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArcCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ArcCyan
                                )
                            )
                        }
                    }
                }
            }
        }

        // 4. Maxfiylik Qalqoni (Kamera va Shaxsiy ma'lumotlar yopiq)
        item(key = "privacy_audit") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = ShieldEmerald)
                        Text(
                            text = "Maxfiylik Qalqoni",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PrivacyAuditBadgeRow(icon = Icons.Rounded.VideocamOff, text = "Kamera va Fonar: QATʼIY BLOKLANGAN")
                    PrivacyAuditBadgeRow(icon = Icons.Rounded.Block, text = "Kontaktlar, SMS, Qo‘ng‘iroqlar, GPS: RUXSAT YO‘Q")
                    Button(
                        onClick = onTestPrivacyGuard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_privacy_test_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimsonBg, contentColor = AlertCrimson),
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
                    ) {
                        Text("Himoyani sinash (Kamera buyrug‘i)")
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialDisplayName = profile.displayName,
            initialUsername = profile.username,
            initialBio = profile.bio,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, username, bio ->
                onUpdateProfile(name, username, bio)
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileStatNumber(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnalyticsKpiBox(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedSlate,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReachDistributionChart(
    posts: List<CreatorPost>,
    modifier: Modifier = Modifier
) {
    val values = remember(posts) {
        if (posts.isEmpty()) listOf(120f, 340f, 220f, 480f)
        else posts.reversed().map { it.viewsCount.coerceAtLeast(10L).toFloat() }
    }
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(ObsidianBg, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val spacing = size.width * 0.06f
            val totalSpacing = spacing * (count - 1).coerceAtLeast(0)
            val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(8f)

            values.forEachIndexed { idx, value ->
                val ratio = (value / maxVal).coerceIn(0.08f, 1f)
                val barHeight = size.height * ratio
                val x = idx * (barWidth + spacing)
                val y = size.height - barHeight
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(InstaOrange, InstaMagenta, InstaPurple, InstaBlue)),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
    }
}

@Composable
private fun PrivacyAuditBadgeRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ShieldEmeraldBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ShieldEmerald, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = ShieldEmerald
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialDisplayName: String,
    initialUsername: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var username by remember { mutableStateOf(initialUsername) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Profilni tahrirlash") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Ism") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, username, bio) },
                enabled = displayName.isNotBlank() && username.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianBg)
            ) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        }
    )
}
