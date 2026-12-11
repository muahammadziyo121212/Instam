package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccentStyle
import com.example.model.PostKind
import com.example.model.SpeechLanguage
import com.example.ui.CreatorStudioUiState
import com.example.ui.components.CreatorMediaBox
import com.example.ui.components.accentGradientBrush
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.InstaMagenta
import com.example.ui.theme.InstaOrange
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg

enum class CreateFormat(val label: String) {
    POST("Post"),
    STORY("Story"),
    REEL("Reels")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateStudioScreen(
    creatorState: CreatorStudioUiState,
    preferredLanguage: SpeechLanguage,
    initialFormat: CreateFormat = CreateFormat.POST,
    onGenerateHooks: (String, SpeechLanguage) -> Unit,
    onPublishStory: (String, String?, AccentStyle) -> Unit,
    onPublishPostOrReel: (PostKind, String, String, String, String?, AccentStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFormat by rememberSaveable { mutableStateOf(initialFormat) }
    var topicInput by rememberSaveable { mutableStateOf("") }
    var hookText by rememberSaveable { mutableStateOf("") }
    var captionText by rememberSaveable { mutableStateOf("") }
    var audioLabel by rememberSaveable { mutableStateOf("Original Audio • Jarvis Studio") }
    var pickedMediaUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStyle by rememberSaveable { mutableStateOf(AccentStyle.SUNSET) }

    // Zero-permission Android Photo Picker (Play Policy compliant & NO CAMERA)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            pickedMediaUri = uri.toString()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "create_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Yaratish Studiyasi",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Story, Reels, Post va AI Viral Hook",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        Icon(
                            imageVector = Icons.Rounded.VideocamOff,
                            contentDescription = null,
                            tint = ShieldEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Kamera yopiq",
                            style = MaterialTheme.typography.labelSmall,
                            color = ShieldEmerald
                        )
                    }
                }
            }
        }

        item(key = "format_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CreateFormat.entries.forEach { format ->
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = { selectedFormat = format },
                        modifier = Modifier.testTag("format_chip_${format.name}"),
                        label = { Text(format.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InstaMagenta.copy(alpha = 0.22f),
                            selectedLabelColor = InstaMagenta
                        )
                    )
                }
            }
        }

        // AI Hook Generator Card
        item(key = "ai_hook_card") {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = InstaOrange
                        )
                        Text(
                            text = "AI Viral Hook Generatori",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Mavzu (masalan: Online biznes, IT o‘rganish)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hook_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = BorderSlate
                        )
                    )

                    Button(
                        onClick = { onGenerateHooks(topicInput, preferredLanguage) },
                        enabled = topicInput.isNotBlank() && !creatorState.isGeneratingAi,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_hooks_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        if (creatorState.isGeneratingAi) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ObsidianBg,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("3 ta Viral Hook va Izoh yaratish")
                        }
                    }

                    creatorState.hookPack?.let { pack ->
                        Text(
                            text = "Tanlash uchun bosing:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan
                        )
                        pack.hooks.forEachIndexed { idx, h ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generated_hook_$idx")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        hookText = h
                                        if (captionText.isBlank()) {
                                            captionText = "${pack.caption}\n\n${pack.hashtags.joinToString(" ")}"
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedSlate,
                                border = BorderStroke(
                                    1.dp,
                                    if (hookText == h) InstaMagenta else BorderSlate
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = h,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hookText == h) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Tanlandi",
                                            tint = InstaMagenta
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Preview + Media Picker
        item(key = "preview_and_media") {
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
                    Text(
                        text = "Ko‘rinishi (Preview)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    CreatorMediaBox(
                        mediaUri = pickedMediaUri,
                        accentStyle = selectedStyle,
                        hookText = hookText.ifBlank { "Sizning Hook matningiz shu yerda ko‘rinadi" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (selectedFormat == CreateFormat.POST) 1.25f else 0.9f)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    if (creatorState.instagramStatus.activeModeLive && selectedFormat != CreateFormat.STORY) {
                        OutlinedTextField(
                            value = pickedMediaUri.orEmpty(),
                            onValueChange = { pickedMediaUri = it.ifBlank { null } },
                            label = { Text("Instagram uchun HTTPS rasm/video havola (https://...)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("public_media_url_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = InstaMagenta,
                                unfocusedBorderColor = BorderSlate
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_media_button"),
                            border = BorderStroke(1.dp, BorderSlate)
                        ) {
                            Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Galereyadan rasm tanlash")
                        }
                        if (pickedMediaUri != null) {
                            OutlinedButton(
                                onClick = { pickedMediaUri = null },
                                border = BorderStroke(1.dp, BorderSlate)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Olib tashlash")
                            }
                        }
                    }

                    // Gradient Style Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentStyle.entries.forEach { style ->
                            val selected = selectedStyle == style
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedStyle = style },
                                shape = RoundedCornerShape(50),
                                color = if (selected) ElevatedSlate else ObsidianBg,
                                border = BorderStroke(1.5.dp, if (selected) InstaOrange else BorderSlate)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(accentGradientBrush(style))
                                    )
                                    Text(style.uzbekName, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = hookText,
                        onValueChange = { hookText = it },
                        label = { Text("Hook (ekran ustidagi sarlavha)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_hook_input"),
                        maxLines = 2
                    )

                    if (selectedFormat != CreateFormat.STORY) {
                        OutlinedTextField(
                            value = captionText,
                            onValueChange = { captionText = it },
                            label = { Text("Izoh va heshteglar") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_caption_input"),
                            minLines = 2,
                            maxLines = 4
                        )
                    }

                    if (selectedFormat == CreateFormat.REEL) {
                        OutlinedTextField(
                            value = audioLabel,
                            onValueChange = { audioLabel = it },
                            label = { Text("Audio nomi") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = {
                            when (selectedFormat) {
                                CreateFormat.STORY -> onPublishStory(
                                    hookText.ifBlank { captionText.ifBlank { "Yangi Story" } },
                                    pickedMediaUri,
                                    selectedStyle
                                )
                                CreateFormat.POST -> onPublishPostOrReel(
                                    PostKind.POST,
                                    captionText,
                                    hookText,
                                    audioLabel,
                                    pickedMediaUri,
                                    selectedStyle
                                )
                                CreateFormat.REEL -> onPublishPostOrReel(
                                    PostKind.REEL,
                                    captionText,
                                    hookText,
                                    audioLabel,
                                    pickedMediaUri,
                                    selectedStyle
                                )
                            }
                            hookText = ""
                            captionText = ""
                            pickedMediaUri = null
                        },
                        enabled = !creatorState.isPublishing && (hookText.isNotBlank() || captionText.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("publish_content_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InstaMagenta,
                            contentColor = Color.White
                        )
                    ) {
                        if (creatorState.isPublishing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "${selectedFormat.label}ni joylash",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
