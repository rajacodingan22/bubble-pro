package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bubbleDataStore: DataStore<Preferences> by preferencesDataStore(name = "bubble_pro_prefs")

data class StoredBubbleSettings(
    val bubbleActive: Boolean = true,
    val islandActive: Boolean = true,
    val bubbleDockEnabled: Boolean = true,
    val selectedThemeIndex: Int = 0,
    val selectedWorkspaceId: String = "daily",
    val selectedLayoutName: String = "SPLIT_50_50",
)

class BubblePreferencesRepository(private val context: Context) {

    private object Keys {
        val BUBBLE_ACTIVE = booleanPreferencesKey("bubble_active")
        val ISLAND_ACTIVE = booleanPreferencesKey("island_active")
        val BUBBLE_DOCK = booleanPreferencesKey("bubble_dock")
        val THEME_INDEX = intPreferencesKey("theme_index")
        val WORKSPACE_ID = stringPreferencesKey("workspace_id")
        val LAYOUT_NAME = stringPreferencesKey("layout_name")
    }

    val settingsFlow: Flow<StoredBubbleSettings> = context.bubbleDataStore.data.map { prefs ->
        StoredBubbleSettings(
            bubbleActive = prefs[Keys.BUBBLE_ACTIVE] ?: true,
            islandActive = prefs[Keys.ISLAND_ACTIVE] ?: true,
            bubbleDockEnabled = prefs[Keys.BUBBLE_DOCK] ?: true,
            selectedThemeIndex = prefs[Keys.THEME_INDEX] ?: 0,
            selectedWorkspaceId = prefs[Keys.WORKSPACE_ID] ?: "daily",
            selectedLayoutName = prefs[Keys.LAYOUT_NAME] ?: "SPLIT_50_50",
        )
    }

    suspend fun setBubbleActive(active: Boolean) {
        context.bubbleDataStore.edit { it[Keys.BUBBLE_ACTIVE] = active }
    }

    suspend fun setIslandActive(active: Boolean) {
        context.bubbleDataStore.edit { it[Keys.ISLAND_ACTIVE] = active }
    }

    suspend fun setBubbleDockEnabled(enabled: Boolean) {
        context.bubbleDataStore.edit { it[Keys.BUBBLE_DOCK] = enabled }
    }

    suspend fun setThemeIndex(index: Int) {
        context.bubbleDataStore.edit { it[Keys.THEME_INDEX] = index }
    }

    suspend fun setWorkspaceId(id: String) {
        context.bubbleDataStore.edit { it[Keys.WORKSPACE_ID] = id }
    }

    suspend fun setLayoutName(name: String) {
        context.bubbleDataStore.edit { it[Keys.LAYOUT_NAME] = name }
    }

    suspend fun resetDefaults() {
        context.bubbleDataStore.edit { it.clear() }
    }
}
