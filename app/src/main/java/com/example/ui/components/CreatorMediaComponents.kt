package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AccentStyle
import com.example.model.PostComment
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

fun accentGradientBrush(style: AccentStyle): Brush {
    return when (style) {
        AccentStyle.SUNSET -> Brush.linearGradient(listOf(InstaOrange, InstaMagenta, InstaPurple))
        AccentStyle.CYAN -> Brush.linearGradient(listOf(ArcCyan, InstaBlue, Color(0xFF0A2A43)))
        AccentStyle.VIOLET -> Brush.linearGradient(listOf(InstaPurple, InstaBlue, InstaMagenta))
        AccentStyle.EMERALD -> Brush.linearGradient(listOf(ShieldEmerald, ArcCyan, Color(0xFF0B2E26)))
    }
}

@Composable
fun InstagramRingAvatar(
    initials: String,
    size: Dp = 56.dp,
    hasStoryRing: Boolean = true,
    avatarUrl: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ringBrush = Brush.linearGradient(listOf(InstaOrange, InstaMagenta, InstaPurple, ArcCyan))
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (hasStoryRing) {
                    Modifier.border(width = 2.5.dp, brush = ringBrush, shape = CircleShape)
                } else {
                    Modifier.border(width = 1.dp, color = BorderSlate, shape = CircleShape)
                }
            )
            .padding(4.dp)
            .clip(CircleShape)
            .background(ElevatedSlate)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = initials,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials.take(2).uppercase().ifBlank { "JR" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun CreatorMediaBox(
    mediaUri: String?,
    accentStyle: AccentStyle,
    hookText: String,
    modifier: Modifier = Modifier,
    showHookOverlay: Boolean = true
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .background(accentGradientBrush(accentStyle))
    ) {
        when {
            mediaUri == "res://feed_studio" -> Image(
                painter = painterResource(id = R.drawable.img_feed_creator_studio_1796965573508),
                contentDescription = hookText.ifBlank { "Creator Studio" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            mediaUri == "res://reel_city" -> Image(
                painter = painterResource(id = R.drawable.img_reel_city_night_1796965574700),
                contentDescription = hookText.ifBlank { "City Reel" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            mediaUri == "res://story_sunset" -> Image(
                painter = painterResource(id = R.drawable.img_story_sunset_gradient_1796965573657),
                contentDescription = hookText.ifBlank { "Creator Story" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            !mediaUri.isNullOrBlank() -> AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(mediaUri)
                    .crossfade(true)
                    .build(),
                contentDescription = hookText.ifBlank { "Creator Media" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom contrast scrim + Viral Hook Overlay
        if (showHookOverlay && hookText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.12f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianBg.copy(alpha = 0.76f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = InstaOrange,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "HOOK",
                        style = MaterialTheme.typography.labelSmall,
                        color = InstaOrange
                    )
                }
            }
            Text(
                text = hookText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    comments: List<PostComment>,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Izohlar (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BorderSlate)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 340.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text(
                            text = "Hali izoh yo‘q. Birinchi bo‘lib fikringizni yozing!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(items = comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            InstagramRingAvatar(
                                initials = comment.authorName,
                                size = 36.dp,
                                hasStoryRing = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = comment.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Izoh yozing…") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input"),
                    shape = RoundedCornerShape(22.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft)
                            draft = ""
                        }
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = InstaMagenta,
                        unfocusedBorderColor = BorderSlate
                    )
                )
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_comment_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = InstaMagenta,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Izoh yuborish"
                    )
                }
            }
        }
    }
}

@Composable
fun InstagramTokenConnectDialog(
    isSyncing: Boolean,
    hasExistingToken: Boolean,
    maskedToken: String,
    onDismiss: () -> Unit,
    onConnect: (String) -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    var revealToken by remember { mutableStateOf(false) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!isSyncing) onDismiss() },
        containerColor = MidnightSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = InstaMagenta
                )
                Text("Instagram Professional Token")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Meta Developers (Instagram Login yoki Facebook Graph API) dan olingan Professional Access Tokeningizni kiriting. Token faqat qurilmangizda mahalliy saqlanadi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasExistingToken && maskedToken.isNotBlank()) {
                    Text(
                        text = "Joriy token: $maskedToken",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan
                    )
                }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Access Token (IGAA... yoki EAA...)") },
                    singleLine = true,
                    visualTransformation = if (revealToken) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        androidx.compose.material3.TextButton(onClick = { revealToken = !revealToken }) {
                            Text(if (revealToken) "Yashirish" else "Ko‘rish")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("instagram_token_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = InstaMagenta,
                        unfocusedBorderColor = BorderSlate
                    )
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = { onConnect(tokenInput) },
                enabled = tokenInput.trim().length >= 16 && !isSyncing,
                modifier = Modifier.testTag("confirm_connect_token_button"),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = InstaMagenta,
                    contentColor = Color.White
                )
            ) {
                if (isSyncing) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Faollashtirish")
                }
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = onDismiss,
                enabled = !isSyncing
            ) {
                Text("Bekor qilish")
            }
        }
    )
}
