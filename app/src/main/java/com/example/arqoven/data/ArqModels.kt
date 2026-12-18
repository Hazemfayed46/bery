package com.example.arqoven.data

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String? = null,
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfileDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val avatarData: String? = null,
  val country: String? = null,
  val renamedFrom: String? = null,
  val lastNameChangeMillis: Long = 0L,
  val postsCount: Int = 0,
  val repliesCount: Int = 0,
  val totalReactions: Int = 0,
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class UsernameClaimDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class ArqMediaItem(
  val type: String = "image", // "image" | "audio"
  val url: String = "",
  val name: String = "",
  val durationSec: Int = 0,
  val aspectRatio: Float = 0f,
) {
  fun toFirestoreMap(): Map<String, Any> =
    mapOf(
      "type" to type,
      "url" to url,
      "name" to name.take(120),
      "durationSec" to durationSec.coerceAtLeast(0),
      "aspectRatio" to aspectRatio,
    )
}

@Keep
@IgnoreExtraProperties
data class ArqQuotedPost(
  val postId: String = "",
  val authorName: String = "",
  val subject: String = "",
  val excerpt: String = "",
) {
  fun toFirestoreMap(): Map<String, Any> =
    mapOf(
      "postId" to postId.take(128),
      "authorName" to authorName.take(30),
      "subject" to subject.take(120),
      "excerpt" to excerpt.take(280),
    )
}

@Keep
@IgnoreExtraProperties
data class ArqPostDoc(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val parentId: String? = null,
  val replyToId: String? = null,
  val authorName: String = "",
  val authorAvatar: String? = null,
  val country: String? = null,
  val renamedFrom: String? = null,
  val subject: String = "",
  val content: String = "",
  val media: List<ArqMediaItem> = emptyList(),
  val quoted: ArqQuotedPost? = null,
  val reactionsCount: Int = 0,
  val repliesCount: Int = 0,
  val reportsCount: Int = 0,
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class ArqReactionDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  @ServerTimestamp val createdAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class ArqSubscriptionDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val targetUid: String = "",
  val targetName: String = "",
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class ArqBlockedUserDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val blockedUid: String = "",
  val blockedName: String = "",
  @ServerTimestamp val createdAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class ArqNotificationDoc(
  @DocumentId val id: String = "",
  val recipientUid: String = "",
  val fromUid: String = "",
  val fromName: String = "",
  val type: String = "reply_to_post", // "reply_to_post" | "reply_to_reply" | "reaction" | "quote"
  val postId: String = "",
  val replyId: String? = null,
  val content: String = "",
  val isReadFlag: Boolean = false,
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class BeryConversationDoc(
  @DocumentId val id: String = "",
  val participants: List<String> = emptyList(),
  val participantNames: Map<String, String> = emptyMap(),
  val lastMessage: String = "",
  val lastSenderUid: String = "",
  @ServerTimestamp val createdAt: Date? = null,
  @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class BeryDirectMessageDoc(
  @DocumentId val id: String = "",
  val senderUid: String = "",
  val senderName: String = "",
  val text: String = "",
  @ServerTimestamp val createdAt: Date? = null,
)

data class ArqPost(
  val id: String,
  val authorUid: String,
  val parentId: String?,
  val replyToId: String?,
  val authorName: String,
  val authorAvatar: String?,
  val country: String?,
  val renamedFrom: String?,
  val subject: String,
  val content: String,
  val media: List<ArqMediaItem>,
  val quoted: ArqQuotedPost?,
  val reactionsCount: Int,
  val repliesCount: Int,
  val reportsCount: Int = 0,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val shortId: String = id.take(6).uppercase(),
  val isReactedByMe: Boolean = false,
  val isBookmarked: Boolean = false,
  val isTopAuthor: Boolean = false,
  val isSubscribed: Boolean = false,
  val isSeedPost: Boolean = false,
  val previewReplies: List<ArqPost> = emptyList(),
  val layout: String = "stack",
  val size: String = "m",
)

enum class ArqFeedSort(val label: String) {
  RANKED("لك"),
  FRIENDS_CIRCLE("المؤيدون والدائرة"),
  RANDOM("عشوائي"),
  TRENDING("الأكثر اشتعالاً"),
  NEWEST("الأحدث"),
  SAVED("المحفوظات"),
}

enum class ArqSearchType(val label: String) {
  ALL("الكل"),
  POSTS("منشورات"),
  REPLIES("ردود"),
}

enum class ArqSearchField(val label: String) {
  ALL("شامل"),
  NAME("الاسم"),
  SUBJECT("العنوان"),
  CONTENT("المحتوى"),
}

enum class ArqSearchOrder(val label: String) {
  RELEVANCE("الأقرب"),
  NEWEST("الأحدث"),
  POPULAR("الأكثر اشتعالاً"),
}

data class ArqSearchFilters(
  val query: String = "",
  val type: ArqSearchType = ArqSearchType.ALL,
  val field: ArqSearchField = ArqSearchField.ALL,
  val order: ArqSearchOrder = ArqSearchOrder.RELEVANCE,
  val hasMediaOnly: Boolean = false,
  val minReactions: Int = 0,
  val fromMillis: Long = 0L,
  val toMillis: Long = 0L,
  val country: String? = null,
)

enum class BeryReportReason(val code: String, val label: String) {
  SPAM("spam", "محتوى مزعج أو إعلان متكرر"),
  HARASSMENT("harassment", "مضايقة أو إساءة"),
  MISINFORMATION("misinformation", "معلومات مضللة"),
  INAPPROPRIATE("inappropriate", "محتوى غير لائق"),
  OTHER("other", "سبب آخر"),
}

data class ArqCountryOption(
  val code: String,
  val nameAr: String,
)

val ARQ_COUNTRY_OPTIONS: List<ArqCountryOption> =
  listOf(
    ArqCountryOption("ALL", "عالمي • Global"),
    ArqCountryOption("EG", "مصر • Egypt"),
    ArqCountryOption("SA", "السعودية • Saudi"),
    ArqCountryOption("AE", "الإمارات • UAE"),
    ArqCountryOption("MA", "المغرب • Morocco"),
    ArqCountryOption("US", "أمريكا • USA"),
    ArqCountryOption("GB", "بريطانيا • UK"),
    ArqCountryOption("DE", "ألمانيا • Germany"),
    ArqCountryOption("FR", "فرنسا • France"),
    ArqCountryOption("JP", "اليابان • Japan"),
    ArqCountryOption("KR", "كوريا • Korea"),
    ArqCountryOption("BR", "البرازيل • Brazil"),
    ArqCountryOption("TR", "تركيا • Turkey"),
    ArqCountryOption("IN", "الهند • India"),
    ArqCountryOption("CA", "كندا • Canada"),
    ArqCountryOption("ES", "إسبانيا • Spain"),
  )

sealed interface ArqActionState {
  data object Idle : ArqActionState
  data object Working : ArqActionState
  data class Success(val message: String) : ArqActionState
  data class Error(val message: String) : ArqActionState
}
