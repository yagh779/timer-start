package com.timer.start.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.timer.start.data.serializer.TimerInstanceDto
import com.timer.start.data.serializer.TimerSettingsDto
import com.timer.start.data.serializer.TimerTemplateDto
import com.timer.start.data.serializer.toDomain
import com.timer.start.data.serializer.toDto
import com.timer.start.domain.model.TimerInstance
import com.timer.start.domain.model.TimerSettings
import com.timer.start.domain.model.TimerTemplate
import com.timer.start.domain.repository.SettingsRepository
import com.timer.start.domain.repository.TimerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val KEY_SCHEMA = intPreferencesKey("schema_version")
private val KEY_TEMPLATES = stringPreferencesKey("templates_json")
private val KEY_INSTANCES = stringPreferencesKey("instances_json")
private val KEY_SETTINGS = stringPreferencesKey("settings_json")

private val Context.timerDataStore: DataStore<Preferences> by preferencesDataStore(name = "timer")

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private fun decodeTemplates(raw: String?): List<TimerTemplate> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        json.decodeFromString<List<TimerTemplateDto>>(raw).map { it.toDomain() }
    }.getOrDefault(emptyList())
}

private fun decodeInstances(raw: String?): List<TimerInstance> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        json.decodeFromString<List<TimerInstanceDto>>(raw).map { it.toDomain() }
    }.getOrDefault(emptyList())
}

private fun decodeSettings(raw: String?): TimerSettings {
    if (raw.isNullOrBlank()) return TimerSettings.Default
    return runCatching { json.decodeFromString<TimerSettingsDto>(raw).toDomain() }
        .getOrDefault(TimerSettings.Default)
}

class DataStoreTimerRepository(private val context: Context) : TimerRepository {

    private val store get() = context.timerDataStore

    override val templates: Flow<List<TimerTemplate>> =
        store.data.map { prefs -> decodeTemplates(prefs[KEY_TEMPLATES]) }

    override val instances: Flow<List<TimerInstance>> =
        store.data.map { prefs -> decodeInstances(prefs[KEY_INSTANCES]) }

    override suspend fun upsertTemplate(template: TimerTemplate) {
        store.edit { prefs ->
            val next = decodeTemplates(prefs[KEY_TEMPLATES]).filterNot { it.id == template.id } + template
            prefs[KEY_TEMPLATES] = json.encodeToString(next.map { it.toDto() })
            prefs[KEY_SCHEMA] = 1
        }
    }

    override suspend fun deleteTemplate(id: String) {
        store.edit { prefs ->
            val next = decodeTemplates(prefs[KEY_TEMPLATES]).filterNot { it.id == id }
            prefs[KEY_TEMPLATES] = json.encodeToString(next.map { it.toDto() })
        }
    }

    override suspend fun saveInstance(instance: TimerInstance) {
        store.edit { prefs ->
            val next = decodeInstances(prefs[KEY_INSTANCES]).filterNot { it.id == instance.id } + instance
            prefs[KEY_INSTANCES] = json.encodeToString(next.map { it.toDto() })
            prefs[KEY_SCHEMA] = 1
        }
    }

    override suspend fun deleteInstance(id: String) {
        store.edit { prefs ->
            val next = decodeInstances(prefs[KEY_INSTANCES]).filterNot { it.id == id }
            prefs[KEY_INSTANCES] = json.encodeToString(next.map { it.toDto() })
        }
    }

    override suspend fun clearAll() {
        store.edit { prefs ->
            prefs.remove(KEY_TEMPLATES)
            prefs.remove(KEY_INSTANCES)
        }
    }
}

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private val store get() = context.timerDataStore

    override val settings: Flow<TimerSettings> =
        store.data.map { prefs -> decodeSettings(prefs[KEY_SETTINGS]) }

    override suspend fun update(transform: (TimerSettings) -> TimerSettings) {
        store.edit { prefs ->
            val current = decodeSettings(prefs[KEY_SETTINGS])
            prefs[KEY_SETTINGS] = json.encodeToString(transform(current).toDto())
            prefs[KEY_SCHEMA] = 1
        }
    }
}
