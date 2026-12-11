package com.example.data

import android.util.Log
import com.example.model.AccentStyle
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DmMessage
import com.example.model.DmSenderRole
import com.example.model.DmThread
import com.example.model.PostComment
import com.example.model.PostKind
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "InstagramGraphClient"

enum class InstagramApiHost(val baseUrl: String) {
    INSTAGRAM_LOGIN("https://graph.instagram.com/v21.0"),
    FACEBOOK_GRAPH("https://graph.facebook.com/v21.0")
}

data class InstagramAccountSnapshot(
    val host: InstagramApiHost,
    val igUserId: String,
    val accountType: String,
    val profile: UserProfile,
    val stories: List<CreatorStory>,
    val posts: List<CreatorPost>,
    val dmThreads: List<DmThread>,
    val dmMessagesByThreadId: Map<String, List<DmMessage>>,
    val capabilityNote: String
)

class InstagramGraphClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    fun maskToken(token: String): String {
        val clean = token.trim()
        return when {
            clean.isEmpty() -> ""
            clean.length <= 10 -> "••••${clean.takeLast(2)}"
            else -> "${clean.take(5)}••••${clean.takeLast(4)}"
        }
    }

    suspend fun fetchAccountSnapshot(rawToken: String): Result<InstagramAccountSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val token = rawToken.trim()
                require(token.length >= 16) {
                    "Token juda qisqa. Meta Professional Instagram Access Token kiriting."
                }

                val isFacebookToken = token.startsWith("EAA", ignoreCase = true)
                val (host, igNodeId, profile) = if (isFacebookToken) {
                    resolveViaFacebookGraph(token)
                } else {
                    resolveViaInstagramLogin(token)
                }

                val accountType = if (isFacebookToken) "PROFESSIONAL (FB Graph)" else {
                    profile.bio.substringBefore("•").trim().ifBlank { "PROFESSIONAL" }
                }

                val posts = fetchMediaList(host, igNodeId, profile.displayName, token)
                val stories = fetchStoriesSafe(host, igNodeId, profile.displayName, token)
                val (dmThreads, dmMessages) = fetchConversationsSafe(host, igNodeId, profile.username, token)

                val notes = buildList {
                    add("${posts.size} ta post/Reels")
                    if (stories.isNotEmpty()) add("${stories.size} ta Story")
                    if (dmThreads.isNotEmpty()) add("${dmThreads.size} ta DM")
                }

                Result.success(
                    InstagramAccountSnapshot(
                        host = host,
                        igUserId = igNodeId,
                        accountType = accountType,
                        profile = profile,
                        stories = stories,
                        posts = posts,
                        dmThreads = dmThreads,
                        dmMessagesByThreadId = dmMessages,
                        capabilityNote = "Ulangan: ${notes.joinToString(" • ")}"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Instagram Graph sync failed: ${e.message}")
                Result.failure(e)
            }
        }

    suspend fun fetchMediaComments(
        rawToken: String,
        mediaId: String
    ): Result<List<PostComment>> = withContext(Dispatchers.IO) {
        try {
            val token = rawToken.trim()
            val host = if (token.startsWith("EAA", ignoreCase = true)) {
                InstagramApiHost.FACEBOOK_GRAPH
            } else {
                InstagramApiHost.INSTAGRAM_LOGIN
            }
            val json = executeGet(
                url = "${host.baseUrl}/$mediaId/comments",
                token = token,
                query = mapOf("fields" to "id,text,username,timestamp", "limit" to "40")
            )
            val data = json.optJSONArray("data") ?: JSONArray()
            val comments = buildList {
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    add(
                        PostComment(
                            id = item.optString("id"),
                            postId = mediaId,
                            authorName = item.optString("username").ifBlank { "instagram_user" },
                            body = item.optString("text")
                        )
                    )
                }
            }
            Result.success(comments)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postMediaComment(
        rawToken: String,
        mediaId: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = rawToken.trim()
            val cleanMsg = message.trim()
            require(cleanMsg.isNotEmpty()) { "Izoh bo‘sh bo‘lmasligi kerak." }
            val host = if (token.startsWith("EAA", ignoreCase = true)) {
                InstagramApiHost.FACEBOOK_GRAPH
            } else {
                InstagramApiHost.INSTAGRAM_LOGIN
            }
            executePostForm(
                url = "${host.baseUrl}/$mediaId/comments",
                token = token,
                params = mapOf("message" to cleanMsg)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendInstagramDm(
        rawToken: String,
        igUserId: String,
        recipientId: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = rawToken.trim()
            val cleanMsg = message.trim()
            require(cleanMsg.isNotEmpty() && recipientId.isNotBlank()) {
                "Qabul qiluvchi va xabar matni kerak."
            }
            val host = if (token.startsWith("EAA", ignoreCase = true)) {
                InstagramApiHost.FACEBOOK_GRAPH
            } else {
                InstagramApiHost.INSTAGRAM_LOGIN
            }
            val recipientJson = JSONObject().put("id", recipientId).toString()
            val msgJson = JSONObject().put("text", cleanMsg).toString()
            executePostForm(
                url = "${host.baseUrl}/$igUserId/messages",
                token = token,
                params = mapOf(
                    "recipient" to recipientJson,
                    "message" to msgJson
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishPublicUrlMedia(
        rawToken: String,
        igUserId: String,
        isReel: Boolean,
        publicMediaUrl: String,
        caption: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val token = rawToken.trim()
            val cleanUrl = publicMediaUrl.trim()
            require(cleanUrl.startsWith("https://", ignoreCase = true)) {
                "Meta Instagram API orqali joylash uchun ochiq HTTPS havola (https://...) kiriting."
            }
            val host = if (token.startsWith("EAA", ignoreCase = true)) {
                InstagramApiHost.FACEBOOK_GRAPH
            } else {
                InstagramApiHost.INSTAGRAM_LOGIN
            }

            // Step 1: Create media container
            val containerParams = buildMap {
                put("caption", caption.trim())
                if (isReel) {
                    put("media_type", "REELS")
                    put("video_url", cleanUrl)
                } else {
                    put("image_url", cleanUrl)
                }
            }
            val containerRes = executePostForm(
                url = "${host.baseUrl}/$igUserId/media",
                token = token,
                params = containerParams
            )
            val creationId = containerRes.optString("id")
            require(creationId.isNotBlank()) { "Media konteyner ID olinmadi." }

            // Step 2: Publish container
            val publishRes = executePostForm(
                url = "${host.baseUrl}/$igUserId/media_publish",
                token = token,
                params = mapOf("creation_id" to creationId)
            )
            Result.success(publishRes.optString("id").ifBlank { creationId })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveViaInstagramLogin(token: String): Triple<InstagramApiHost, String, UserProfile> {
        val host = InstagramApiHost.INSTAGRAM_LOGIN
        val json = try {
            executeGet(
                url = "${host.baseUrl}/me",
                token = token,
                query = mapOf(
                    "fields" to "id,user_id,username,name,account_type,profile_picture_url,followers_count,follows_count,media_count,biography"
                )
            )
        } catch (_: Exception) {
            // Minimal fallback if token only grants basic profile fields
            executeGet(
                url = "${host.baseUrl}/me",
                token = token,
                query = mapOf("fields" to "id,user_id,username,account_type,media_count")
            )
        }

        val igId = json.optString("user_id").ifBlank { json.optString("id") }
        require(igId.isNotBlank()) { "Instagram profil ID topilmadi." }

        val username = json.optString("username").ifBlank { "instagram_pro" }
        val accountType = json.optString("account_type").ifBlank { "PROFESSIONAL" }
        val displayName = json.optString("name").ifBlank { username }
        val bio = json.optString("biography").ifBlank { "$accountType • Real Instagram Professional" }

        val profile = UserProfile(
            id = igId,
            userId = igId,
            username = username,
            displayName = displayName,
            bio = bio,
            avatarUrl = json.optString("profile_picture_url").takeIf { it.isNotBlank() },
            followersCount = json.optLong("followers_count", 0L),
            followingCount = json.optLong("follows_count", 0L)
        )
        return Triple(host, igId, profile)
    }

    private fun resolveViaFacebookGraph(token: String): Triple<InstagramApiHost, String, UserProfile> {
        val host = InstagramApiHost.FACEBOOK_GRAPH
        val accounts = executeGet(
            url = "${host.baseUrl}/me/accounts",
            token = token,
            query = mapOf(
                "fields" to "name,instagram_business_account{id,username,name,biography,profile_picture_url,followers_count,follows_count,media_count}"
            )
        )
        val data = accounts.optJSONArray("data") ?: JSONArray()
        var igObj: JSONObject? = null
        for (i in 0 until data.length()) {
            val page = data.optJSONObject(i) ?: continue
            val candidate = page.optJSONObject("instagram_business_account")
            if (candidate != null && candidate.optString("id").isNotBlank()) {
                igObj = candidate
                break
            }
        }
        val resolved = igObj
            ?: throw IllegalStateException(
                "Facebook sahifangizga ulangan Instagram Professional akkaunt topilmadi."
            )

        val igId = resolved.optString("id")
        val username = resolved.optString("username").ifBlank { "instagram_pro" }
        val profile = UserProfile(
            id = igId,
            userId = igId,
            username = username,
            displayName = resolved.optString("name").ifBlank { username },
            bio = resolved.optString("biography").ifBlank { "Professional Instagram • Graph API" },
            avatarUrl = resolved.optString("profile_picture_url").takeIf { it.isNotBlank() },
            followersCount = resolved.optLong("followers_count", 0L),
            followingCount = resolved.optLong("follows_count", 0L)
        )
        return Triple(host, igId, profile)
    }

    private fun fetchMediaList(
        host: InstagramApiHost,
        igId: String,
        authorName: String,
        token: String
    ): List<CreatorPost> {
        val json = try {
            executeGet(
                url = "${host.baseUrl}/$igId/media",
                token = token,
                query = mapOf(
                    "fields" to "id,caption,media_type,media_product_type,media_url,thumbnail_url,permalink,timestamp,like_count,comments_count",
                    "limit" to "25"
                )
            )
        } catch (_: Exception) {
            executeGet(
                url = "${host.baseUrl}/$igId/media",
                token = token,
                query = mapOf(
                    "fields" to "id,caption,media_type,media_url,thumbnail_url,permalink,timestamp",
                    "limit" to "25"
                )
            )
        }

        val data = json.optJSONArray("data") ?: JSONArray()
        val styles = AccentStyle.entries
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val productType = item.optString("media_product_type")
                val mediaType = item.optString("media_type")
                val isReel = productType.equals("REELS", ignoreCase = true) ||
                    mediaType.equals("VIDEO", ignoreCase = true)
                val kind = if (isReel) PostKind.REEL else PostKind.POST
                val caption = item.optString("caption")
                val hook = caption.lineSequence().firstOrNull()?.take(90).orEmpty()
                val visualUrl = item.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    ?: item.optString("media_url").takeIf { it.isNotBlank() }

                val likes = item.optLong("like_count", 0L)
                val comments = item.optLong("comments_count", 0L)
                val views = fetchMediaViewsSafe(host, id, token) ?: (likes * 8L + comments * 15L)

                add(
                    CreatorPost(
                        id = id,
                        userId = igId,
                        kind = kind.wireValue,
                        authorName = authorName,
                        caption = caption,
                        hookText = hook,
                        audioLabel = if (isReel) "Instagram Reels Audio" else "Instagram Feed",
                        mediaUri = visualUrl,
                        permalink = item.optString("permalink").takeIf { it.isNotBlank() },
                        accentStyle = styles[i % styles.size].wireValue,
                        likesCount = likes,
                        commentsCount = comments,
                        viewsCount = views,
                        sharesCount = 0L
                    )
                )
            }
        }
    }

    private fun fetchMediaViewsSafe(
        host: InstagramApiHost,
        mediaId: String,
        token: String
    ): Long? {
        return try {
            val json = executeGet(
                url = "${host.baseUrl}/$mediaId/insights",
                token = token,
                query = mapOf("metric" to "views,reach")
            )
            val data = json.optJSONArray("data") ?: return null
            for (i in 0 until data.length()) {
                val metric = data.optJSONObject(i) ?: continue
                val values = metric.optJSONArray("values")
                val valNum = values?.optJSONObject(0)?.optLong("value", -1L) ?: -1L
                if (valNum >= 0L) return valNum
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchStoriesSafe(
        host: InstagramApiHost,
        igId: String,
        authorName: String,
        token: String
    ): List<CreatorStory> {
        return try {
            val json = executeGet(
                url = "${host.baseUrl}/$igId/stories",
                token = token,
                query = mapOf("fields" to "id,media_type,media_url,thumbnail_url,timestamp")
            )
            val data = json.optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    val img = item.optString("thumbnail_url").takeIf { it.isNotBlank() }
                        ?: item.optString("media_url").takeIf { it.isNotBlank() }
                    add(
                        CreatorStory(
                            id = item.optString("id"),
                            userId = igId,
                            authorName = authorName,
                            hookText = "Instagram Story",
                            mediaUri = img,
                            accentStyle = AccentStyle.SUNSET.wireValue,
                            viewsCount = 0L
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchConversationsSafe(
        host: InstagramApiHost,
        igId: String,
        myUsername: String,
        token: String
    ): Pair<List<DmThread>, Map<String, List<DmMessage>>> {
        return try {
            val json = executeGet(
                url = "${host.baseUrl}/$igId/conversations",
                token = token,
                query = mapOf(
                    "platform" to "instagram",
                    "fields" to "id,participants,updated_time,messages.limit(15){id,message,from,created_time}",
                    "limit" to "15"
                )
            )
            val data = json.optJSONArray("data") ?: JSONArray()
            val threads = mutableListOf<DmThread>()
            val messagesMap = mutableMapOf<String, List<DmMessage>>()

            for (i in 0 until data.length()) {
                val conv = data.optJSONObject(i) ?: continue
                val convId = conv.optString("id")
                val participants = conv.optJSONObject("participants")?.optJSONArray("data") ?: JSONArray()
                var peerName = "Instagram User"
                var peerHandle = "instagram"
                var peerId: String? = null
                for (p in 0 until participants.length()) {
                    val part = participants.optJSONObject(p) ?: continue
                    val pUser = part.optString("username")
                    val pId = part.optString("id")
                    if (!pUser.equals(myUsername, ignoreCase = true) && pId != igId) {
                        peerName = part.optString("name").ifBlank { pUser.ifBlank { "Instagram User" } }
                        peerHandle = pUser.ifBlank { pId }
                        peerId = pId.takeIf { it.isNotBlank() }
                        break
                    }
                }

                val msgsArr = conv.optJSONObject("messages")?.optJSONArray("data") ?: JSONArray()
                val parsedMsgs = mutableListOf<DmMessage>()
                for (m in (msgsArr.length() - 1) downTo 0) {
                    val mObj = msgsArr.optJSONObject(m) ?: continue
                    val fromObj = mObj.optJSONObject("from")
                    val fromId = fromObj?.optString("id").orEmpty()
                    val fromUsername = fromObj?.optString("username").orEmpty()
                    val isMe = fromId == igId || fromUsername.equals(myUsername, ignoreCase = true)
                    val text = mObj.optString("message").ifBlank { "[Media xabari]" }
                    parsedMsgs.add(
                        DmMessage(
                            id = mObj.optString("id"),
                            threadId = convId,
                            senderRole = if (isMe) DmSenderRole.ME.wireValue else DmSenderRole.PEER.wireValue,
                            body = text
                        )
                    )
                }

                val lastMsg = parsedMsgs.lastOrNull()?.body ?: "Suhbat"
                threads.add(
                    DmThread(
                        id = convId,
                        userId = igId,
                        peerName = peerName,
                        peerHandle = peerHandle,
                        peerExternalId = peerId,
                        lastMessage = lastMsg,
                        unreadCount = 0L
                    )
                )
                messagesMap[convId] = parsedMsgs
            }
            threads to messagesMap
        } catch (_: Exception) {
            emptyList<DmThread>() to emptyMap()
        }
    }

    private fun executeGet(
        url: String,
        token: String,
        query: Map<String, String> = emptyMap()
    ): JSONObject {
        val builder = url.toHttpUrl().newBuilder()
        query.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        val request = Request.Builder()
            .url(builder.build())
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrElse { JSONObject() }
            if (!response.isSuccessful) {
                val metaMsg = json.optJSONObject("error")?.optString("message").orEmpty()
                throw IllegalStateException(
                    metaMsg.ifBlank { "Instagram API xatosi (HTTP ${response.code})" }
                )
            }
            return json
        }
    }

    private fun executePostForm(
        url: String,
        token: String,
        params: Map<String, String>
    ): JSONObject {
        val formBuilder = FormBody.Builder()
        params.forEach { (k, v) -> formBuilder.add(k, v) }
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .post(formBuilder.build())
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrElse { JSONObject() }
            if (!response.isSuccessful) {
                val metaMsg = json.optJSONObject("error")?.optString("message").orEmpty()
                throw IllegalStateException(
                    metaMsg.ifBlank { "Instagram API yozish xatosi (HTTP ${response.code})" }
                )
            }
            return json
        }
    }
}
