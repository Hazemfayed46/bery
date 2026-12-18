package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "voidboard_prefs")

class UserPreferencesDataStore(private val context: Context) {
  private object Keys {
    val ACTIVE_BOARD = stringPreferencesKey("active_board")
    val GRID_LAYOUT = booleanPreferencesKey("grid_layout")
    val DEFAULTS_SEEDED = booleanPreferencesKey("defaults_seeded")
  }

  val activeBoardFlow: Flow<String> =
    context.dataStore.data.map { prefs -> prefs[Keys.ACTIVE_BOARD] ?: "g" }

  val isGridLayoutFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.GRID_LAYOUT] ?: true }

  val isDefaultsSeededFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.DEFAULTS_SEEDED] ?: false }

  suspend fun setActiveBoard(boardCode: String) {
    context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_BOARD] = boardCode }
  }

  suspend fun setGridLayout(isGrid: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.GRID_LAYOUT] = isGrid }
  }

  suspend fun markDefaultsSeeded() {
    context.dataStore.edit { prefs -> prefs[Keys.DEFAULTS_SEEDED] = true }
  }
}
