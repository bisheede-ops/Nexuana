package com.bisheed.nexuana.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nexuana")

data class ResumePoint(
    val index: Int = 0,
    val positionMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val folders = stringSetPreferencesKey("folders")
        val setupDone = booleanPreferencesKey("setup_done")
        val index = intPreferencesKey("resume_index")
        val position = longPreferencesKey("resume_position")
        val shuffle = booleanPreferencesKey("shuffle")
        val repeat = intPreferencesKey("repeat_mode")
    }

    /** Folder keys look like "primary:Music/". */
    val folders: Flow<Set<String>> = context.dataStore.data.map { it[Keys.folders].orEmpty() }
    val setupDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.setupDone] ?: false }

    suspend fun addFolder(folder: String) {
        context.dataStore.edit { it[Keys.folders] = it[Keys.folders].orEmpty() + folder }
    }

    suspend fun removeFolder(folder: String) {
        context.dataStore.edit { it[Keys.folders] = it[Keys.folders].orEmpty() - folder }
    }

    suspend fun setSetupDone() {
        context.dataStore.edit { it[Keys.setupDone] = true }
    }

    suspend fun resumePoint(): ResumePoint {
        val p = context.dataStore.data.first()
        return ResumePoint(
            index = p[Keys.index] ?: 0,
            positionMs = p[Keys.position] ?: 0,
            shuffle = p[Keys.shuffle] ?: false,
            repeatMode = p[Keys.repeat] ?: 0,
        )
    }

    suspend fun saveResumePoint(point: ResumePoint) {
        context.dataStore.edit {
            it[Keys.index] = point.index
            it[Keys.position] = point.positionMs
            it[Keys.shuffle] = point.shuffle
            it[Keys.repeat] = point.repeatMode
        }
    }
}
