package com.example.arqoven.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.R
import com.example.arqoven.data.ArqRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BeryNotificationReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val appContext = context.applicationContext
    val pendingResult = goAsync()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    scope.launch {
      try {
        when (action) {
          BeryNotificationHelper.ACTION_NEXT -> {
            BeryLiveDeckStore.moveNext()
            BeryNotificationHelper.showOrUpdateQuickDeck(appContext)
          }
          BeryNotificationHelper.ACTION_PREV -> {
            BeryLiveDeckStore.movePrev()
            BeryNotificationHelper.showOrUpdateQuickDeck(appContext)
          }
          BeryNotificationHelper.ACTION_REFRESH -> {
            BeryLiveDeckStore.triggerRefresh()
            BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تم تحديث المنشورات")
          }
          BeryNotificationHelper.ACTION_NEXT_FRIEND -> {
            BeryLiveDeckStore.moveNextFriend()
            BeryNotificationHelper.showOrUpdateQuickDeck(appContext)
          }
          BeryNotificationHelper.ACTION_SEND_DM -> {
            val dmText =
              RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(BeryNotificationHelper.KEY_DM_TEXT)
                ?.toString()
                ?.trim()
            val targetUid = intent.getStringExtra(BeryNotificationHelper.EXTRA_TARGET_UID)
              ?: BeryLiveDeckStore.currentFriend()?.uid
            val targetName = intent.getStringExtra(BeryNotificationHelper.EXTRA_TARGET_NAME)
              ?: BeryLiveDeckStore.currentFriend()?.name
              ?: "صديق"
            val user = Firebase.auth.currentUser
            val myName = BeryLiveDeckStore.myProfile.value?.displayName ?: user?.displayName ?: "عضو"
            if (!dmText.isNullOrBlank() && !targetUid.isNullOrBlank() && user != null) {
              val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
              val repo = ArqRepository(db, user.uid, user.email, user.displayName)
              repo.sendDirectMessage(targetUid, targetName, myName, dmText)
                .onSuccess {
                  BeryLiveDeckStore.appendFriendLastMessageLocally(targetUid, dmText)
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تم إرسال رسالتك إلى $targetName")
                }
                .onFailure {
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تعذر إرسال الرسالة")
                }
            }
          }
          BeryNotificationHelper.ACTION_LIKE -> {
            val postId = intent.getStringExtra(BeryNotificationHelper.EXTRA_POST_ID)
            val post = postId?.let { id -> BeryLiveDeckStore.posts.value.firstOrNull { it.id == id } }
              ?: BeryLiveDeckStore.currentPost()
            val user = Firebase.auth.currentUser
            if (post != null && user != null) {
              val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
              val repo = ArqRepository(db, user.uid, user.email, user.displayName)
              val myName = BeryLiveDeckStore.myProfile.value?.displayName ?: user.displayName ?: "عضو"
              repo.toggleReaction(post, myName).onSuccess { nowReacted ->
                BeryLiveDeckStore.markReactionLocally(post.id, nowReacted)
                BeryNotificationHelper.showOrUpdateQuickDeck(
                  appContext,
                  if (nowReacted) "تم الإشعال" else "تم إلغاء الإشعال",
                )
              }
            }
          }
          BeryNotificationHelper.ACTION_COMMENT -> {
            val remoteText =
              RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(BeryNotificationHelper.KEY_COMMENT_TEXT)
                ?.toString()
                ?.trim()
            val postId = intent.getStringExtra(BeryNotificationHelper.EXTRA_POST_ID)
            val post = postId?.let { id -> BeryLiveDeckStore.posts.value.firstOrNull { it.id == id } }
              ?: BeryLiveDeckStore.currentPost()
            val user = Firebase.auth.currentUser
            val profile = BeryLiveDeckStore.myProfile.value
            if (!remoteText.isNullOrBlank() && post != null && user != null && profile != null) {
              val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
              val repo = ArqRepository(db, user.uid, user.email, user.displayName)
              repo.createReply(profile, post, null, remoteText, emptyList())
                .onSuccess {
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تم نشر تعليقك")
                }
                .onFailure {
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تعذر إرسال التعليق")
                }
            }
          }
          BeryNotificationHelper.ACTION_NEW_POST -> {
            val remoteText =
              RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(BeryNotificationHelper.KEY_NEW_POST_TEXT)
                ?.toString()
                ?.trim()
            val user = Firebase.auth.currentUser
            val profile = BeryLiveDeckStore.myProfile.value
            if (!remoteText.isNullOrBlank() && user != null && profile != null) {
              val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
              val repo = ArqRepository(db, user.uid, user.email, user.displayName)
              repo.createPost(profile, "", remoteText, emptyList(), null, null)
                .onSuccess {
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تم نشر منشورك الجديد")
                }
                .onFailure {
                  BeryNotificationHelper.showOrUpdateQuickDeck(appContext, "تعذر النشر")
                }
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
