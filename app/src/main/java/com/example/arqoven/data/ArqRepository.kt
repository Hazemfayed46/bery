package com.example.arqoven.data

import com.example.arqoven.util.ArqTextUtils
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val MAX_DISPLAY_NAME = 30
private const val MIN_DISPLAY_NAME = 2
private const val MAX_SUBJECT = 160
private const val MAX_CONTENT = 4000
private const val MAX_NOTIF_CONTENT = 200
private const val MAX_MEDIA_ITEMS = 4

class ArqRepository(
  private val db: FirebaseFirestore,
  private val userId: String,
  private val userEmail: String? = null,
  private val googleDisplayName: String? = null,
) {
  private val accountRef = db.collection("users").document(userId)
  private val subscriptionsCol = accountRef.collection("subscriptions")
  private val notificationsCol = accountRef.collection("notifications")
  private val publicProfilesCol = db.collection("public_profiles")
  private val myProfileRef = publicProfilesCol.document(userId)
  private val usernamesCol = db.collection("usernames")
  private val postsCol = db.collection("posts")

  suspend fun ensureAccountInitialized(defaultCountry: String? = null): Result<Unit> =
    try {
      val accountSnap = accountRef.get().await()
      if (!accountSnap.exists()) {
        val data =
          mapOf<String, Any?>(
            "userId" to userId,
            "email" to userEmail?.take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        accountRef.set(data).await()
      }

      val profileSnap = myProfileRef.get().await()
      if (!profileSnap.exists()) {
        val candidate = buildInitialDisplayName(googleDisplayName, userId)
        val claimedName = claimInitialAvailableName(candidate)
        val country =
          defaultCountry?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length in 2..6 }
            ?: Locale.getDefault().country.takeIf { it.length == 2 }?.uppercase(Locale.ROOT)
        val profileData =
          mapOf<String, Any?>(
            "userId" to userId,
            "displayName" to claimedName,
            "country" to country,
            "lastNameChangeMillis" to 0L,
            "postsCount" to 0,
            "repliesCount" to 0,
            "totalReactions" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        myProfileRef.set(profileData).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId")
      Result.failure(e)
    }

  private fun buildInitialDisplayName(rawName: String?, uid: String): String {
    val cleaned = rawName?.trim()?.replace(Regex("""\s+"""), " ").orEmpty()
    return when {
      cleaned.length in MIN_DISPLAY_NAME..MAX_DISPLAY_NAME -> cleaned
      cleaned.length > MAX_DISPLAY_NAME -> cleaned.take(MAX_DISPLAY_NAME).trim()
      else -> "عضو_${uid.take(5).lowercase(Locale.ROOT)}"
    }
  }

  private suspend fun claimInitialAvailableName(base: String): String {
    val suffixes = listOf("", "_${userId.take(3)}", "_${userId.take(5)}")
    for (suffix in suffixes) {
      val candidate = (base.take(MAX_DISPLAY_NAME - suffix.length) + suffix).trim()
      if (candidate.length < MIN_DISPLAY_NAME) continue
      val key = ArqTextUtils.sha256Hex(candidate)
      val ref = usernamesCol.document(key)
      val exists = runCatching { ref.get().await().exists() }.getOrDefault(false)
      if (!exists) {
        val claimMap =
          mapOf(
            "userId" to userId,
            "displayName" to candidate,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        val ok = runCatching { ref.set(claimMap).await() }.isSuccess
        if (ok) return candidate
      }
    }
    return "عضو_${userId.take(6).lowercase(Locale.ROOT)}"
  }

  fun observeMyProfile(): Flow<PublicProfileDoc?> =
    myProfileRef
      .snapshots()
      .map { snap -> snap.toPublicProfile() }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.GET, "public_profiles/$userId")
        throw e
      }

  fun observePublicProfiles(): Flow<List<PublicProfileDoc>> =
    publicProfilesCol
      .orderBy("totalReactions", Query.Direction.DESCENDING)
      .limit(100)
      .snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toPublicProfile() } }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "public_profiles")
        throw e
      }

  fun observeAllPosts(): Flow<List<ArqPostDoc>> =
    postsCol
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(250)
      .snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toPostDoc() } }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "posts")
        throw e
      }

  fun observePost(postId: String): Flow<ArqPostDoc?> =
    postsCol
      .document(postId)
      .snapshots()
      .map { snap -> snap.toPostDoc() }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.GET, "posts/$postId")
        throw e
      }

  fun observeReplies(parentId: String): Flow<List<ArqPostDoc>> =
    postsCol
      .whereEqualTo("parentId", parentId)
      .snapshots()
      .map { snap ->
        snap.documents
          .mapNotNull { it.toPostDoc() }
          .sortedBy { it.createdAt?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "posts?parentId=$parentId")
        throw e
      }

  fun observeSubscriptions(): Flow<List<ArqSubscriptionDoc>> =
    subscriptionsCol
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(ArqSubscriptionDoc::class.java)?.copy(
            createdAt = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getDate("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          )
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$userId/subscriptions")
        throw e
      }

  fun observeNotifications(): Flow<List<ArqNotificationDoc>> =
    notificationsCol
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(ArqNotificationDoc::class.java)?.copy(
            createdAt = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getDate("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          )
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$userId/notifications")
        throw e
      }

  suspend fun checkIsReacted(postId: String): Boolean =
    try {
      postsCol.document(postId).collection("reactions").document(userId).get().await().exists()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      false
    }

  suspend fun checkReactionsBatch(postIds: List<String>): Map<String, Boolean> {
    val result = mutableMapOf<String, Boolean>()
    for (postId in postIds.take(60)) {
      result[postId] = checkIsReacted(postId)
    }
    return result
  }

  suspend fun toggleReaction(post: ArqPost, myDisplayName: String): Result<Boolean> =
    try {
      val postRef = postsCol.document(post.id)
      val reactionRef = postRef.collection("reactions").document(userId)
      val authorProfileRef = publicProfilesCol.document(post.authorUid)

      val nowReacted =
        db.runTransaction { tx ->
          val reactionSnap = tx.get(reactionRef)
          val postSnap = tx.get(postRef)
          if (!postSnap.exists()) return@runTransaction false
          val currentCount = (postSnap.getLong("reactionsCount") ?: 0L).toInt().coerceAtLeast(0)
          val profileSnap = tx.get(authorProfileRef)
          val profileTotal = (profileSnap.getLong("totalReactions") ?: 0L).toInt().coerceAtLeast(0)

          if (reactionSnap.exists()) {
            tx.delete(reactionRef)
            val nextCount = (currentCount - 1).coerceAtLeast(0)
            tx.update(
              postRef,
              mapOf(
                "reactionsCount" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            if (profileSnap.exists() && profileTotal > 0) {
              tx.update(
                authorProfileRef,
                mapOf(
                  "totalReactions" to (profileTotal - 1).coerceAtLeast(0),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
            false
          } else {
            tx.set(
              reactionRef,
              mapOf(
                "userId" to userId,
                "createdAt" to FieldValue.serverTimestamp(),
              ),
            )
            tx.update(
              postRef,
              mapOf(
                "reactionsCount" to (currentCount + 1),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            if (profileSnap.exists()) {
              tx.update(
                authorProfileRef,
                mapOf(
                  "totalReactions" to (profileTotal + 1),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
            true
          }
        }.await()

      if (nowReacted && post.authorUid != userId && !post.authorUid.startsWith("seed_")) {
        sendNotification(
          recipientUid = post.authorUid,
          fromName = myDisplayName,
          type = "reaction",
          postId = post.parentId ?: post.id,
          replyId = if (post.parentId != null) post.id else null,
          content = "أعجب بمنشورك: ${post.subject.ifBlank { post.content }.take(80)}",
        )
      }
      Result.success(nowReacted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}/reactions/$userId")
      Result.failure(e)
    }

  suspend fun createPost(
    myProfile: PublicProfileDoc,
    subject: String,
    content: String,
    media: List<ArqMediaItem> = emptyList(),
    quoted: ArqQuotedPost? = null,
    quotedAuthorUid: String? = null,
  ): Result<String> {
    val cleanSubject = subject.trim().take(MAX_SUBJECT)
    val cleanContent = content.trim().take(MAX_CONTENT)
    if (cleanSubject.isBlank() && cleanContent.isBlank() && media.isEmpty() && quoted == null) {
      return Result.failure(IllegalArgumentException("أدخل نصاً أو عنواناً أو أرفق وسائط"))
    }
    return try {
      if (!myProfileRef.get().await().exists()) {
        ensureAccountInitialized(myProfile.country).getOrThrow()
      }
      val resolvedName =
        myProfile.displayName.takeIf { it.trim().length >= MIN_DISPLAY_NAME }
          ?: buildInitialDisplayName(googleDisplayName, userId)
      val docRef = postsCol.document()
      val postMap =
        buildMap<String, Any> {
          put("authorUid", userId)
          put("authorName", resolvedName.take(MAX_DISPLAY_NAME))
          myProfile.avatarData?.takeIf { it.isNotBlank() && it.length <= 140_000 }?.let {
            put("authorAvatar", it)
          }
          myProfile.country?.takeIf { it.isNotBlank() && it.length <= 6 }?.let {
            put("country", it)
          }
          myProfile.renamedFrom?.takeIf { it.isNotBlank() && it.length <= MAX_DISPLAY_NAME }?.let {
            put("renamedFrom", it)
          }
          put("subject", cleanSubject)
          put("content", cleanContent)
          if (media.isNotEmpty()) {
            put("media", media.take(MAX_MEDIA_ITEMS).map { it.toFirestoreMap() })
          }
          quoted?.let { put("quoted", it.toFirestoreMap()) }
          put("reactionsCount", 0)
          put("repliesCount", 0)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      val batch = db.batch()
      batch.set(docRef, postMap)
      batch.update(
        myProfileRef,
        mapOf(
          "postsCount" to FieldValue.increment(1),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      if (quoted != null && !quotedAuthorUid.isNullOrBlank() && quotedAuthorUid != userId && !quotedAuthorUid.startsWith("seed_")) {
        sendNotification(
          recipientUid = quotedAuthorUid,
          fromName = resolvedName,
          type = "quote",
          postId = docRef.id,
          replyId = null,
          content = "اقتبس منشورك: ${cleanContent.ifBlank { cleanSubject }.take(90)}",
        )
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "posts")
      Result.failure(e)
    }
  }

  suspend fun createReply(
    myProfile: PublicProfileDoc,
    parentPost: ArqPost,
    replyToPost: ArqPost? = null,
    content: String,
    media: List<ArqMediaItem> = emptyList(),
  ): Result<String> {
    val cleanContent = content.trim().take(MAX_CONTENT)
    if (cleanContent.isBlank() && media.isEmpty()) {
      return Result.failure(IllegalArgumentException("أدخل نص الرد أو أرفق وسائط"))
    }
    return try {
      if (!myProfileRef.get().await().exists()) {
        ensureAccountInitialized(myProfile.country).getOrThrow()
      }
      val resolvedName =
        myProfile.displayName.takeIf { it.trim().length >= MIN_DISPLAY_NAME }
          ?: buildInitialDisplayName(googleDisplayName, userId)
      val docRef = postsCol.document()
      val rootId = parentPost.parentId ?: parentPost.id
      val targetReplyId = replyToPost?.id?.takeIf { it != rootId }
      val postMap =
        buildMap<String, Any> {
          put("authorUid", userId)
          put("parentId", rootId)
          targetReplyId?.let { put("replyToId", it) }
          put("authorName", resolvedName.take(MAX_DISPLAY_NAME))
          myProfile.avatarData?.takeIf { it.isNotBlank() && it.length <= 140_000 }?.let {
            put("authorAvatar", it)
          }
          myProfile.country?.takeIf { it.isNotBlank() && it.length <= 6 }?.let {
            put("country", it)
          }
          myProfile.renamedFrom?.takeIf { it.isNotBlank() && it.length <= MAX_DISPLAY_NAME }?.let {
            put("renamedFrom", it)
          }
          put("subject", "")
          put("content", cleanContent)
          if (media.isNotEmpty()) {
            put("media", media.take(MAX_MEDIA_ITEMS).map { it.toFirestoreMap() })
          }
          put("reactionsCount", 0)
          put("repliesCount", 0)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      val batch = db.batch()
      batch.set(docRef, postMap)

      // Only increment repliesCount on live Firestore root posts (seed_* threads aggregate live replies in ViewModel)
      if (!rootId.startsWith("seed_")) {
        val rootDoc = postsCol.document(rootId).get().await()
        if (rootDoc.exists()) {
          batch.update(
            postsCol.document(rootId),
            mapOf(
              "repliesCount" to FieldValue.increment(1),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }

      batch.update(
        myProfileRef,
        mapOf(
          "repliesCount" to FieldValue.increment(1),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      val notifyTargetUid = replyToPost?.authorUid ?: parentPost.authorUid
      if (notifyTargetUid != userId && !notifyTargetUid.startsWith("seed_")) {
        val type = if (replyToPost != null && replyToPost.id != rootId) "reply_to_reply" else "reply_to_post"
        sendNotification(
          recipientUid = notifyTargetUid,
          fromName = resolvedName,
          type = type,
          postId = rootId,
          replyId = docRef.id,
          content = cleanContent.ifBlank { "أرفق وسائط في رد" }.take(MAX_NOTIF_CONTENT),
        )
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "posts")
      Result.failure(e)
    }
  }

  suspend fun editPost(post: ArqPost, newSubject: String, newContent: String): Result<Unit> {
    if (post.authorUid != userId) {
      return Result.failure(IllegalAccessException("لا يمكنك تعديل منشور مستخدم آخر"))
    }
    val cleanSubject = newSubject.trim().take(MAX_SUBJECT)
    val cleanContent = newContent.trim().take(MAX_CONTENT)
    if (cleanSubject.isBlank() && cleanContent.isBlank() && post.media.isEmpty() && post.quoted == null) {
      return Result.failure(IllegalArgumentException("لا يمكن ترك المنشور فارغاً"))
    }
    return try {
      postsCol
        .document(post.id)
        .update(
          mapOf(
            "subject" to cleanSubject,
            "content" to cleanContent,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}")
      Result.failure(e)
    }
  }

  suspend fun deletePost(post: ArqPost): Result<Unit> {
    if (post.authorUid != userId) {
      return Result.failure(IllegalAccessException("لا يمكنك حذف منشور مستخدم آخر"))
    }
    return try {
      db.runTransaction { tx ->
        val postRef = postsCol.document(post.id)
        val postSnap = tx.get(postRef)
        if (!postSnap.exists()) return@runTransaction
        val profileSnap = tx.get(myProfileRef)
        val parentRef = post.parentId?.let { postsCol.document(it) }
        val parentSnap = parentRef?.let { tx.get(it) }

        tx.delete(postRef)
        if (parentRef != null && parentSnap != null && parentSnap.exists()) {
          val curReplies = (parentSnap.getLong("repliesCount") ?: 0L).toInt()
          if (curReplies > 0) {
            tx.update(
              parentRef,
              mapOf(
                "repliesCount" to (curReplies - 1).coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          if (profileSnap.exists()) {
            val myReplies = (profileSnap.getLong("repliesCount") ?: 0L).toInt()
            if (myReplies > 0) {
              tx.update(
                myProfileRef,
                mapOf(
                  "repliesCount" to (myReplies - 1).coerceAtLeast(0),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
          }
        } else if (profileSnap.exists()) {
          val myPosts = (profileSnap.getLong("postsCount") ?: 0L).toInt()
          if (myPosts > 0) {
            tx.update(
              myProfileRef,
              mapOf(
                "postsCount" to (myPosts - 1).coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "posts/${post.id}")
      Result.failure(e)
    }
  }

  suspend fun changeDisplayName(
    currentProfile: PublicProfileDoc,
    newNameRaw: String,
  ): Result<String> {
    val newName = newNameRaw.trim().replace(Regex("""\s+"""), " ")
    if (newName.length !in MIN_DISPLAY_NAME..MAX_DISPLAY_NAME) {
      return Result.failure(IllegalArgumentException("الاسم يجب أن يكون بين حرفين و 30 حرفاً"))
    }
    if (newName == currentProfile.displayName) {
      return Result.failure(IllegalArgumentException("هذا هو اسمك الحالي بالفعل"))
    }
    val daysLeft = ArqTextUtils.daysLeftForRename(currentProfile.lastNameChangeMillis)
    if (daysLeft > 0) {
      return Result.failure(
        IllegalStateException("يمكنك تغيير الاسم مرة كل 30 يوماً (المتبقي: $daysLeft يوم)")
      )
    }
    return try {
      val newKey = ArqTextUtils.sha256Hex(newName)
      val oldKey = ArqTextUtils.sha256Hex(currentProfile.displayName)
      val newKeyRef = usernamesCol.document(newKey)
      val existingClaim = newKeyRef.get().await()
      if (existingClaim.exists() && existingClaim.getString("userId") != userId) {
        return Result.failure(IllegalStateException("هذا الاسم محجوز بالفعل لمستخدم آخر"))
      }

      val nowMillis = System.currentTimeMillis()
      val shouldDeleteOldClaim =
        if (oldKey != newKey) {
          val oldSnap = runCatching { usernamesCol.document(oldKey).get().await() }.getOrNull()
          oldSnap != null && oldSnap.exists() && oldSnap.getString("userId") == userId
        } else {
          false
        }
      val batch = db.batch()
      if (!existingClaim.exists()) {
        batch.set(
          newKeyRef,
          mapOf(
            "userId" to userId,
            "displayName" to newName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      if (shouldDeleteOldClaim) {
        batch.delete(usernamesCol.document(oldKey))
      }
      batch.update(
        myProfileRef,
        mapOf(
          "displayName" to newName,
          "renamedFrom" to currentProfile.displayName.take(MAX_DISPLAY_NAME),
          "lastNameChangeMillis" to nowMillis,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      // Propagate new name to author's existing posts/replies (capped batch)
      val myPosts = postsCol.whereEqualTo("authorUid", userId).limit(100).get().await()
      if (!myPosts.isEmpty) {
        val propagate = db.batch()
        for (doc in myPosts.documents) {
          propagate.update(
            doc.reference,
            mapOf(
              "authorName" to newName,
              "renamedFrom" to currentProfile.displayName.take(MAX_DISPLAY_NAME),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        propagate.commit().await()
      }
      Result.success(newName)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$userId")
      Result.failure(e)
    }
  }

  suspend fun updateAvatar(avatarDataUrl: String): Result<Unit> {
    if (avatarDataUrl.length > 140_000) {
      return Result.failure(IllegalArgumentException("حجم الصورة كبير جداً"))
    }
    return try {
      myProfileRef
        .update(
          mapOf(
            "avatarData" to avatarDataUrl,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      val myPosts = postsCol.whereEqualTo("authorUid", userId).limit(80).get().await()
      if (!myPosts.isEmpty) {
        val batch = db.batch()
        for (doc in myPosts.documents) {
          batch.update(
            doc.reference,
            mapOf(
              "authorAvatar" to avatarDataUrl,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$userId")
      Result.failure(e)
    }
  }

  suspend fun updateCountry(countryCode: String): Result<Unit> =
    try {
      val clean = countryCode.trim().uppercase(Locale.ROOT).take(6)
      if (!myProfileRef.get().await().exists()) {
        ensureAccountInitialized(clean).getOrThrow()
      } else {
        myProfileRef
          .update(
            mapOf(
              "country" to clean,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$userId")
      Result.failure(e)
    }

  suspend fun toggleSubscription(
    targetUid: String,
    targetName: String,
    currentlySubscribed: Boolean,
  ): Result<Boolean> {
    if (targetUid == userId) return Result.success(false)
    return try {
      val ref = subscriptionsCol.document(targetUid)
      if (currentlySubscribed) {
        ref.delete().await()
        Result.success(false)
      } else {
        ref
          .set(
            mapOf(
              "userId" to userId,
              "targetUid" to targetUid,
              "targetName" to targetName.ifBlank { "عضو" }.take(MAX_DISPLAY_NAME),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        Result.success(true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId/subscriptions/$targetUid")
      Result.failure(e)
    }
  }

  suspend fun markNotificationRead(notifId: String): Result<Unit> =
    try {
      notificationsCol
        .document(notifId)
        .update(
          mapOf(
            "isReadFlag" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications/$notifId")
      Result.failure(e)
    }

  suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
    if (unreadIds.isEmpty()) return Result.success(Unit)
    return try {
      val batch = db.batch()
      for (id in unreadIds.take(100)) {
        batch.update(
          notificationsCol.document(id),
          mapOf(
            "isReadFlag" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications")
      Result.failure(e)
    }
  }

  private suspend fun sendNotification(
    recipientUid: String,
    fromName: String,
    type: String,
    postId: String,
    replyId: String?,
    content: String,
  ) {
    if (recipientUid.isBlank() || recipientUid == userId || recipientUid.startsWith("seed_")) return
    runCatching {
      val notifRef = db.collection("users").document(recipientUid).collection("notifications").document()
      val map =
        buildMap<String, Any> {
          put("recipientUid", recipientUid)
          put("fromUid", userId)
          put("fromName", fromName.ifBlank { "عضو" }.take(MAX_DISPLAY_NAME))
          put("type", type)
          put("postId", postId.take(128))
          replyId?.takeIf { it.isNotBlank() }?.let { put("replyId", it.take(128)) }
          put("content", content.take(MAX_NOTIF_CONTENT))
          put("isReadFlag", false)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      notifRef.set(map).await()
    }.onFailure { e ->
      if (e is CancellationException) throw e
      handleFirestoreError(e, OperationType.CREATE, "users/$recipientUid/notifications")
    }
  }

  suspend fun submitReport(
    postId: String,
    reasonCode: String,
    details: String,
  ): Result<Boolean> =
    try {
      val reportRef = db.collection("reports").document()
      val map =
        buildMap<String, Any> {
          put("reporterUid", userId)
          put("postId", postId.take(128))
          put("reason", reasonCode)
          details.trim().takeIf { it.isNotEmpty() }?.let { put("details", it.take(500)) }
          put("createdAt", FieldValue.serverTimestamp())
        }
      reportRef.set(map).await()

      var autoDeleted = false
      if (!postId.startsWith("seed_")) {
        val postRef = postsCol.document(postId)
        val snap = postRef.get().await()
        if (snap.exists()) {
          val current = snap.getLong("reportsCount")?.toInt() ?: 0
          val updatedCount = current + 1
          postRef.update(
            "reportsCount", FieldValue.increment(1),
            "updatedAt", FieldValue.serverTimestamp(),
          ).await()
          if (updatedCount >= 10) {
            runCatching { postRef.delete().await() }.onSuccess { autoDeleted = true }
          }
        }
      }
      Result.success(autoDeleted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "reports")
      Result.failure(e)
    }

  suspend fun submitUserReport(
    targetUid: String,
    targetName: String,
    reasonCode: String,
    details: String,
  ): Result<Unit> =
    try {
      val reportRef = db.collection("reports").document()
      val map =
        buildMap<String, Any> {
          put("reporterUid", userId)
          put("targetUid", targetUid.take(128))
          put("targetName", targetName.take(50))
          put("reason", reasonCode)
          details.trim().takeIf { it.isNotEmpty() }?.let { put("details", it.take(500)) }
          put("createdAt", FieldValue.serverTimestamp())
        }
      reportRef.set(map).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "reports")
      Result.failure(e)
    }

  fun conversationIdFor(otherUid: String): String {
    val cleanSelf = userId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    val cleanOther = otherUid.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    val pair = listOf(cleanSelf, cleanOther).sorted()
    return "${pair[0]}_${pair[1]}".take(120)
  }

  fun observeConversations(): Flow<List<BeryConversationDoc>> =
    db.collection("conversations")
      .whereArrayContains("participants", userId)
      .snapshots()
      .map { snap ->
        snap.documents
          .mapNotNull { doc ->
            doc.toObject(BeryConversationDoc::class.java)?.copy(
              createdAt = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
              updatedAt = doc.getDate("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            )
          }
          .sortedByDescending { it.updatedAt?.time ?: 0L }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "conversations")
        emit(emptyList())
      }

  fun observeMessages(convId: String): Flow<List<BeryDirectMessageDoc>> =
    db.collection("conversations")
      .document(convId)
      .collection("messages")
      .orderBy("createdAt", Query.Direction.ASCENDING)
      .limit(150)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(BeryDirectMessageDoc::class.java)?.copy(
            createdAt = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          )
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "conversations/$convId/messages")
        emit(emptyList())
      }

  suspend fun sendDirectMessage(
    targetUid: String,
    targetName: String,
    myName: String,
    rawText: String,
  ): Result<String> {
    val text = rawText.trim()
    if (text.isEmpty() || targetUid.isBlank() || targetUid == userId) {
      return Result.failure(IllegalArgumentException("أدخل رسالة صحيحة"))
    }
    val convId = conversationIdFor(targetUid)
    val convRef = db.collection("conversations").document(convId)
    val msgRef = convRef.collection("messages").document()
    return try {
      val participants = listOf(userId, targetUid).sorted()
      val names =
        mapOf(
          userId to myName.ifBlank { "عضو" }.take(MAX_DISPLAY_NAME),
          targetUid to targetName.ifBlank { "عضو" }.take(MAX_DISPLAY_NAME),
        )
      // Create or update conversation doc first so messages rule exists(conversations/convId) evaluates true
      val snap = runCatching { convRef.get().await() }.getOrNull()
      if (snap == null || !snap.exists()) {
        convRef
          .set(
            mapOf(
              "participants" to participants,
              "participantNames" to names,
              "lastMessage" to text.take(300),
              "lastSenderUid" to userId,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          .await()
      } else {
        convRef
          .update(
            mapOf(
              "participantNames" to names,
              "lastMessage" to text.take(300),
              "lastSenderUid" to userId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          .await()
      }
      msgRef
        .set(
          mapOf(
            "senderUid" to userId,
            "senderName" to myName.ifBlank { "عضو" }.take(MAX_DISPLAY_NAME),
            "text" to text.take(2000),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()
      Result.success(convId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
      Result.failure(e)
    }
  }

  private fun DocumentSnapshot.toPublicProfile(): PublicProfileDoc? {
    if (!exists()) return null
    return toObject(PublicProfileDoc::class.java)?.copy(
      createdAt = getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = getDate("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }

  private fun DocumentSnapshot.toPostDoc(): ArqPostDoc? {
    if (!exists()) return null
    return toObject(ArqPostDoc::class.java)?.copy(
      createdAt = getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = getDate("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }
}
