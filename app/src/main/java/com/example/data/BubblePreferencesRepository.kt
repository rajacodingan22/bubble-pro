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
import com.example.model.WorkspaceIconType
import com.example.model.WorkspaceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bubbleDataStore: DataStore<Preferences> by preferencesDataStore(name = "bubble_pro_prefs")

data class StoredBubbleSettings(
    val bubbleActive: Boolean = true,
    val islandActive: Boolean = true,
    val bubbleDockEnabled: Boolean = true,
    val selectedThemeIndex: Int = 0,
    val selectedWorkspaceId: String = "daily",
    val selectedLayoutName: String = "SPLIT_50_50",
    val customThemeHue: Float = 258f,
    val customWorkspacesJson: String = "",
)

class BubblePreferencesRepository(private val context: Context) {

    private object Keys {
        val BUBBLE_ACTIVE = booleanPreferencesKey("bubble_active")
        val ISLAND_ACTIVE = booleanPreferencesKey("island_active")
        val BUBBLE_DOCK = booleanPreferencesKey("bubble_dock")
        val THEME_INDEX = intPreferencesKey("theme_index")
        val WORKSPACE_ID = stringPreferencesKey("workspace_id")
        val LAYOUT_NAME = stringPreferencesKey("layout_name")
        val CUSTOM_THEME_HUE = floatPreferencesKey("custom_theme_hue")
        val CUSTOM_WORKSPACES_JSON = stringPreferencesKey("custom_workspaces_json")
    }

    val settingsFlow: Flow<StoredBubbleSettings> = context.bubbleDataStore.data.map { prefs ->
        StoredBubbleSettings(
            bubbleActive = prefs[Keys.BUBBLE_ACTIVE] ?: true,
            islandActive = prefs[Keys.ISLAND_ACTIVE] ?: true,
            bubbleDockEnabled = prefs[Keys.BUBBLE_DOCK] ?: true,
            selectedThemeIndex = prefs[Keys.THEME_INDEX] ?: 0,
            selectedWorkspaceId = prefs[Keys.WORKSPACE_ID] ?: "daily",
            selectedLayoutName = prefs[Keys.LAYOUT_NAME] ?: "SPLIT_50_50",
            customThemeHue = prefs[Keys.CUSTOM_THEME_HUE] ?: 258f,
            customWorkspacesJson = prefs[Keys.CUSTOM_WORKSPACES_JSON] ?: "",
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

    suspend fun setCustomThemeHue(hue: Float) {
        context.bubbleDataStore.edit { it[Keys.CUSTOM_THEME_HUE] = hue }
    }

    suspend fun setCustomWorkspacesJson(json: String) {
        context.bubbleDataStore.edit { it[Keys.CUSTOM_WORKSPACES_JSON] = json }
    }

    suspend fun resetDefaults() {
        context.bubbleDataStore.edit { it.clear() }
    }
}

/** Serialize full workspace profiles (not just ids) so custom workspaces survive restart. */
fun encodeWorkspaces(workspaces: List<WorkspaceProfile>): String {
    val array = JSONArray()
    for (ws in workspaces) {
        array.put(
            JSONObject()
                .put("id", ws.id)
                .put("name", ws.name)
                .put("subtitle", ws.subtitle)
                .put("iconType", ws.iconType.name)
                .put("start", ws.badgeGradientStart.value.toLong())
                .put("end", ws.badgeGradientEnd.value.toLong()),
        )
    }
    return array.toString()
}

fun decodeWorkspaces(json: String): List<WorkspaceProfile> {
    if (json.isBlank()) return emptyList()
    return try {
        val array = JSONArray(json)
        val result = mutableListOf<WorkspaceProfile>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val icon = runCatching { WorkspaceIconType.valueOf(obj.optString("iconType")) }
                .getOrDefault(WorkspaceIconType.SPARKLES)
            result += WorkspaceProfile(
                id = obj.optString("id"),
                name = obj.optString("name"),
                subtitle = obj.optString("subtitle"),
                iconType = icon,
                badgeGradientStart = androidx.compose.ui.graphics.Color(obj.optLong("start")),
                badgeGradientEnd = androidx.compose.ui.graphics.Color(obj.optLong("end")),
            )
        }
        result.filter { it.id.isNotBlank() && it.name.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }
}
