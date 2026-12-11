package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiEngine
import com.example.data.CreatorRepository
import com.example.data.InstagramAccountSnapshot
import com.example.data.InstagramGraphClient
import com.example.data.JarvisPreferencesRepository
import com.example.model.AccentStyle
import com.example.model.CreatorAnalyticsSummary
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DmMessage
import com.example.model.DmSenderRole
import com.example.model.DmThread
import com.example.model.GeneratedHookPack
import com.example.model.InstagramConnectionStatus
import com.example.model.JarvisUserPreferences
import com.example.model.PostComment
import com.example.model.PostKind
import com.example.model.SpeechLanguage
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "CreatorViewModel"

sealed interface FeedDataState<out T> {
    data object Loading : FeedDataState<Nothing>
    data class Success<T>(val data: T) : FeedDataState<T>
    data class Error(val message: String) : FeedDataState<Nothing>
}

data class CreatorStudioUiState(
    val profile: UserProfile = UserProfile(),
    val stories: List<CreatorStory> = emptyList(),
    val posts: List<CreatorPost> = emptyList(),
    val dmThreads: List<DmThread> = emptyList(),
    val activeComments: List<PostComment> = emptyList(),
    val activeDmMessages: List<DmMessage> = emptyList(),
    val activeCommentPostId: String? = null,
    val activeDmThreadId: String? = null,
    val analytics: CreatorAnalyticsSummary = CreatorAnalyticsSummary(0, 0, 0, 0, 0, 0, 0, 0f, null),
    val instagramStatus: InstagramConnectionStatus = InstagramConnectionStatus(),
    val hookPack: GeneratedHookPack? = null,
    val isGeneratingAi: Boolean = false,
    val isPublishing: Boolean = false,
    val dmDraftText: String = "",
    val statusBanner: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CreatorViewModel(
    private val repository: CreatorRepository,
    private val aiEngine: JarvisAiEngine,
    private val preferencesRepository: JarvisPreferencesRepository,
    private val instagramClient: InstagramGraphClient,
    private val currentUserId: String,
    initialDisplayName: String,
    initialUsername: String
) : ViewModel() {

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    private val _activeDmThreadId = MutableStateFlow<String?>(null)
    private val _hookPack = MutableStateFlow<GeneratedHookPack?>(null)
    private val _isGeneratingAi = MutableStateFlow(false)
    private val _isPublishing = MutableStateFlow(false)
    private val _dmDraftText = MutableStateFlow("")
    private val _statusBanner = MutableStateFlow<String?>(null)

    private val _liveSnapshot = MutableStateFlow<InstagramAccountSnapshot?>(null)
    private val _liveComments = MutableStateFlow<List<PostComment>>(emptyList())
    private val _isSyncingInstagram = MutableStateFlow(false)
    private val _lastSyncedLabel = MutableStateFlow<String?>(null)

    private val profileFlow: StateFlow<FeedDataState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .map<UserProfile?, FeedDataState<UserProfile?>> { FeedDataState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "Profilni yuklab bo‘lmadi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FeedDataState.Loading)

    private val storiesFlow: StateFlow<FeedDataState<List<CreatorStory>>> =
        repository.observeStories(currentUserId)
            .map<List<CreatorStory>, FeedDataState<List<CreatorStory>>> { FeedDataState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "Storylarni yuklab bo‘lmadi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FeedDataState.Loading)

    private val postsFlow: StateFlow<FeedDataState<List<CreatorPost>>> =
        repository.observePosts(currentUserId)
            .map<List<CreatorPost>, FeedDataState<List<CreatorPost>>> { FeedDataState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "Postlarni yuklab bo‘lmadi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FeedDataState.Loading)

    private val dmThreadsFlow: StateFlow<FeedDataState<List<DmThread>>> =
        repository.observeDmThreads(currentUserId)
            .map<List<DmThread>, FeedDataState<List<DmThread>>> { FeedDataState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "DM xabarlarini yuklab bo‘lmadi")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FeedDataState.Loading)

    private val activeCommentsFlow: StateFlow<List<PostComment>> =
        _activeCommentPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(currentUserId, postId)
                .catch { error ->
                    unwrapFirestoreError(error, "Izohlarni yuklab bo‘lmadi")
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val activeDmMessagesFlow: StateFlow<List<DmMessage>> =
        _activeDmThreadId.flatMapLatest { threadId ->
            if (threadId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDmMessages(currentUserId, threadId)
                .catch { error ->
                    unwrapFirestoreError(error, "Xabarlarni yuklab bo‘lmadi")
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val coreStreamsFlow = combine(
        profileFlow,
        storiesFlow,
        postsFlow,
        dmThreadsFlow
    ) { profileState, storiesState, postsState, dmState ->
        CoreStreams(profileState, storiesState, postsState, dmState)
    }

    private val activeDetailsFlow = combine(
        _activeCommentPostId,
        activeCommentsFlow,
        _activeDmThreadId,
        activeDmMessagesFlow,
        _liveComments
    ) { commentPostId, comments, dmThreadId, messages, liveComments ->
        ActiveDetails(commentPostId, comments, dmThreadId, messages, liveComments)
    }

    private val transientUiFlow = combine(
        _hookPack,
        _isGeneratingAi,
        _isPublishing,
        _dmDraftText,
        _statusBanner
    ) { hookPack, genAi, pub, dmDraft, banner ->
        TransientFlags(hookPack, genAi, pub, dmDraft, banner)
    }

    private val instagramSyncFlow = combine(
        preferencesRepository.preferencesFlow,
        _liveSnapshot,
        _isSyncingInstagram,
        _lastSyncedLabel
    ) { prefs, snapshot, syncing, syncedAt ->
        InstagramSyncBundle(prefs, snapshot, syncing, syncedAt)
    }

    val uiState: StateFlow<CreatorStudioUiState> = combine(
        coreStreamsFlow,
        activeDetailsFlow,
        transientUiFlow,
        instagramSyncFlow
    ) { core, active, flags, ig ->
        val hasToken = ig.prefs.instagramAccessToken.isNotBlank()
        val liveSnap = ig.snapshot
        val liveActive = hasToken && ig.prefs.useLiveInstagramMode && liveSnap != null

        val profile = if (liveActive) {
            liveSnap!!.profile
        } else {
            (core.profile as? FeedDataState.Success)?.data ?: UserProfile(userId = currentUserId)
        }
        val stories = if (liveActive) {
            liveSnap!!.stories
        } else {
            (core.stories as? FeedDataState.Success)?.data ?: emptyList()
        }
        val posts = if (liveActive) {
            liveSnap!!.posts
        } else {
            (core.posts as? FeedDataState.Success)?.data ?: emptyList()
        }
        val threads = if (liveActive) {
            liveSnap!!.dmThreads
        } else {
            (core.dmThreads as? FeedDataState.Success)?.data ?: emptyList()
        }

        val resolvedComments = if (liveActive) active.liveComments else active.comments
        val resolvedDmMessages = if (liveActive && !active.dmThreadId.isNullOrBlank()) {
            liveSnap!!.dmMessagesByThreadId[active.dmThreadId].orEmpty()
        } else {
            active.messages
        }

        val firstError = if (liveActive) null else {
            listOf(core.profile, core.stories, core.posts, core.dmThreads)
                .filterIsInstance<FeedDataState.Error>()
                .firstOrNull()?.message
        }

        val loading = if (liveActive) ig.syncing else {
            core.posts is FeedDataState.Loading && core.stories is FeedDataState.Loading
        }

        val igStatus = InstagramConnectionStatus(
            connected = hasToken && liveSnap != null,
            activeModeLive = liveActive,
            igUserId = liveSnap?.igUserId.orEmpty(),
            igUsername = liveSnap?.profile?.username.orEmpty(),
            accountType = liveSnap?.accountType.orEmpty(),
            maskedToken = instagramClient.maskToken(ig.prefs.instagramAccessToken),
            isSyncing = ig.syncing,
            lastSyncedLabel = ig.syncedAt,
            capabilityNote = liveSnap?.capabilityNote
        )

        CreatorStudioUiState(
            profile = profile,
            stories = stories,
            posts = posts,
            dmThreads = threads,
            activeComments = resolvedComments,
            activeDmMessages = resolvedDmMessages,
            activeCommentPostId = active.commentPostId,
            activeDmThreadId = active.dmThreadId,
            analytics = computeAnalytics(posts, stories),
            instagramStatus = igStatus,
            hookPack = flags.hookPack,
            isGeneratingAi = flags.isGeneratingAi,
            isPublishing = flags.isPublishing,
            dmDraftText = flags.dmDraftText,
            statusBanner = flags.statusBanner,
            isLoading = loading,
            errorMessage = firstError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CreatorStudioUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureProfileAndStarterContent(
                defaultDisplayName = initialDisplayName,
                defaultUsername = initialUsername
            ).onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Boshlang‘ich maʼlumotni yuklashda xato"
            }
        }

        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.instagramAccessToken.isNotBlank() && prefs.useLiveInstagramMode) {
                syncWithToken(prefs.instagramAccessToken, saveTokenOnSuccess = false, quietError = false)
            }
        }
    }

    fun connectInstagramToken(rawToken: String) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) {
            _statusBanner.value = "Instagram Professional Token kiriting."
            return
        }
        viewModelScope.launch {
            syncWithToken(clean, saveTokenOnSuccess = true, quietError = false)
        }
    }

    fun refreshInstagramData() {
        viewModelScope.launch {
            val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
            if (token.isBlank()) {
                _statusBanner.value = "Avval Instagram Professional Token ulang."
                return@launch
            }
            syncWithToken(token, saveTokenOnSuccess = false, quietError = false)
        }
    }

    fun toggleLiveInstagramMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseLiveInstagramMode(enabled)
            if (enabled && _liveSnapshot.value == null) {
                val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
                if (token.isNotBlank()) {
                    syncWithToken(token, saveTokenOnSuccess = false, quietError = false)
                }
            }
        }
    }

    fun disconnectInstagram() {
        viewModelScope.launch {
            preferencesRepository.clearInstagramToken()
            _liveSnapshot.value = null
            _liveComments.value = emptyList()
            _lastSyncedLabel.value = null
            _statusBanner.value = "Instagram tokeni uzildi. Studio rejimiga qaytildi."
        }
    }

    private suspend fun syncWithToken(
        token: String,
        saveTokenOnSuccess: Boolean,
        quietError: Boolean
    ) {
        _isSyncingInstagram.value = true
        val result = instagramClient.fetchAccountSnapshot(token)
        _isSyncingInstagram.value = false
        result.onSuccess { snapshot ->
            if (saveTokenOnSuccess) {
                preferencesRepository.saveInstagramToken(token)
            }
            _liveSnapshot.value = snapshot
            _lastSyncedLabel.value = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            _statusBanner.value = "@${snapshot.profile.username} Instagram Professional ulandi!"
        }.onFailure { err ->
            if (!quietError) {
                _statusBanner.value = err.localizedMessage ?: "Token tekshiruvida xato"
            }
        }
    }

    fun openComments(postId: String) {
        _activeCommentPostId.value = postId
        if (uiState.value.instagramStatus.activeModeLive) {
            _liveComments.value = emptyList()
            viewModelScope.launch {
                val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
                instagramClient.fetchMediaComments(token, postId)
                    .onSuccess { _liveComments.value = it }
                    .onFailure { e ->
                        _statusBanner.value = e.localizedMessage ?: "Instagram izohlarini yuklab bo‘lmadi"
                    }
            }
        }
    }

    fun closeComments() {
        _activeCommentPostId.value = null
        _liveComments.value = emptyList()
    }

    fun openDmThread(threadId: String) {
        _activeDmThreadId.value = threadId
        _dmDraftText.value = ""
        if (!uiState.value.instagramStatus.activeModeLive) {
            viewModelScope.launch { repository.markDmRead(threadId) }
        }
    }

    fun closeDmThread() {
        _activeDmThreadId.value = null
        _dmDraftText.value = ""
    }

    fun updateDmDraft(text: String) {
        _dmDraftText.value = text
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun onStoryViewed(storyId: String) {
        if (uiState.value.instagramStatus.activeModeLive) return
        viewModelScope.launch { repository.incrementStoryView(storyId) }
    }

    fun toggleLike(post: CreatorPost) {
        if (uiState.value.instagramStatus.activeModeLive) {
            val snap = _liveSnapshot.value ?: return
            val nextLiked = !post.likedByOwner
            val nextCount = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0L)
            _liveSnapshot.value = snap.copy(
                posts = snap.posts.map {
                    if (it.id == post.id) it.copy(likedByOwner = nextLiked, likesCount = nextCount) else it
                }
            )
            return
        }
        viewModelScope.launch {
            repository.toggleLike(post).onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Layk saqlanmadi"
            }
        }
    }

    fun toggleSave(post: CreatorPost) {
        if (uiState.value.instagramStatus.activeModeLive) {
            val snap = _liveSnapshot.value ?: return
            _liveSnapshot.value = snap.copy(
                posts = snap.posts.map {
                    if (it.id == post.id) it.copy(savedByOwner = !post.savedByOwner) else it
                }
            )
            return
        }
        viewModelScope.launch {
            repository.toggleSave(post).onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Saqlashda xato"
            }
        }
    }

    fun addComment(postId: String, body: String) {
        val clean = body.trim()
        if (clean.isEmpty()) return
        if (uiState.value.instagramStatus.activeModeLive) {
            viewModelScope.launch {
                val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
                instagramClient.postMediaComment(token, postId, clean)
                    .onSuccess {
                        _statusBanner.value = "Instagramga izoh yuborildi!"
                        openComments(postId)
                    }
                    .onFailure { e ->
                        _statusBanner.value = e.localizedMessage ?: "Instagramga izoh yozish ruxsati yetarli emas"
                    }
            }
            return
        }
        viewModelScope.launch {
            val author = uiState.value.profile.displayName.ifBlank { "Creator" }
            repository.addComment(postId, author, clean).onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Izoh qo‘shilmadi"
            }
        }
    }

    fun publishStory(hookText: String, mediaUri: String?, accentStyle: AccentStyle, onSuccess: () -> Unit) {
        if (uiState.value.instagramStatus.activeModeLive) {
            _statusBanner.value = "Story Meta Graph API orqali faqat ochiq HTTPS rasm/video havolasi bilan Post/Reels bo‘limidan joylanadi."
            return
        }
        viewModelScope.launch {
            _isPublishing.value = true
            val author = uiState.value.profile.displayName.ifBlank { "Creator" }
            val result = repository.publishStory(author, hookText, mediaUri, accentStyle)
            _isPublishing.value = false
            result.onSuccess {
                _statusBanner.value = "Story joylandi!"
                onSuccess()
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Story joylanmadi"
            }
        }
    }

    fun publishPostOrReel(
        kind: PostKind,
        caption: String,
        hookText: String,
        audioLabel: String,
        mediaUri: String?,
        accentStyle: AccentStyle,
        onSuccess: () -> Unit
    ) {
        if (uiState.value.instagramStatus.activeModeLive) {
            val publicUrl = mediaUri?.trim().orEmpty()
            if (!publicUrl.startsWith("https://", ignoreCase = true)) {
                _statusBanner.value = "Real Instagramga joylash uchun ochiq HTTPS rasm/video havolasini (https://...) kiriting."
                return
            }
            val snap = _liveSnapshot.value ?: return
            viewModelScope.launch {
                _isPublishing.value = true
                val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
                val fullCaption = listOf(hookText.trim(), caption.trim())
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
                val result = instagramClient.publishPublicUrlMedia(
                    rawToken = token,
                    igUserId = snap.igUserId,
                    isReel = kind == PostKind.REEL,
                    publicMediaUrl = publicUrl,
                    caption = fullCaption
                )
                _isPublishing.value = false
                result.onSuccess {
                    _statusBanner.value = "Instagram Professional akkauntingizga joylandi!"
                    refreshInstagramData()
                    onSuccess()
                }.onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Instagramga joylashda xato"
                }
            }
            return
        }

        viewModelScope.launch {
            _isPublishing.value = true
            val author = uiState.value.profile.displayName.ifBlank { "Creator" }
            val result = repository.publishPostOrReel(
                kind = kind,
                authorName = author,
                caption = caption,
                hookText = hookText,
                audioLabel = audioLabel,
                mediaUri = mediaUri,
                accentStyle = accentStyle
            )
            _isPublishing.value = false
            result.onSuccess {
                _statusBanner.value = if (kind == PostKind.REEL) "Reels joylandi!" else "Post joylandi!"
                onSuccess()
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Joylashtirishda xato"
            }
        }
    }

    fun createDmThread(peerName: String, peerHandle: String, firstMessage: String) {
        if (uiState.value.instagramStatus.activeModeLive) {
            _statusBanner.value = "Instagram DM faqat mavjud suhbatlarga javob yuborishni qo‘llab-quvvatlaydi."
            return
        }
        viewModelScope.launch {
            repository.createDmThread(peerName, peerHandle, firstMessage)
                .onSuccess { newId -> _activeDmThreadId.value = newId }
                .onFailure { e -> _statusBanner.value = e.localizedMessage ?: "Yangi DM yaratilmadi" }
        }
    }

    fun sendDmMessage(threadId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _dmDraftText.value = ""

        if (uiState.value.instagramStatus.activeModeLive) {
            val snap = _liveSnapshot.value ?: return
            val thread = snap.dmThreads.firstOrNull { it.id == threadId }
            val peerId = thread?.peerExternalId.orEmpty()
            if (peerId.isBlank()) {
                _statusBanner.value = "Qabul qiluvchi ID topilmadi."
                return
            }
            viewModelScope.launch {
                val token = preferencesRepository.preferencesFlow.first().instagramAccessToken
                instagramClient.sendInstagramDm(token, snap.igUserId, peerId, clean)
                    .onSuccess {
                        val appended = snap.dmMessagesByThreadId[threadId].orEmpty() + DmMessage(
                            id = "local_${System.currentTimeMillis()}",
                            threadId = threadId,
                            senderRole = DmSenderRole.ME.wireValue,
                            body = clean
                        )
                        _liveSnapshot.value = snap.copy(
                            dmThreads = snap.dmThreads.map {
                                if (it.id == threadId) it.copy(lastMessage = clean) else it
                            },
                            dmMessagesByThreadId = snap.dmMessagesByThreadId + (threadId to appended)
                        )
                    }
                    .onFailure { e ->
                        _statusBanner.value = e.localizedMessage ?: "Instagram DM yuborishda xato"
                    }
            }
            return
        }

        viewModelScope.launch {
            repository.sendDmMessage(threadId, clean, DmSenderRole.ME)
                .onFailure { e -> _statusBanner.value = e.localizedMessage ?: "Xabar yuborilmadi" }
        }
    }

    fun generateAiDmDraft(peerName: String, lastMessage: String, language: SpeechLanguage) {
        viewModelScope.launch {
            _isGeneratingAi.value = true
            try {
                val reply = aiEngine.generateDmReply(peerName, lastMessage, language)
                _dmDraftText.value = reply
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "DM AI timeout", e)
                _statusBanner.value = "AI javob yozishda vaqt tugadi."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "DM AI error", e)
                _statusBanner.value = e.localizedMessage ?: "AI javob yarata olmadi."
            } finally {
                _isGeneratingAi.value = false
            }
        }
    }

    fun generateViralHooks(topic: String, language: SpeechLanguage) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _isGeneratingAi.value = true
            try {
                val pack = aiEngine.generateViralHookPack(topic, language)
                _hookPack.value = pack
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Hook AI timeout", e)
                _statusBanner.value = "Hook yaratishda vaqt tugadi. Qayta urinib ko‘ring."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Hook AI error", e)
                _statusBanner.value = e.localizedMessage ?: "Hook yaratishda xatolik yuz berdi."
            } finally {
                _isGeneratingAi.value = false
            }
        }
    }

    fun updateProfile(displayName: String, username: String, bio: String) {
        if (uiState.value.instagramStatus.activeModeLive) {
            _statusBanner.value = "Haqiqiy Instagram profil maʼlumotlari Instagram ilovasining o‘zidan tahrirlanadi."
            return
        }
        viewModelScope.launch {
            repository.updateProfile(displayName, username, bio)
                .onSuccess { _statusBanner.value = "Profil yangilandi" }
                .onFailure { e -> _statusBanner.value = e.localizedMessage ?: "Profil saqlanmadi" }
        }
    }

    private fun computeAnalytics(posts: List<CreatorPost>, stories: List<CreatorStory>): CreatorAnalyticsSummary {
        val regularPosts = posts.count { PostKind.fromWire(it.kind) == PostKind.POST }
        val reels = posts.count { PostKind.fromWire(it.kind) == PostKind.REEL }
        val postViews = posts.sumOf { it.viewsCount }
        val storyViews = stories.sumOf { it.viewsCount }
        val totalViews = postViews + storyViews
        val totalLikes = posts.sumOf { it.likesCount }
        val totalComments = posts.sumOf { it.commentsCount }
        val totalShares = posts.sumOf { it.sharesCount }
        val rate = if (totalViews > 0) {
            ((totalLikes + totalComments + totalShares).toFloat() / totalViews.toFloat()) * 100f
        } else 0f
        val top = posts.maxByOrNull { it.viewsCount + (it.likesCount * 4L) }

        return CreatorAnalyticsSummary(
            totalPosts = regularPosts,
            totalReels = reels,
            totalStories = stories.size,
            totalViews = totalViews,
            totalLikes = totalLikes,
            totalComments = totalComments,
            totalShares = totalShares,
            engagementRatePercent = rate,
            topHookPost = top
        )
    }

    private fun unwrapFirestoreError(error: Throwable, fallbackMsg: String): FeedDataState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Firestore stream error", rootError)
        return FeedDataState.Error(rootError.localizedMessage ?: fallbackMsg)
    }

    private data class CoreStreams(
        val profile: FeedDataState<UserProfile?>,
        val stories: FeedDataState<List<CreatorStory>>,
        val posts: FeedDataState<List<CreatorPost>>,
        val dmThreads: FeedDataState<List<DmThread>>
    )

    private data class ActiveDetails(
        val commentPostId: String?,
        val comments: List<PostComment>,
        val dmThreadId: String?,
        val messages: List<DmMessage>,
        val liveComments: List<PostComment>
    )

    private data class TransientFlags(
        val hookPack: GeneratedHookPack?,
        val isGeneratingAi: Boolean,
        val isPublishing: Boolean,
        val dmDraftText: String,
        val statusBanner: String?
    )

    private data class InstagramSyncBundle(
        val prefs: JarvisUserPreferences,
        val snapshot: InstagramAccountSnapshot?,
        val syncing: Boolean,
        val syncedAt: String?
    )
}
