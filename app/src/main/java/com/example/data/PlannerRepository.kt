package com.example.data

import android.content.Context
import com.example.model.ModuleConfig
import com.example.model.PlannerState
import com.example.model.TabId
import kotlinx.serialization.json.Json
import java.io.File

class PlannerRepository(context: Context) {
    private val storageFile = File(context.filesDir, "gun-akisi-v1.json")
    private val backupFile = File(context.filesDir, "gun-akisi-v1.json.bak")
    private val tempFile = File(context.filesDir, "gun-akisi-v1.json.tmp")
    private val legacyStorageFile = File(context.filesDir, "zen-planner-v1.json")
    private val legacyBackupFile = File(context.filesDir, "zen-planner-v1.json.bak")
    private val writeLock = Any()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private fun applyCoreFocusMigration(state: PlannerState): Pair<PlannerState, Boolean> {
        val normalized = normalizeModules(state.modules)
        if (!state.coreModulesMigrated) {
            val migratedModules = normalized.map { mod ->
                val isCore = mod.id in SeedData.CORE_TABS
                mod.copy(
                    enabled = isCore,
                    showInBottomBar = isCore
                )
            }
            return state.copy(
                modules = migratedModules,
                coreModulesMigrated = true
            ) to true
        }
        return state.copy(modules = normalized) to false
    }

    private fun tryDecodeFile(file: File): Pair<PlannerState, Boolean>? {
        if (!file.exists()) return null
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return null
            val decoded = json.decodeFromString(PlannerState.serializer(), raw)
            applyCoreFocusMigration(decoded)
        } catch (_: Exception) {
            null
        }
    }

    fun loadState(): PlannerState = synchronized(writeLock) {
        tryDecodeFile(storageFile)?.let { (state, migrated) ->
            if (migrated) saveState(state)
            return state
        }
        tryDecodeFile(backupFile)?.let { (recovered, _) ->
            saveState(recovered)
            return recovered
        }
        tryDecodeFile(legacyStorageFile)?.let { (migrated, _) ->
            saveState(migrated)
            return migrated
        }
        tryDecodeFile(legacyBackupFile)?.let { (migratedBackup, _) ->
            saveState(migratedBackup)
            return migratedBackup
        }
        val empty = SeedData.createEmptyState()
        saveState(empty)
        return empty
    }

    fun saveState(state: PlannerState) = synchronized(writeLock) {
        try {
            val encoded = json.encodeToString(PlannerState.serializer(), state)
            storageFile.parentFile?.mkdirs()
            tempFile.writeText(encoded)
            if (storageFile.exists()) {
                storageFile.copyTo(backupFile, overwrite = true)
            }
            if (!tempFile.renameTo(storageFile)) {
                tempFile.copyTo(storageFile, overwrite = true)
                tempFile.delete()
            }
        } catch (_: Exception) {
            try {
                if (tempFile.exists()) tempFile.delete()
            } catch (_: Exception) {
            }
        }
    }

    fun exportJson(state: PlannerState): String {
        return json.encodeToString(PlannerState.serializer(), state)
    }

    fun importJson(raw: String): PlannerState? {
        return try {
            val decoded = json.decodeFromString(PlannerState.serializer(), raw)
            applyCoreFocusMigration(decoded).first
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeModules(list: List<ModuleConfig>): List<ModuleConfig> {
        if (list.isEmpty()) return SeedData.DEFAULT_MODULES
        val existingById = list.associateBy { it.id }
        return SeedData.DEFAULT_MODULES.map { def ->
            val existing = existingById[def.id]
            ModuleConfig(
                id = def.id,
                label = def.label,
                enabled = if (def.id == TabId.TODAY) true else (existing?.enabled ?: def.enabled),
                showInBottomBar = existing?.showInBottomBar ?: def.showInBottomBar
            )
        }
    }
}
