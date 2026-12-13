package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    val autoStartOnBoot: Boolean = true,
    val exclusiveIslandMode: Boolean = true,
    val autoHideIslandWhenIdle: Boolean = true,
    val preferNativeFloatingApps: Boolean = true,
    val freeformWidthFraction: Float = 0.78f,
    val freeformHeightFraction: Float = 0.56f,
    val selectedThemeIndex: Int = 0,
    val selectedWorkspaceId: String = "daily",
    val selectedLayoutName: String = "SPLIT_50_50",
    val pinnedDockPackagesRaw: String = "",
    val pinnedFavoritePackagesRaw: String = "",
    val islandPlacementModeName: String = "BELOW_CAMERA",
    val islandOffsetXDp: Float = 0f,
    val islandOffsetYDp: Float = 0f,
)

class BubblePreferencesRepository(private val context: Context) {

    private object Keys {
        val BUBBLE_ACTIVE = booleanPreferencesKey("bubble_active")
        val ISLAND_ACTIVE = booleanPreferencesKey("island_active")
        val BUBBLE_DOCK = booleanPreferencesKey("bubble_dock")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val EXCLUSIVE_ISLAND_MODE = booleanPreferencesKey("exclusive_island_mode")
        val AUTO_HIDE_ISLAND_IDLE = booleanPreferencesKey("auto_hide_island_idle")
        val PREFER_NATIVE_FLOATING = booleanPreferencesKey("prefer_native_floating_apps")
        val FREEFORM_WIDTH_FRAC = floatPreferencesKey("freeform_width_frac")
        val FREEFORM_HEIGHT_FRAC = floatPreferencesKey("freeform_height_frac")
        val THEME_INDEX = intPreferencesKey("theme_index")
        val WORKSPACE_ID = stringPreferencesKey("workspace_id")
        val LAYOUT_NAME = stringPreferencesKey("layout_name")
        val PINNED_DOCK_PACKAGES = stringPreferencesKey("pinned_dock_packages")
        val PINNED_FAVORITE_PACKAGES = stringPreferencesKey("pinned_favorite_packages")
        val ISLAND_PLACEMENT_MODE = stringPreferencesKey("island_placement_mode")
        val ISLAND_OFFSET_X = floatPreferencesKey("island_offset_x")
        val ISLAND_OFFSET_Y = floatPreferencesKey("island_offset_y")
    }

    val settingsFlow: Flow<StoredBubbleSettings> = context.bubbleDataStore.data.map { prefs ->
        StoredBubbleSettings(
            bubbleActive = prefs[Keys.BUBBLE_ACTIVE] ?: true,
            islandActive = prefs[Keys.ISLAND_ACTIVE] ?: true,
            bubbleDockEnabled = prefs[Keys.BUBBLE_DOCK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: true,
            exclusiveIslandMode = prefs[Keys.EXCLUSIVE_ISLAND_MODE] ?: true,
            autoHideIslandWhenIdle = prefs[Keys.AUTO_HIDE_ISLAND_IDLE] ?: true,
            preferNativeFloatingApps = prefs[Keys.PREFER_NATIVE_FLOATING] ?: true,
            freeformWidthFraction = prefs[Keys.FREEFORM_WIDTH_FRAC] ?: 0.78f,
            freeformHeightFraction = prefs[Keys.FREEFORM_HEIGHT_FRAC] ?: 0.56f,
            selectedThemeIndex = prefs[Keys.THEME_INDEX] ?: 0,
            selectedWorkspaceId = prefs[Keys.WORKSPACE_ID] ?: "daily",
            selectedLayoutName = prefs[Keys.LAYOUT_NAME] ?: "SPLIT_50_50",
            pinnedDockPackagesRaw = prefs[Keys.PINNED_DOCK_PACKAGES] ?: "",
            pinnedFavoritePackagesRaw = prefs[Keys.PINNED_FAVORITE_PACKAGES] ?: "",
            islandPlacementModeName = prefs[Keys.ISLAND_PLACEMENT_MODE] ?: "BELOW_CAMERA",
            islandOffsetXDp = prefs[Keys.ISLAND_OFFSET_X] ?: 0f,
            islandOffsetYDp = prefs[Keys.ISLAND_OFFSET_Y] ?: 0f,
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

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.bubbleDataStore.edit { it[Keys.AUTO_START_BOOT] = enabled }
    }

    suspend fun setExclusiveIslandMode(enabled: Boolean) {
        context.bubbleDataStore.edit { it[Keys.EXCLUSIVE_ISLAND_MODE] = enabled }
    }

    suspend fun setAutoHideIslandWhenIdle(enabled: Boolean) {
        context.bubbleDataStore.edit { it[Keys.AUTO_HIDE_ISLAND_IDLE] = enabled }
    }

    suspend fun setPreferNativeFloatingApps(enabled: Boolean) {
        context.bubbleDataStore.edit { it[Keys.PREFER_NATIVE_FLOATING] = enabled }
    }

    suspend fun setFreeformBounds(widthFrac: Float, heightFrac: Float) {
        context.bubbleDataStore.edit {
            it[Keys.FREEFORM_WIDTH_FRAC] = widthFrac
            it[Keys.FREEFORM_HEIGHT_FRAC] = heightFrac
        }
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

    suspend fun setPinnedDockPackagesRaw(raw: String) {
        context.bubbleDataStore.edit { it[Keys.PINNED_DOCK_PACKAGES] = raw }
    }

    suspend fun setPinnedFavoritePackagesRaw(raw: String) {
        context.bubbleDataStore.edit { it[Keys.PINNED_FAVORITE_PACKAGES] = raw }
    }

    suspend fun setIslandPlacementModeName(modeName: String) {
        context.bubbleDataStore.edit { it[Keys.ISLAND_PLACEMENT_MODE] = modeName }
    }

    suspend fun setIslandOffsets(xDp: Float, yDp: Float) {
        context.bubbleDataStore.edit {
            it[Keys.ISLAND_OFFSET_X] = xDp
            it[Keys.ISLAND_OFFSET_Y] = yDp
        }
    }

    suspend fun resetDefaults() {
        context.bubbleDataStore.edit { it.clear() }
    }
}
