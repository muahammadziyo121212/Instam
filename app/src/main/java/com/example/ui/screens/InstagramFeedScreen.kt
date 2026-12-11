package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AccentStyle
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.JarvisEngineState
import com.example.model.PostKind
import com.example.ui.CreatorStudioUiState
import com.example.ui.JarvisUiState
import com.example.ui.components.CreatorMediaBox
import com.example.ui.components.InstagramRingAvatar
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.InstaMagenta
import com.example.ui.theme.InstaOrange
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldBg

@Composable
fun InstagramFeedScreen(
    creatorState: CreatorStudioUiState,
    jarvisState: JarvisUiState,
    onOpenCreateStory: () -> Unit,
    onOpenDmTab: () -> Unit,
    onOpenReelsTab: () -> Unit,
    onOpenJarvisAssistantSheet: () -> Unit,
    onOpenInstagramToken: () -> Unit,
    onStoryViewed: (String) -> Unit,
    onToggleLike: (CreatorPost) -> Unit,
    onToggleSave: (CreatorPost) -> Unit,
    onOpenComments: (String) -> Unit,
    onSendJarvisCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewingStory by remember { mutableStateOf<CreatorStory?>(null) }
    var jarvisQuickInput by remember { mutableStateOf("") }

    val unreadDmCount = creatorState.dmThreads.sumOf { it.unreadCount }.toInt()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "insta_top_bar") {
                InstagramTopHeader(
                    jarvisState = jarvisState,
                    igConnectedLive = creatorState.instagramStatus.activeModeLive,
                    igUsername = creatorState.instagramStatus.igUsername,
                    unreadDmCount = unreadDmCount,
                    onJarvisPillClick = onOpenJarvisAssistantSheet,
                    onInstagramPillClick = onOpenInstagramToken,
                    onDmClick = onOpenDmTab
                )
            }

            item(key = "jarvis_inline_writer") {
                JarvisInlineCommandCard(
                    draft = jarvisQuickInput,
                    jarvisState = jarvisState,
                    onDraftChange = { jarvisQuickInput = it },
                    onSend = {
                        val cmd = jarvisQuickInput.trim()
                        if (cmd.isNotEmpty()) {
                            onSendJarvisCommand(cmd)
                            jarvisQuickInput = ""
                        }
                    },
                    onOpenFullJarvis = onOpenJarvisAssistantSheet
                )
            }

            item(key = "stories_tray") {
                StoriesTrayRow(
                    profileName = creatorState.profile.displayName,
                    profileAvatarUrl = creatorState.profile.avatarUrl,
                    stories = creatorState.stories,
                    onAddStoryClick = onOpenCreateStory,
                    onStoryClick = { story ->
                        viewingStory = story
                        onStoryViewed(story.id)
                    }
                )
                HorizontalDivider(color = BorderSlate.copy(alpha = 0.5f))
            }

            if (creatorState.isLoading && creatorState.posts.isEmpty()) {
                item(key = "feed_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = InstaMagenta)
                    }
                }
            } else if (creatorState.posts.isEmpty()) {
                item(key = "feed_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Lenta hozircha bo‘sh",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pastdagi + tugmasidan birinchi Post, Story yoki Reels joylang.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(items = creatorState.posts, key = { it.id }) { post ->
                    InstagramPostCard(
                        post = post,
                        onToggleLike = { onToggleLike(post) },
                        onToggleSave = { onToggleSave(post) },
                        onCommentClick = { onOpenComments(post.id) },
                        onOpenReels = onOpenReelsTab,
                        onShareToDm = onOpenDmTab
                    )
                }
            }
        }
    }

    viewingStory?.let { story ->
        FullScreenStoryViewer(
            story = story,
            onDismiss = { viewingStory = null },
            onReplyToDm = {
                viewingStory = null
                onOpenDmTab()
            }
        )
    }
}

