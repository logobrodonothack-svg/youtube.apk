package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ChannelInfo
import com.example.data.model.Playlist
import com.example.data.model.PlaylistVisibility
import com.example.data.model.PostMediaType
import com.example.data.model.SavedVideo
import com.example.data.model.Story
import com.example.data.model.StoryComment
import com.example.data.model.Subscription
import com.example.data.model.ThemePreference
import com.example.data.model.UploadedVideo
import com.example.data.model.UserComment
import com.example.data.model.UserPost
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class YouTubeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- STREAMS ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeSavedVideos(userId: String): Flow<List<SavedVideo>> = flow {
        val path = "users/$userId/savedVideos"
        emitAll(
            db.collection("users").document(userId).collection("savedVideos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<Subscription>> = flow {
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> = flow {
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeComments(userId: String): Flow<List<UserComment>> = flow {
        val path = "users/$userId/comments"
        emitAll(
            db.collection("users").document(userId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeUploadedVideos(userId: String): Flow<List<UploadedVideo>> = flow {
        val path = "users/$userId/uploadedVideos"
        emitAll(
            db.collection("users").document(userId).collection("uploadedVideos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UploadedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observePosts(userId: String): Flow<List<UserPost>> = flow {
        val path = "users/$userId/posts"
        emitAll(
            db.collection("users").document(userId).collection("posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeStories(userId: String): Flow<List<Story>> = flow {
        val path = "users/$userId/stories"
        emitAll(
            db.collection("users").document(userId).collection("stories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeStoryComments(userId: String, storyId: String): Flow<List<StoryComment>> = flow {
        val path = "users/$userId/stories/$storyId/comments"
        emitAll(
            db.collection("users").document(userId)
                .collection("stories").document(storyId)
                .collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoryComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    // --- PROFILE ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user changed." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: user.email?.substringBefore("@")?.takeIf { it.isNotEmpty() }
                    ?: "Creator").take(80)
                val rawHandle = safeName.lowercase().replace(Regex("[^a-z0-9]"), "").ifEmpty { "creator" }
                val handle = "@${rawHandle.take(30)}"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to handle,
                    "email" to user.email?.take(120)?.takeIf { it.isNotBlank() },
                    "photoUrl" to user.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() },
                    "bio" to "Sharing favorite videos, playlists, and channels.",
                    "themePreference" to ThemePreference.SYSTEM.name,
                    "notificationsEnabled" to true,
                    "autoplayEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            } else {
                // Keep Google photo/email refreshed without overriding user's custom name/bio
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.email?.take(120)?.takeIf { it.isNotBlank() }?.let { updates["email"] = it }
                user.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() }?.let { updates["photoUrl"] = it }
                if (updates.size > 1) {
                    ref.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().take(80)
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.take(40)
            val cleanBio = bio.trim().take(240)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanHandle.length >= 2) { "Handle must have at least 1 character after @." }
            val ref = db.collection("users").document(uid)
            val updates = mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChannel(
        channelName: String,
        channelHandle: String,
        channelUrl: String,
        channelDescription: String,
        profileImageUri: String?,
        bannerImageUri: String?,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = channelName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Channel name cannot be empty." }
            val strippedHandle = channelHandle.trim().removePrefix("@")
                .lowercase()
                .replace(Regex("[^a-z0-9._-]"), "")
                .take(39)
            require(strippedHandle.isNotEmpty()) { "Channel handle must include letters or numbers." }
            val cleanHandle = "@$strippedHandle"
            val cleanUrl = channelUrl.trim()
                .ifEmpty { "https://youtube.com/$cleanHandle" }
                .take(160)
            val cleanDescription = channelDescription.trim().take(1000)
            val cleanProfileUri = profileImageUri.orEmpty().trim().take(500)
            val cleanBannerUri = bannerImageUri.orEmpty().trim().take(500)

            val updates = mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "bio" to cleanDescription.take(240),
                "channelCreated" to true,
                "channelName" to cleanName,
                "channelHandle" to cleanHandle,
                "channelUrl" to cleanUrl,
                "channelDescription" to cleanDescription,
                "profileImageUri" to cleanProfileUri,
                "bannerImageUri" to cleanBannerUri,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        themePreference: ThemePreference? = null,
        notificationsEnabled: Boolean? = null,
        autoplayEnabled: Boolean? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            themePreference?.let { updates["themePreference"] = it.name }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            autoplayEnabled?.let { updates["autoplayEnabled"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SAVED VIDEOS (History, Like, Dislike, Watch Later) ---

    suspend fun upsertSavedVideo(
        video: VideoItem,
        liked: Boolean? = null,
        disliked: Boolean? = null,
        watchLater: Boolean? = null,
        watched: Boolean? = null,
        progressPercent: Int? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedVideos/${video.id}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/savedVideos/${video.id}"
            val ref = db.collection("users").document(uid).collection("savedVideos").document(video.id)
            val snap = ref.get().await()
            val safeProgress = progressPercent?.coerceIn(0, 100)?.toLong()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "videoId" to video.id.take(64),
                    "title" to video.title.take(160),
                    "channelName" to video.channel.name.take(80),
                    "channelHandle" to video.channel.handle.take(50),
                    "duration" to video.duration.take(16),
                    "viewsLabel" to video.viewsLabel.take(32),
                    "category" to video.category.take(32),
                    "liked" to (liked ?: false),
                    "disliked" to (disliked ?: false),
                    "watchLater" to (watchLater ?: false),
                    "watched" to (watched ?: false),
                    "progressPercent" to (safeProgress ?: 0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to video.title.take(160),
                    "viewsLabel" to video.viewsLabel.take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                liked?.let { updates["liked"] = it }
                disliked?.let { updates["disliked"] = it }
                watchLater?.let { updates["watchLater"] = it }
                watched?.let { updates["watched"] = it }
                safeProgress?.let { updates["progressPercent"] = it }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromHistory(videoId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedVideos/$videoId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/savedVideos/$videoId"
            val ref = db.collection("users").document(uid).collection("savedVideos").document(videoId)
            ref.update(
                mapOf(
                    "watched" to false,
                    "progressPercent" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- SUBSCRIPTIONS ---

    suspend fun subscribe(channel: ChannelInfo): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscriptions/${channel.id}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/subscriptions/${channel.id}"
            val ref = db.collection("users").document(uid).collection("subscriptions").document(channel.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "channelId" to channel.id.take(64),
                    "channelName" to channel.name.take(80),
                    "channelHandle" to channel.handle.take(50),
                    "subscribersLabel" to channel.subscribersLabel.take(32),
                    "bellEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unsubscribe(channelId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/subscriptions/$channelId"
            db.collection("users").document(uid).collection("subscriptions").document(channelId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscriptionBell(channelId: String, bellEnabled: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/subscriptions/$channelId"
            db.collection("users").document(uid).collection("subscriptions").document(channelId)
                .update(
                    mapOf(
                        "bellEnabled" to bellEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PLAYLISTS ---

    suspend fun createPlaylist(
        name: String,
        description: String,
        visibility: PlaylistVisibility,
        initialVideoId: String? = null,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Playlist name is required." }
            val cleanDesc = description.trim().take(200)
            val videos = if (!initialVideoId.isNullOrBlank()) listOf(initialVideoId) else emptyList()
            val ref = db.collection("users").document(uid).collection("playlists").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to cleanDesc.takeIf { it.isNotEmpty() },
                "visibility" to visibility.name,
                "videoIds" to videos,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistVideos(playlistId: String, videoIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            require(playlistId.isNotBlank()) { "Playlist ID is blank." }
            path = "users/$uid/playlists/$playlistId"
            val bounded = videoIds.distinct().take(50)
            db.collection("users").document(uid).collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "videoIds" to bounded,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistMeta(
        playlistId: String,
        name: String,
        description: String,
        visibility: PlaylistVisibility,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Playlist name is required." }
            path = "users/$uid/playlists/$playlistId"
            val updates = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(200),
                "visibility" to visibility.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).collection("playlists").document(playlistId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/playlists/$playlistId"
            db.collection("users").document(uid).collection("playlists").document(playlistId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COMMENTS ---

    suspend fun addComment(
        videoId: String,
        authorName: String,
        authorHandle: String,
        text: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val ref = db.collection("users").document(uid).collection("comments").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "videoId" to videoId.take(64),
                "authorName" to authorName.trim().ifEmpty { "Creator" }.take(80),
                "authorHandle" to authorHandle.trim().ifEmpty { "@creator" }.take(50),
                "text" to cleanText,
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun likeUserComment(commentId: String, newCount: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments/$commentId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/comments/$commentId"
            db.collection("users").document(uid).collection("comments").document(commentId)
                .update(
                    mapOf(
                        "likesCount" to newCount.coerceIn(0L, 100_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comments/$commentId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/comments/$commentId"
            db.collection("users").document(uid).collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- UPLOADED VIDEOS ---

    suspend fun publishUploadedVideo(
        title: String,
        description: String,
        videoUri: String,
        durationLabel: String,
        fileName: String?,
        sizeLabel: String?,
        category: String,
        visibility: PlaylistVisibility,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/uploadedVideos"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Video title is required." }
            val cleanUri = videoUri.trim().take(500)
            require(cleanUri.isNotEmpty()) { "Please choose a video first." }
            val ref = db.collection("users").document(uid).collection("uploadedVideos").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to description.trim().take(2000),
                "videoUri" to cleanUri,
                "durationLabel" to durationLabel.trim().ifEmpty { "0:00" }.take(24),
                "fileName" to fileName?.trim()?.take(160)?.takeIf { it.isNotEmpty() },
                "sizeLabel" to sizeLabel?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "category" to category.trim().ifEmpty { "Tech" }.take(32),
                "visibility" to visibility.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUploadedVideo(videoId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/uploadedVideos/$videoId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/uploadedVideos/$videoId"
            db.collection("users").document(uid).collection("uploadedVideos").document(videoId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- USER POSTS (Caption + up to 100 Photo/Video Carousel) ---

    suspend fun publishPost(
        caption: String,
        mediaItems: List<Pair<String, PostMediaType>>,
        visibility: PlaylistVisibility,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(2200)
            val bounded = mediaItems.take(100)
            require(cleanCaption.isNotEmpty() || bounded.isNotEmpty()) {
                "Add a caption or select at least one photo or video."
            }
            val ref = db.collection("users").document(uid).collection("posts").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "caption" to cleanCaption,
                "mediaUris" to bounded.map { it.first.take(500) },
                "mediaTypes" to bounded.map { it.second.name },
                "visibility" to visibility.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts/$postId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/posts/$postId"
            db.collection("users").document(uid).collection("posts").document(postId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STORIES (Photo / Video up to 60 seconds) ---

    suspend fun publishStory(
        mediaUri: String,
        mediaType: PostMediaType,
        caption: String,
        durationSeconds: Int,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stories"
        return try {
            val uid = requireUserId()
            val cleanUri = mediaUri.trim().take(500)
            require(cleanUri.isNotEmpty()) { "Select a photo or video first." }
            val safeDuration = durationSeconds.coerceIn(1, 60).toLong()
            val ref = db.collection("users").document(uid).collection("stories").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "mediaUri" to cleanUri,
                "mediaType" to mediaType.name,
                "caption" to caption.trim().take(200),
                "durationSeconds" to safeDuration,
                "likesCount" to 0L,
                "liked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStoryLike(storyId: String, liked: Boolean, likesCount: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stories/$storyId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/stories/$storyId"
            db.collection("users").document(uid).collection("stories").document(storyId)
                .update(
                    mapOf(
                        "liked" to liked,
                        "likesCount" to likesCount.coerceIn(0L, 100_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stories/$storyId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/stories/$storyId"
            db.collection("users").document(uid).collection("stories").document(storyId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addStoryComment(
        storyId: String,
        authorName: String,
        authorHandle: String,
        text: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stories/$storyId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val ref = db.collection("users").document(uid)
                .collection("stories").document(storyId)
                .collection("comments").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "storyId" to storyId.take(128),
                "authorName" to authorName.trim().ifEmpty { "Creator" }.take(80),
                "authorHandle" to authorHandle.trim().ifEmpty { "@creator" }.take(50),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStoryComment(storyId: String, commentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stories/$storyId/comments/$commentId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/stories/$storyId/comments/$commentId"
            db.collection("users").document(uid)
                .collection("stories").document(storyId)
                .collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
