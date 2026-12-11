package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AccentStyle
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DmMessage
import com.example.model.DmSenderRole
import com.example.model.DmThread
import com.example.model.PostComment
import com.example.model.PostKind
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "CreatorRepository"

class CreatorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Avval Google hisobingiz bilan kiring.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeStories(userId: String): Flow<List<CreatorStory>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/stories"
        emitAll(
            userDoc(uid).collection("stories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorStory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePosts(userId: String): Flow<List<CreatorPost>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/posts"
        emitAll(
            userDoc(uid).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeComments(userId: String, postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/posts/$postId/comments"
        emitAll(
            userDoc(uid).collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeDmThreads(userId: String): Flow<List<DmThread>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/dmThreads"
        emitAll(
            userDoc(uid).collection("dmThreads")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DmThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeDmMessages(userId: String, threadId: String): Flow<List<DmMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/dmThreads/$threadId/messages"
        emitAll(
            userDoc(uid).collection("dmThreads").document(threadId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DmMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun ensureProfileAndStarterContent(
        defaultDisplayName: String,
        defaultUsername: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val profileSnap = userDoc(uid).get().await()
            val safeDisplay = defaultDisplayName.trim().ifBlank { "Jarvis Creator" }.take(60)
            val safeUser = defaultUsername.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .ifBlank { "jarvis_creator" }
                .take(40)

            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "username" to safeUser,
                    "displayName" to safeDisplay,
                    "bio" to "AI Hook & Reels Studio • Kamera va shaxsiy fayllar himoyalangan",
                    "followersCount" to 1420L,
                    "followingCount" to 192L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(profilePayload).await()

                // Seed starter Stories
                val story1 = userDoc(uid).collection("stories").document("starter_story_1")
                story1.set(
                    mapOf(
                        "userId" to uid,
                        "authorName" to safeDisplay,
                        "hookText" to "3 soniyada Reels ko‘rishni 2x oshirish siri!",
                        "mediaUri" to "res://story_sunset",
                        "accentStyle" to AccentStyle.SUNSET.wireValue,
                        "viewsCount" to 342L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Seed starter Post & Reel
                val post1 = userDoc(uid).collection("posts").document("starter_post_1")
                post1.set(
                    mapOf(
                        "userId" to uid,
                        "kind" to PostKind.POST.wireValue,
                        "authorName" to safeDisplay,
                        "caption" to "Yangi tungi studiya! AI Hook yordamida qamrov oshmoqda.",
                        "hookText" to "90% kontent yaratuvchilar shu xatoni qiladi…",
                        "audioLabel" to "Jarvis Studio • Ambient Beat",
                        "mediaUri" to "res://feed_studio",
                        "accentStyle" to AccentStyle.CYAN.wireValue,
                        "likesCount" to 284L,
                        "likedByOwner" to false,
                        "savedByOwner" to true,
                        "commentsCount" to 1L,
                        "viewsCount" to 1890L,
                        "sharesCount" to 24L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                post1.collection("comments").document("starter_comment_1").set(
                    mapOf(
                        "userId" to uid,
                        "postId" to "starter_post_1",
                        "authorName" to "Madina UI",
                        "body" to "Dizayn juda chiroyli chiqibdi! Hook ham zo‘r.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val reel1 = userDoc(uid).collection("posts").document("starter_reel_1")
                reel1.set(
                    mapOf(
                        "userId" to uid,
                        "kind" to PostKind.REEL.wireValue,
                        "authorName" to safeDisplay,
                        "caption" to "Toshkent tungi ilhom: birinchi 2 soniyada Hook bering!",
                        "hookText" to "Bu ilova telefoningizni ovoz bilan boshqaradi",
                        "audioLabel" to "Original Audio • @jarvis_uz",
                        "mediaUri" to "res://reel_city",
                        "accentStyle" to AccentStyle.SUNSET.wireValue,
                        "likesCount" to 915L,
                        "likedByOwner" to true,
                        "savedByOwner" to false,
                        "commentsCount" to 1L,
                        "viewsCount" to 8420L,
                        "sharesCount" to 76L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                reel1.collection("comments").document("starter_comment_2").set(
                    mapOf(
                        "userId" to uid,
                        "postId" to "starter_reel_1",
                        "authorName" to "Sardor Dev",
                        "body" to "Reels formati haqiqiy Instagramdek ishlayapti!",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Seed starter DM Thread
                val threadRef = userDoc(uid).collection("dmThreads").document("starter_dm_1")
                threadRef.set(
                    mapOf(
                        "userId" to uid,
                        "peerName" to "Dilnoza Tech",
                        "peerHandle" to "@dilnoza_tech",
                        "lastMessage" to "Salom! Reels uchun yangi Hook g‘oyasi bormi?",
                        "unreadCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                threadRef.collection("messages").document("starter_msg_1").set(
                    mapOf(
                        "userId" to uid,
                        "threadId" to "starter_dm_1",
                        "senderRole" to DmSenderRole.PEER.wireValue,
                        "body" to "Salom! Reels uchun yangi Hook g‘oyasi bormi?",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/starter")
            Result.failure(e)
        }
    }

    suspend fun publishStory(
        authorName: String,
        hookText: String,
        mediaUri: String?,
        accentStyle: AccentStyle
    ): Result<Unit> {
        var path = "users/unknown/stories"
        return try {
            val uid = requireUserId()
            val cleanHook = hookText.trim().take(160)
            require(cleanHook.isNotEmpty()) { "Story matni (hook) bo‘sh bo‘lmasligi kerak." }
            val docRef = userDoc(uid).collection("stories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                "hookText" to cleanHook,
                "mediaUri" to mediaUri?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "accentStyle" to accentStyle.wireValue,
                "viewsCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementStoryView(storyId: String): Result<Unit> {
        var path = "users/unknown/stories/$storyId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("stories").document(storyId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishPostOrReel(
        kind: PostKind,
        authorName: String,
        caption: String,
        hookText: String,
        audioLabel: String,
        mediaUri: String?,
        accentStyle: AccentStyle
    ): Result<Unit> {
        var path = "users/unknown/posts"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(600)
            val cleanHook = hookText.trim().take(180)
            require(cleanCaption.isNotEmpty() || cleanHook.isNotEmpty()) {
                "Izoh yoki Hook matnini kiriting."
            }
            val docRef = userDoc(uid).collection("posts").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "kind" to kind.wireValue,
                "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                "caption" to cleanCaption,
                "hookText" to cleanHook,
                "audioLabel" to audioLabel.trim().ifBlank { "Original Audio • Jarvis" }.take(100),
                "mediaUri" to mediaUri?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "accentStyle" to accentStyle.wireValue,
                "likesCount" to 0L,
                "likedByOwner" to false,
                "savedByOwner" to false,
                "commentsCount" to 0L,
                "viewsCount" to 1L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: CreatorPost): Result<Unit> {
        var path = "users/unknown/posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank())
            val docRef = userDoc(uid).collection("posts").document(post.id)
            path = docRef.path
            val nextLiked = !post.likedByOwner
            val delta = if (nextLiked) 1L else if (post.likesCount > 0L) -1L else 0L
            docRef.update(
                mapOf(
                    "likedByOwner" to nextLiked,
                    "likesCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(post: CreatorPost): Result<Unit> {
        var path = "users/unknown/posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank())
            val docRef = userDoc(uid).collection("posts").document(post.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "savedByOwner" to !post.savedByOwner,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, authorName: String, body: String): Result<Unit> {
        var path = "users/unknown/posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(300)
            require(postId.isNotBlank() && cleanBody.isNotEmpty()) { "Izoh matnini kiriting." }
            val postRef = userDoc(uid).collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "userId" to uid,
                    "postId" to postId,
                    "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDmThread(peerName: String, peerHandle: String, firstMessage: String): Result<String> {
        var path = "users/unknown/dmThreads"
        return try {
            val uid = requireUserId()
            val cleanName = peerName.trim().take(60)
            val cleanHandle = peerHandle.trim().ifBlank { "@creator" }.take(40)
            val cleanMsg = firstMessage.trim().take(300)
            require(cleanName.isNotEmpty() && cleanMsg.isNotEmpty()) {
                "Qabul qiluvchi va xabar matnini kiriting."
            }
            val threadRef = userDoc(uid).collection("dmThreads").document()
            path = threadRef.path
            val msgRef = threadRef.collection("messages").document()

            val batch = db.batch()
            batch.set(
                threadRef,
                mapOf(
                    "userId" to uid,
                    "peerName" to cleanName,
                    "peerHandle" to cleanHandle,
                    "lastMessage" to cleanMsg,
                    "unreadCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "threadId" to threadRef.id,
                    "senderRole" to DmSenderRole.ME.wireValue,
                    "body" to cleanMsg,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(threadRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDmMessage(
        threadId: String,
        body: String,
        senderRole: DmSenderRole = DmSenderRole.ME
    ): Result<Unit> {
        var path = "users/unknown/dmThreads/$threadId/messages"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(1000)
            require(threadId.isNotBlank() && cleanBody.isNotEmpty()) { "Xabar matnini kiriting." }
            val threadRef = userDoc(uid).collection("dmThreads").document(threadId)
            val msgRef = threadRef.collection("messages").document()
            path = msgRef.path

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "threadId" to threadId,
                    "senderRole" to senderRole.wireValue,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                threadRef,
                mapOf(
                    "lastMessage" to cleanBody.take(300),
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDmRead(threadId: String): Result<Unit> {
        var path = "users/unknown/dmThreads/$threadId"
        return try {
            val uid = requireUserId()
            val threadRef = userDoc(uid).collection("dmThreads").document(threadId)
            path = threadRef.path
            threadRef.update(
                mapOf(
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, username: String, bio: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Creator" }.take(60),
                    "username" to username.trim().ifBlank { "jarvis_creator" }.take(40),
                    "bio" to bio.trim().take(220),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        Log.w(TAG, "Stream error on $path", error)
    }
}
