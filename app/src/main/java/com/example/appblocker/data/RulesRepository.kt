package com.example.appblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.util.UUID

private val Context.rulesDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_blocker_rules")

class RulesRepository private constructor(context: Context) {

    private val dataStore = context.applicationContext.rulesDataStore
    private val json = Json { ignoreUnknownKeys = true }
    private val rulesKey = stringPreferencesKey("rules")
    private val serializer = ListSerializer(BlockRule.serializer())

    val rules: Flow<List<BlockRule>> = dataStore.data.map { preferences ->
        val raw = preferences[rulesKey] ?: return@map emptyList()
        runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    suspend fun createRule(
        packageName: String,
        appLabel: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int
    ): String {
        val id = UUID.randomUUID().toString()
        update { current ->
            current + BlockRule(
                id = id,
                packageName = packageName,
                appLabel = appLabel,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay
            )
        }
        return id
    }

    suspend fun updateSchedule(id: String, startMinuteOfDay: Int, endMinuteOfDay: Int) {
        update { current ->
            current.map { rule ->
                if (rule.id == id) {
                    rule.copy(
                        startMinuteOfDay = startMinuteOfDay,
                        endMinuteOfDay = endMinuteOfDay,
                        unblockedUntilMillis = 0L
                    )
                } else {
                    rule
                }
            }
        }
    }

    suspend fun setEnabled(id: String, enabled: Boolean) {
        update { current ->
            current.map { rule -> if (rule.id == id) rule.copy(enabled = enabled) else rule }
        }
    }

    suspend fun unblockUntilEndOfWindow(id: String) {
        val now = LocalDateTime.now()
        update { current ->
            current.map { rule ->
                if (rule.id == id) {
                    rule.copy(unblockedUntilMillis = rule.endsAt(now).toEpochMillis())
                } else {
                    rule
                }
            }
        }
    }

    suspend fun deleteRule(id: String) {
        update { current -> current.filterNot { it.id == id } }
    }

    private suspend fun update(transform: (List<BlockRule>) -> List<BlockRule>) {
        dataStore.edit { preferences ->
            val current = preferences[rulesKey]
                ?.let { runCatching { json.decodeFromString(serializer, it) }.getOrDefault(emptyList()) }
                ?: emptyList()
            preferences[rulesKey] = json.encodeToString(serializer, transform(current))
        }
    }

    companion object {
        @Volatile
        private var instance: RulesRepository? = null

        fun get(context: Context): RulesRepository =
            instance ?: synchronized(this) {
                instance ?: RulesRepository(context).also { instance = it }
            }
    }
}