@Composable
private fun InstagramTopHeader(
    jarvisState: JarvisUiState,
    igConnectedLive: Boolean,
    igUsername: String,
    unreadDmCount: Int,
    onJarvisPillClick: () -> Unit,
    onInstagramPillClick: () -> Unit,
    onDmClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Jarvisgram",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
                modifier = Modifier
                    .testTag("top_ig_token_pill")
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onInstagramPillClick),
                shape = RoundedCornerShape(50),
                color = if (igConnectedLive) InstaMagenta.copy(alpha = 0.16f) else ShieldEmeraldBg,
                border = BorderStroke(
                    1.dp,
                    if (igConnectedLive) InstaMagenta.copy(alpha = 0.6f) else ShieldEmerald.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (igConnectedLive) Icons.Rounded.AutoAwesome else Icons.Rounded.VideocamOff,
                        contentDescription = if (igConnectedLive) "Instagram ulangan" else "Kamera yopiq",
                        tint = if (igConnectedLive) InstaMagenta else ShieldEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (igConnectedLive && igUsername.isNotBlank()) "@$igUsername" else "IG Token",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (igConnectedLive) InstaMagenta else ShieldEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .testTag("hud_jarvis_pill")
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onJarvisPillClick),
                shape = RoundedCornerShape(50),
                color = if (jarvisState.serviceRunning) ArcCyan.copy(alpha = 0.14f) else ElevatedSlate,
                border = BorderStroke(
                    1.dp,
                    if (jarvisState.serviceRunning) ArcCyan else BorderSlate
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Jarvis AI",
                        tint = if (jarvisState.serviceRunning) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (jarvisState.serviceRunning) "Jarvis faol" else "Jarvis",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (jarvisState.serviceRunning) ArcCyan else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onDmClick,
                modifier = Modifier.testTag("top_dm_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadDmCount > 0) {
                            Badge(containerColor = InstaMagenta) {
                                Text(unreadDmCount.toString(), color = Color.White)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = "Direct Messages",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun JarvisInlineCommandCard(
    draft: String,
    jarvisState: JarvisUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenFullJarvis: () -> Unit
) {
    val latestReply = jarvisState.commandLogs.firstOrNull()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ArcCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Jarvisga yozing yoki «Jarvis» deng",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                }
                Text(
                    text = "Ovoz HUD ›",
                    style = MaterialTheme.typography.labelSmall,
                    color = InstaMagenta,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenFullJarvis)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = {
                        Text(
                            "Masalan: Ovozni ko‘tar, Batareya necha foiz?",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("feed_jarvis_input"),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = BorderSlate,
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg
                    )
                )
                FilledIconButton(
                    onClick = onSend,
                    enabled = draft.isNotBlank() && jarvisState.engineState != JarvisEngineState.THINKING,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("feed_jarvis_send"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Yuborish"
                    )
                }
            }

            if (latestReply != null) {
                Text(
                    text = "Jarvis: ${latestReply.jarvisReply}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StoriesTrayRow(
    profileName: String,
    profileAvatarUrl: String?,
    stories: List<CreatorStory>,
    onAddStoryClick: () -> Unit,
    onStoryClick: (CreatorStory) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "add_story_item") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .testTag("add_story_button")
                    .clickable(onClick = onAddStoryClick)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    InstagramRingAvatar(
                        initials = profileName,
                        size = 64.dp,
                        hasStoryRing = false,
                        avatarUrl = profileAvatarUrl
                    )
                    Surface(
                        shape = CircleShape,
                        color = ArcCyan,
                        border = BorderStroke(2.dp, ObsidianBg),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Story joylash",
                                tint = ObsidianBg,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Story joylash",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(items = stories, key = { it.id }) { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .testTag("story_item_${story.id}")
                    .clickable { onStoryClick(story) }
            ) {
                InstagramRingAvatar(
                    initials = story.authorName,
                    size = 64.dp,
                    hasStoryRing = true
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.authorName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InstagramPostCard(
    post: CreatorPost,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onCommentClick: () -> Unit,
    onOpenReels: () -> Unit,
    onShareToDm: () -> Unit
) {
    val isReel = PostKind.fromWire(post.kind) == PostKind.REEL

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        // Post header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InstagramRingAvatar(
                    initials = post.authorName,
                    size = 38.dp,
                    hasStoryRing = true
                )
                Column {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = post.audioLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isReel) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenReels),
                        shape = RoundedCornerShape(50),
                        color = InstaMagenta.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = null,
                                tint = InstaMagenta,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Reels",
                                style = MaterialTheme.typography.labelSmall,
                                color = InstaMagenta
                            )
                        }
                    }
                }
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Ko‘proq",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Media visual
        CreatorMediaBox(
            mediaUri = post.mediaUri,
            accentStyle = AccentStyle.fromWire(post.accentStyle),
            hookText = post.hookText,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isReel) 0.88f else 1.08f)
        )

        // Action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("like_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.likedByOwner) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Layk",
                        tint = if (post.likedByOwner) InstaMagenta else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(
                    onClick = onCommentClick,
                    modifier = Modifier.testTag("comment_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Izoh yozish",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onShareToDm) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "DM ga yuborish",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.testTag("save_btn_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.savedByOwner) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Saqlash",
                    tint = if (post.savedByOwner) ArcCyan else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        // Counts & Caption
        Column(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${post.likesCount} ta layk • ${post.viewsCount} ta ko‘rish",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (post.caption.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(post.authorName)
                            append(" ")
                        }
                        append(post.caption)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = if (post.commentsCount > 0) {
                    "Barcha ${post.commentsCount} ta izohni ko‘rish"
                } else {
                    "Izoh qoldirish…"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable(onClick = onCommentClick)
                    .padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun FullScreenStoryViewer(
    story: CreatorStory,
    onDismiss: () -> Unit,
    onReplyToDm: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            CreatorMediaBox(
                mediaUri = story.mediaUri,
                accentStyle = AccentStyle.fromWire(story.accentStyle),
                hookText = story.hookText,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InstagramRingAvatar(initials = story.authorName, size = 38.dp, hasStoryRing = true)
                        Column {
                            Text(
                                text = story.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${story.viewsCount} ta ko‘rildi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Yopish",
                            tint = Color.White
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(18.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onReplyToDm),
                shape = RoundedCornerShape(50),
                color = ObsidianBg.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Storyga DM orqali javob yozish…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = InstaOrange
                    )
                }
            }
        }
    }
}
