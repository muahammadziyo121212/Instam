package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostKind(val wireValue: String, val label: String) {
    POST("POST", "Post"),
    REEL("REEL", "Reels");

    companion object {
        fun fromWire(raw: String?): PostKind =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: POST
    }
}

enum class AccentStyle(val wireValue: String, val uzbekName: String) {
    SUNSET("SUNSET", "Instagram Sunset"),
    CYAN("CYAN", "Jarvis Neon"),
    VIOLET("VIOLET", "Royal Violet"),
    EMERALD("EMERALD", "Emerald Shield");

    companion object {
        fun fromWire(raw: String?): AccentStyle =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: SUNSET
    }
}

enum class DmSenderRole(val wireValue: String) {
    ME("ME"),
    PEER("PEER"),
    AI_DRAFT("AI_DRAFT");

    companion object {
        fun fromWire(raw: String?): DmSenderRole =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: ME
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "jarvis_creator",
    val displayName: String = "Creator",
    val bio: String = "AI Hook & Reels Studio • Kamera va shaxsiy fayllar yopiq",
    val avatarUrl: String? = null,
    val followersCount: Long = 1280L,
    val followingCount: Long = 184L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val hookText: String = "",
    val mediaUri: String? = null,
    val accentStyle: String = AccentStyle.SUNSET.wireValue,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = PostKind.POST.wireValue,
    val authorName: String = "",
    val caption: String = "",
    val hookText: String = "",
    val audioLabel: String = "Original Audio • Jarvis Studio",
    val mediaUri: String? = null,
    val permalink: String? = null,
    val accentStyle: String = AccentStyle.SUNSET.wireValue,
    val likesCount: Long = 0L,
    val likedByOwner: Boolean = false,
    val savedByOwner: Boolean = false,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val authorName: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DmThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerExternalId: String? = null,
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DmMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadId: String = "",
    val senderRole: String = DmSenderRole.ME.wireValue,
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GeneratedHookPack(
    val topic: String,
    val hooks: List<String>,
    val caption: String,
    val hashtags: List<String>
)

data class CreatorAnalyticsSummary(
    val totalPosts: Int,
    val totalReels: Int,
    val totalStories: Int,
    val totalViews: Long,
    val totalLikes: Long,
    val totalComments: Long,
    val totalShares: Long,
    val engagementRatePercent: Float,
    val topHookPost: CreatorPost?
)

data class InstagramConnectionStatus(
    val connected: Boolean = false,
    val activeModeLive: Boolean = false,
    val igUserId: String = "",
    val igUsername: String = "",
    val accountType: String = "",
    val maskedToken: String = "",
    val isSyncing: Boolean = false,
    val lastSyncedLabel: String? = null,
    val capabilityNote: String? = null
)
