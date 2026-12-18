package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.R
import com.example.arqoven.data.ArqPreferences
import com.example.arqoven.data.ArqRepository
import com.example.arqoven.ui.ArqMainViewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class VoidBoardContainer(context: Context) {
  val appContext: Context = context.applicationContext
  val arqPreferences: ArqPreferences by lazy { ArqPreferences(appContext) }
  private val firestoreDb: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
  }

  fun arqRepositoryForUser(user: FirebaseUser): ArqRepository =
    ArqRepository(
      db = firestoreDb,
      userId = user.uid,
      userEmail = user.email,
      googleDisplayName = user.displayName,
    )
}

class SimpleViewModelFactory<T : ViewModel>(private val creator: () -> T) :
  ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}

fun arqMainViewModelFactory(
  repository: ArqRepository,
  preferences: ArqPreferences,
  userId: String,
  appContext: Context,
) = SimpleViewModelFactory {
  ArqMainViewModel(
    repository = repository,
    preferences = preferences,
    currentUserId = userId,
    appContext = appContext,
  )
}
