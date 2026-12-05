package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioOption
import com.example.model.CameraSettings
import com.example.model.FlashModeOption
import com.example.model.TimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.opticDataStore: DataStore<Preferences> by preferencesDataStore(name = "optic_camera_prefs")

class CameraSettingsRepository(private val context: Context) {

    private object Keys {
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val GRID_LINES = booleanPreferencesKey("grid_lines")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val SAVE_LOCATION = booleanPreferencesKey("save_location")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val TIMER_MODE = stringPreferencesKey("timer_mode")
        val DELETED_SAMPLE_IDS = stringSetPreferencesKey("deleted_sample_ids")
    }

    val settingsFlow: Flow<CameraSettings> = context.opticDataStore.data.map { prefs ->
        CameraSettings(
            aspectRatio = prefs[Keys.ASPECT_RATIO]
                ?.let { runCatching { AspectRatioOption.valueOf(it) }.getOrNull() }
                ?: AspectRatioOption.RATIO_4_3,
            gridLines = prefs[Keys.GRID_LINES] ?: false,
            mirrorFrontPhoto = prefs[Keys.MIRROR_FRONT] ?: true,
            shutterSound = prefs[Keys.SHUTTER_SOUND] ?: true,
            saveLocation = prefs[Keys.SAVE_LOCATION] ?: false,
            flashMode = prefs[Keys.FLASH_MODE]
                ?.let { runCatching { FlashModeOption.valueOf(it) }.getOrNull() }
                ?: FlashModeOption.AUTO,
            timerMode = prefs[Keys.TIMER_MODE]
                ?.let { runCatching { TimerOption.valueOf(it) }.getOrNull() }
                ?: TimerOption.OFF,
        )
    }

    val deletedSampleIdsFlow: Flow<Set<String>> = context.opticDataStore.data.map { prefs ->
        prefs[Keys.DELETED_SAMPLE_IDS] ?: emptySet()
    }

    suspend fun setAspectRatio(aspectRatio: AspectRatioOption) {
        context.opticDataStore.edit { it[Keys.ASPECT_RATIO] = aspectRatio.name }
    }

    suspend fun setGridLines(enabled: Boolean) {
        context.opticDataStore.edit { it[Keys.GRID_LINES] = enabled }
    }

    suspend fun setMirrorFrontPhoto(enabled: Boolean) {
        context.opticDataStore.edit { it[Keys.MIRROR_FRONT] = enabled }
    }

    suspend fun setShutterSound(enabled: Boolean) {
        context.opticDataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setSaveLocation(enabled: Boolean) {
        context.opticDataStore.edit { it[Keys.SAVE_LOCATION] = enabled }
    }

    suspend fun setFlashMode(flashMode: FlashModeOption) {
        context.opticDataStore.edit { it[Keys.FLASH_MODE] = flashMode.name }
    }

    suspend fun setTimerMode(timerMode: TimerOption) {
        context.opticDataStore.edit { it[Keys.TIMER_MODE] = timerMode.name }
    }

    suspend fun markSamplePhotoDeleted(id: String) {
        context.opticDataStore.edit { prefs ->
            val current = prefs[Keys.DELETED_SAMPLE_IDS] ?: emptySet()
            prefs[Keys.DELETED_SAMPLE_IDS] = current + id
        }
    }

    suspend fun resetToDefaults() {
        context.opticDataStore.edit { prefs ->
            prefs[Keys.ASPECT_RATIO] = AspectRatioOption.RATIO_4_3.name
            prefs[Keys.GRID_LINES] = false
            prefs[Keys.MIRROR_FRONT] = true
            prefs[Keys.SHUTTER_SOUND] = true
            prefs[Keys.SAVE_LOCATION] = false
        }
    }
}
