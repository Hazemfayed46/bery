package com.example.arqoven.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.arqoven.util.ArqTextUtils
import java.security.SecureRandom
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.beryDeviceDataStore by preferencesDataStore(name = "bery_device_accounts_v2")

data class BeryDeviceAccount(
  val accountId: String,
  val username: String,          // unique @handle
  val fullName: String,          // free display name (duplicates allowed)
  val phone: String? = null,     // optional
  val email: String? = null,     // optional
  val country: String? = null,
  val avatarData: String? = null,
  val transferCode: String,      // random code for device transfer
  val requireConfirmOnTransfer: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class BeryPendingTransferRequest(
  val codeEntered: String,
  val targetDeviceName: String,
  val requestedAtMillis: Long = System.currentTimeMillis(),
)

data class BeryLocalMessage(
  val id: String,
  val conversationId: String,
  val senderId: String,
  val senderName: String,
  val targetId: String,
  val targetName: String,
  val text: String,
  val createdAtMillis: Long,
)

data class BeryLocalNotif(
  val id: String,
  val fromUid: String,
  val fromName: String,
  val type: String, // "message", "reply", "reaction", "endorsed_post"
  val postId: String,
  val replyId: String? = null,
  val content: String,
  val isRead: Boolean = false,
  val createdAtMillis: Long,
)

data class BeryDeviceVault(
  val activeAccountId: String? = null,
  val accounts: List<BeryDeviceAccount> = emptyList(),
  val endorsedUids: Set<String> = emptySet(),
  val bookmarkedIds: Set<String> = emptySet(),
  val blockedUids: Set<String> = emptySet(),
  val reactedPostIds: Set<String> = emptySet(),
  val reportCountsByPost: Map<String, Int> = emptyMap(),
  val interactionScoresByAuthor: Map<String, Int> = emptyMap(),
  val watchSecondsByAuthor: Map<String, Long> = emptyMap(),
  val localPosts: List<ArqPost> = emptyList(),
  val localMessages: List<BeryLocalMessage> = emptyList(),
  val localNotifications: List<BeryLocalNotif> = emptyList(),
  val promoSeen: Boolean = false,
) {
  val activeAccount: BeryDeviceAccount?
    get() = accounts.firstOrNull { it.accountId == activeAccountId } ?: accounts.firstOrNull()
}

/**
 * Persistent device-bound account & local community vault.
 * Uses Settings.Secure.ANDROID_ID (survives reinstalls on modern Android) hashed with SHA-256,
 * supports unique @username + free fullName + optional phone/gmail, random transfer codes
 * with confirmation on the owning device, and instant switching between saved accounts.
 */
class BeryDeviceAccountStore(private val context: Context) {

  private object Keys {
    val VAULT_JSON = stringPreferencesKey("vault_json_v1")
  }

  @SuppressLint("HardwareIds")
  fun stableDeviceId(): String {
    val raw =
      runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
      }.getOrNull().orEmpty().ifBlank { "bery_fallback_device" }
    return "dev_" + ArqTextUtils.sha256Hex("bery_arqoven_$raw").take(18)
  }

  fun generateTransferCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val sr = SecureRandom()
    fun block(len: Int) = buildString { repeat(len) { append(alphabet[sr.nextInt(alphabet.length)]) } }
    return "BRY-${block(4)}-${block(4)}"
  }

  val vaultFlow: Flow<BeryDeviceVault> =
    context.beryDeviceDataStore.data.map { prefs ->
      decodeVault(prefs[Keys.VAULT_JSON])
    }

  suspend fun readVault(): BeryDeviceVault = vaultFlow.first()

  suspend fun createOrRegisterAccount(
    fullName: String,
    username: String,
    phone: String?,
    email: String?,
    country: String?,
    existingExternalUsernames: Set<String> = emptySet(),
  ): Result<BeryDeviceAccount> {
    val cleanFull = fullName.trim().replace(Regex("""\s+"""), " ")
    val cleanUser = username.trim().removePrefix("@").lowercase(Locale.ROOT)
    if (cleanFull.length < 2) {
      return Result.failure(IllegalArgumentException("يرجى كتابة الاسم الكامل (حرفين على الأقل)"))
    }
    if (!cleanUser.matches(Regex("""^[a-z0-9_.]{3,20}$"""))) {
      return Result.failure(
        IllegalArgumentException("اسم المستخدم (@username) يجب أن يكون 3 إلى 20 حرفاً إنجليزياً أو أرقاماً بدون مسافات"),
      )
    }

    val vault = readVault()
    if (vault.accounts.isNotEmpty()) {
      return Result.failure(
        IllegalStateException("هذا الجهاز يمتلك حساباً دائماً بالفعل ولا يمكن إنشاء حساب جديد أو استبداله"),
      )
    }
    val taken =
      (vault.accounts.map { it.username.lowercase(Locale.ROOT) } + existingExternalUsernames.map { it.lowercase(Locale.ROOT) }).toSet()
    if (cleanUser in taken) {
      return Result.failure(IllegalArgumentException("اسم المستخدم @$cleanUser محجوز بالفعل، اختر اسماً آخر"))
    }

    val accountId =
      if (vault.accounts.isEmpty()) stableDeviceId()
      else "dev_" + ArqTextUtils.sha256Hex("${stableDeviceId()}_${cleanUser}_${System.currentTimeMillis()}").take(18)

    val account =
      BeryDeviceAccount(
        accountId = accountId,
        username = cleanUser,
        fullName = cleanFull.take(40),
        phone = phone?.trim()?.takeIf { it.isNotBlank() }?.take(24),
        email = email?.trim()?.takeIf { it.isNotBlank() }?.take(120),
        country = country?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 }
          ?: Locale.getDefault().country.trim().uppercase(Locale.ROOT).takeIf { it.length == 2 },
        transferCode = generateTransferCode(),
        requireConfirmOnTransfer = true,
      )

    updateVault { cur ->
      cur.copy(
        activeAccountId = account.accountId,
        accounts = cur.accounts + account,
      )
    }
    return Result.success(account)
  }

  suspend fun switchActiveAccount(accountId: String) {
    updateVault { cur ->
      if (cur.accounts.any { it.accountId == accountId }) cur.copy(activeAccountId = accountId)
      else cur
    }
  }

  suspend fun regenerateTransferCode(accountId: String): String {
    val newCode = generateTransferCode()
    updateVault { cur ->
      cur.copy(
        accounts = cur.accounts.map { if (it.accountId == accountId) it.copy(transferCode = newCode) else it },
      )
    }
    return newCode
  }

  suspend fun setRequireConfirmOnTransfer(accountId: String, required: Boolean) {
    updateVault { cur ->
      cur.copy(
        accounts =
          cur.accounts.map {
            if (it.accountId == accountId) it.copy(requireConfirmOnTransfer = required) else it
          },
      )
    }
  }

  suspend fun linkAccountByTransferCode(
    rawCode: String,
    confirmedByOwnerDevice: Boolean,
  ): Result<BeryDeviceAccount> {
    val clean = rawCode.trim().uppercase(Locale.ROOT)
    if (!clean.matches(Regex("""^BRY-[A-Z0-9]{4}-[A-Z0-9]{4}$"""))) {
      return Result.failure(IllegalArgumentException("صيغة الرمز غير صحيحة. يجب أن تكون مثل BRY-ABCD-1234"))
    }
    val vault = readVault()
    val existing = vault.accounts.firstOrNull { it.transferCode.equals(clean, ignoreCase = true) }
    if (existing != null) {
      if (existing.requireConfirmOnTransfer && !confirmedByOwnerDevice) {
        return Result.failure(IllegalStateException("CONFIRM_REQUIRED"))
      }
      updateVault { it.copy(activeAccountId = existing.accountId) }
      return Result.success(existing)
    }
    if (!confirmedByOwnerDevice) {
      return Result.failure(IllegalStateException("CONFIRM_REQUIRED"))
    }
    // Create a linked/restored local session profile associated with that transfer code
    val shortHash = ArqTextUtils.sha256Hex(clean).take(6).lowercase(Locale.ROOT)
    val linked =
      BeryDeviceAccount(
        accountId = "linked_$shortHash",
        username = "linked_$shortHash",
        fullName = "حساب منقول ($shortHash)",
        country = Locale.getDefault().country.trim().uppercase(Locale.ROOT).takeIf { it.length == 2 },
        transferCode = clean,
        requireConfirmOnTransfer = true,
      )
    updateVault { cur ->
      cur.copy(
        activeAccountId = linked.accountId,
        accounts = cur.accounts + linked,
      )
    }
    return Result.success(linked)
  }

  suspend fun updateActiveProfile(
    fullName: String? = null,
    phone: String? = null,
    email: String? = null,
    country: String? = null,
    avatarData: String? = null,
  ) {
    updateVault { cur ->
      val activeId = cur.activeAccount?.accountId ?: return@updateVault cur
      cur.copy(
        accounts =
          cur.accounts.map { acc ->
            if (acc.accountId != activeId) acc
            else {
              acc.copy(
                fullName = fullName?.trim()?.takeIf { it.length >= 2 }?.take(40) ?: acc.fullName,
                phone = phone?.trim()?.takeIf { it.isNotBlank() }?.take(24) ?: acc.phone,
                email = email?.trim()?.takeIf { it.isNotBlank() }?.take(120) ?: acc.email,
                country = country?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 } ?: acc.country,
                avatarData = avatarData ?: acc.avatarData,
              )
            }
          },
      )
    }
  }

  suspend fun toggleEndorse(targetUid: String): Boolean {
    var nowEndorsed = false
    updateVault { cur ->
      val set = cur.endorsedUids.toMutableSet()
      if (!set.add(targetUid)) set.remove(targetUid) else nowEndorsed = true
      val inter = cur.interactionScoresByAuthor.toMutableMap()
      if (nowEndorsed) inter[targetUid] = (inter[targetUid] ?: 0) + 3
      cur.copy(endorsedUids = set, interactionScoresByAuthor = inter)
    }
    return nowEndorsed
  }

  suspend fun toggleBookmark(postId: String): Boolean {
    var nowSaved = false
    updateVault { cur ->
      val set = cur.bookmarkedIds.toMutableSet()
      if (!set.add(postId)) set.remove(postId) else nowSaved = true
      cur.copy(bookmarkedIds = set)
    }
    return nowSaved
  }

  suspend fun toggleBlock(targetUid: String): Boolean {
    var nowBlocked = false
    updateVault { cur ->
      val set = cur.blockedUids.toMutableSet()
      if (!set.add(targetUid)) set.remove(targetUid) else nowBlocked = true
      cur.copy(blockedUids = set)
    }
    return nowBlocked
  }

  suspend fun toggleReaction(post: ArqPost): Boolean {
    var nowReacted = false
    updateVault { cur ->
      val set = cur.reactedPostIds.toMutableSet()
      if (!set.add(post.id)) set.remove(post.id) else nowReacted = true
      val inter = cur.interactionScoresByAuthor.toMutableMap()
      if (nowReacted) inter[post.authorUid] = (inter[post.authorUid] ?: 0) + 2
      cur.copy(reactedPostIds = set, interactionScoresByAuthor = inter)
    }
    return nowReacted
  }

  suspend fun addWatchSeconds(authorUid: String, seconds: Long) {
    if (authorUid.isBlank() || seconds <= 0L) return
    updateVault { cur ->
      val map = cur.watchSecondsByAuthor.toMutableMap()
      map[authorUid] = ((map[authorUid] ?: 0L) + seconds).coerceAtMost(36_000L)
      cur.copy(watchSecondsByAuthor = map)
    }
  }

  suspend fun reportPost(postId: String): Boolean {
    var autoDeleted = false
    updateVault { cur ->
      val map = cur.reportCountsByPost.toMutableMap()
      val next = (map[postId] ?: 0) + 1
      map[postId] = next
      if (next >= 10) autoDeleted = true
      val posts = if (autoDeleted) cur.localPosts.filterNot { it.id == postId } else cur.localPosts
      cur.copy(reportCountsByPost = map, localPosts = posts)
    }
    return autoDeleted
  }

  suspend fun addLocalPost(post: ArqPost) {
    updateVault { cur ->
      val inter = cur.interactionScoresByAuthor.toMutableMap()
      if (post.parentId != null) {
        val parentAuthor = cur.localPosts.firstOrNull { it.id == post.parentId }?.authorUid
        if (!parentAuthor.isNullOrBlank()) {
          inter[parentAuthor] = (inter[parentAuthor] ?: 0) + 3
        }
      }
      cur.copy(
        localPosts = listOf(post) + cur.localPosts,
        interactionScoresByAuthor = inter,
      )
    }
  }

  suspend fun editLocalPost(postId: String, subject: String, content: String) {
    updateVault { cur ->
      cur.copy(
        localPosts =
          cur.localPosts.map { p ->
            if (p.id == postId) p.copy(subject = subject, content = content, updatedAtMillis = System.currentTimeMillis())
            else p
          },
      )
    }
  }

  suspend fun deleteLocalPost(postId: String) {
    updateVault { cur ->
      cur.copy(localPosts = cur.localPosts.filterNot { it.id == postId || it.parentId == postId })
    }
  }

  suspend fun sendLocalMessage(targetUid: String, targetName: String, text: String): BeryLocalMessage? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    val curVault = readVault()
    val me = curVault.activeAccount ?: return null
    val convId = listOf(me.accountId, targetUid).sorted().joinToString("_")
    val now = System.currentTimeMillis()
    val msg =
      BeryLocalMessage(
        id = "msg_${now}_${(100..999).random()}",
        conversationId = convId,
        senderId = me.accountId,
        senderName = me.fullName,
        targetId = targetUid,
        targetName = targetName,
        text = clean.take(2000),
        createdAtMillis = now,
      )
    val notif =
      BeryLocalNotif(
        id = "notif_msg_$now",
        fromUid = me.accountId,
        fromName = targetName,
        type = "message",
        postId = "",
        content = "أرسلت رسالة إلى $targetName: ${clean.take(120)}",
        isRead = true,
        createdAtMillis = now,
      )
    updateVault { cur ->
      val inter = cur.interactionScoresByAuthor.toMutableMap()
      inter[targetUid] = (inter[targetUid] ?: 0) + 4
      cur.copy(
        localMessages = cur.localMessages + msg,
        localNotifications = (listOf(notif) + cur.localNotifications).take(120),
        interactionScoresByAuthor = inter,
      )
    }
    return msg
  }

  suspend fun markAllNotificationsRead() {
    updateVault { cur ->
      cur.copy(localNotifications = cur.localNotifications.map { it.copy(isRead = true) })
    }
  }

  suspend fun markNotificationRead(notifId: String) {
    updateVault { cur ->
      cur.copy(localNotifications = cur.localNotifications.map { if (it.id == notifId) it.copy(isRead = true) else it })
    }
  }

  suspend fun setPromoSeen(seen: Boolean) {
    updateVault { it.copy(promoSeen = seen) }
  }

  private suspend fun updateVault(transform: (BeryDeviceVault) -> BeryDeviceVault) {
    context.beryDeviceDataStore.edit { prefs ->
      val current = decodeVault(prefs[Keys.VAULT_JSON])
      prefs[Keys.VAULT_JSON] = encodeVault(transform(current))
    }
  }

  private fun encodeVault(v: BeryDeviceVault): String {
    val root = JSONObject()
    if (v.activeAccountId != null) root.put("activeAccountId", v.activeAccountId)
    root.put("promoSeen", v.promoSeen)

    root.put(
      "accounts",
      JSONArray().apply {
        v.accounts.forEach { a ->
          put(
            JSONObject().apply {
              put("accountId", a.accountId)
              put("username", a.username)
              put("fullName", a.fullName)
              if (!a.phone.isNullOrBlank()) put("phone", a.phone)
              if (!a.email.isNullOrBlank()) put("email", a.email)
              if (!a.country.isNullOrBlank()) put("country", a.country)
              if (!a.avatarData.isNullOrBlank()) put("avatarData", a.avatarData)
              put("transferCode", a.transferCode)
              put("requireConfirm", a.requireConfirmOnTransfer)
              put("createdAt", a.createdAtMillis)
            },
          )
        }
      },
    )

    root.put("endorsed", JSONArray(v.endorsedUids.toList()))
    root.put("bookmarks", JSONArray(v.bookmarkedIds.toList()))
    root.put("blocked", JSONArray(v.blockedUids.toList()))
    root.put("reacted", JSONArray(v.reactedPostIds.toList()))

    root.put("reports", JSONObject().apply { v.reportCountsByPost.forEach { (k, c) -> put(k, c) } })
    root.put("interactions", JSONObject().apply { v.interactionScoresByAuthor.forEach { (k, c) -> put(k, c) } })
    root.put("watchSec", JSONObject().apply { v.watchSecondsByAuthor.forEach { (k, c) -> put(k, c) } })

    root.put(
      "posts",
      JSONArray().apply {
        v.localPosts.take(200).forEach { p ->
          put(
            JSONObject().apply {
              put("id", p.id)
              put("authorUid", p.authorUid)
              if (p.parentId != null) put("parentId", p.parentId)
              if (p.replyToId != null) put("replyToId", p.replyToId)
              put("authorName", p.authorName)
              if (p.authorAvatar != null) put("authorAvatar", p.authorAvatar)
              if (p.country != null) put("country", p.country)
              put("subject", p.subject)
              put("content", p.content)
              put("reactionsCount", p.reactionsCount)
              put("repliesCount", p.repliesCount)
              put("createdAt", p.createdAtMillis)
              put("updatedAt", p.updatedAtMillis)
              put("media", JSONArray().apply {
                p.media.forEach { m ->
                  put(
                    JSONObject().apply {
                      put("type", m.type)
                      put("url", m.url)
                      if (m.name != null) put("name", m.name)
                      put("durationSec", m.durationSec)
                      if (m.aspectRatio != null) put("aspectRatio", m.aspectRatio.toDouble())
                    },
                  )
                }
              })
              if (p.quoted != null) {
                put(
                  "quoted",
                  JSONObject().apply {
                    put("postId", p.quoted.postId)
                    put("authorName", p.quoted.authorName)
                    put("subject", p.quoted.subject)
                    put("excerpt", p.quoted.excerpt)
                  },
                )
              }
            },
          )
        }
      },
    )

    root.put(
      "messages",
      JSONArray().apply {
        v.localMessages.takeLast(250).forEach { m ->
          put(
            JSONObject().apply {
              put("id", m.id)
              put("convId", m.conversationId)
              put("senderId", m.senderId)
              put("senderName", m.senderName)
              put("targetId", m.targetId)
              put("targetName", m.targetName)
              put("text", m.text)
              put("ts", m.createdAtMillis)
            },
          )
        }
      },
    )

    root.put(
      "notifs",
      JSONArray().apply {
        v.localNotifications.take(120).forEach { n ->
          put(
            JSONObject().apply {
              put("id", n.id)
              put("fromUid", n.fromUid)
              put("fromName", n.fromName)
              put("type", n.type)
              put("postId", n.postId)
              if (n.replyId != null) put("replyId", n.replyId)
              put("content", n.content)
              put("isRead", n.isRead)
              put("ts", n.createdAtMillis)
            },
          )
        }
      },
    )

    return root.toString()
  }

  private fun decodeVault(raw: String?): BeryDeviceVault {
    if (raw.isNullOrBlank()) return BeryDeviceVault()
    return runCatching {
      val root = JSONObject(raw)
      val accounts = mutableListOf<BeryDeviceAccount>()
      val accArr = root.optJSONArray("accounts") ?: JSONArray()
      for (i in 0 until accArr.length()) {
        val o = accArr.getJSONObject(i)
        accounts.add(
          BeryDeviceAccount(
            accountId = o.getString("accountId"),
            username = o.getString("username"),
            fullName = o.getString("fullName"),
            phone = o.optString("phone").takeIf { it.isNotBlank() },
            email = o.optString("email").takeIf { it.isNotBlank() },
            country = o.optString("country").takeIf { it.isNotBlank() },
            avatarData = o.optString("avatarData").takeIf { it.isNotBlank() },
            transferCode = o.getString("transferCode"),
            requireConfirmOnTransfer = o.optBoolean("requireConfirm", true),
            createdAtMillis = o.optLong("createdAt", System.currentTimeMillis()),
          ),
        )
      }

      fun readStringSet(key: String): Set<String> {
        val arr = root.optJSONArray(key) ?: return emptySet()
        return buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
      }

      val reports = mutableMapOf<String, Int>()
      root.optJSONObject("reports")?.let { obj ->
        obj.keys().forEach { k -> reports[k] = obj.optInt(k, 0) }
      }
      val interactions = mutableMapOf<String, Int>()
      root.optJSONObject("interactions")?.let { obj ->
        obj.keys().forEach { k -> interactions[k] = obj.optInt(k, 0) }
      }
      val watchSec = mutableMapOf<String, Long>()
      root.optJSONObject("watchSec")?.let { obj ->
        obj.keys().forEach { k -> watchSec[k] = obj.optLong(k, 0L) }
      }

      val posts = mutableListOf<ArqPost>()
      val postsArr = root.optJSONArray("posts") ?: JSONArray()
      for (i in 0 until postsArr.length()) {
        val o = postsArr.getJSONObject(i)
        val mediaItems = mutableListOf<ArqMediaItem>()
        val mArr = o.optJSONArray("media") ?: JSONArray()
        for (j in 0 until mArr.length()) {
          val mo = mArr.getJSONObject(j)
          val ratio = if (mo.has("aspectRatio") && !mo.isNull("aspectRatio")) mo.optDouble("aspectRatio", 0.0).toFloat() else 0f
          mediaItems.add(
            ArqMediaItem(
              type = mo.optString("type", "image"),
              url = mo.optString("url", ""),
              name = mo.optString("name", ""),
              durationSec = mo.optInt("durationSec", 0),
              aspectRatio = ratio,
            ),
          )
        }
        val quoted =
          o.optJSONObject("quoted")?.let { qo ->
            ArqQuotedPost(
              postId = qo.optString("postId"),
              authorName = qo.optString("authorName"),
              subject = qo.optString("subject"),
              excerpt = qo.optString("excerpt"),
            )
          }
        posts.add(
          ArqPost(
            id = o.getString("id"),
            authorUid = o.getString("authorUid"),
            parentId = o.optString("parentId").takeIf { it.isNotBlank() },
            replyToId = o.optString("replyToId").takeIf { it.isNotBlank() },
            authorName = o.optString("authorName", "عضو"),
            authorAvatar = o.optString("authorAvatar").takeIf { it.isNotBlank() },
            country = o.optString("country").takeIf { it.isNotBlank() },
            renamedFrom = o.optString("renamedFrom").takeIf { it.isNotBlank() },
            subject = o.optString("subject", ""),
            content = o.optString("content", ""),
            media = mediaItems,
            quoted = quoted,
            reactionsCount = o.optInt("reactionsCount", 0),
            repliesCount = o.optInt("repliesCount", 0),
            createdAtMillis = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAtMillis = o.optLong("updatedAt", System.currentTimeMillis()),
          ),
        )
      }

      val msgs = mutableListOf<BeryLocalMessage>()
      val msgArr = root.optJSONArray("messages") ?: JSONArray()
      for (i in 0 until msgArr.length()) {
        val o = msgArr.getJSONObject(i)
        msgs.add(
          BeryLocalMessage(
            id = o.getString("id"),
            conversationId = o.getString("convId"),
            senderId = o.getString("senderId"),
            senderName = o.getString("senderName"),
            targetId = o.getString("targetId"),
            targetName = o.getString("targetName"),
            text = o.getString("text"),
            createdAtMillis = o.optLong("ts", System.currentTimeMillis()),
          ),
        )
      }

      val notifs = mutableListOf<BeryLocalNotif>()
      val nArr = root.optJSONArray("notifs") ?: JSONArray()
      for (i in 0 until nArr.length()) {
        val o = nArr.getJSONObject(i)
        notifs.add(
          BeryLocalNotif(
            id = o.getString("id"),
            fromUid = o.getString("fromUid"),
            fromName = o.getString("fromName"),
            type = o.getString("type"),
            postId = o.optString("postId", ""),
            replyId = o.optString("replyId").takeIf { it.isNotBlank() },
            content = o.optString("content", ""),
            isRead = o.optBoolean("isRead", false),
            createdAtMillis = o.optLong("ts", System.currentTimeMillis()),
          ),
        )
      }

      BeryDeviceVault(
        activeAccountId = root.optString("activeAccountId").takeIf { it.isNotBlank() },
        accounts = accounts,
        endorsedUids = readStringSet("endorsed"),
        bookmarkedIds = readStringSet("bookmarks"),
        blockedUids = readStringSet("blocked"),
        reactedPostIds = readStringSet("reacted"),
        reportCountsByPost = reports,
        interactionScoresByAuthor = interactions,
        watchSecondsByAuthor = watchSec,
        localPosts = posts,
        localMessages = msgs,
        localNotifications = notifs,
        promoSeen = root.optBoolean("promoSeen", false),
      )
    }.getOrDefault(BeryDeviceVault())
  }
}
