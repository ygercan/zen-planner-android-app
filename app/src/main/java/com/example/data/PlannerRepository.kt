package com.example.data

import android.content.Context
import com.example.model.ModuleConfig
import com.example.model.PlannerState
import com.example.model.TabId
import kotlinx.serialization.json.Json
import java.io.File

class PlannerRepository(context: Context) {
    private val storageFile = File(context.filesDir, "zen-planner-v1.json")
    private val backupFile = File(context.filesDir, "zen-planner-v1.json.bak")
    private val tempFile = File(context.filesDir, "zen-planner-v1.json.tmp")
    private val writeLock = Any()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private fun tryDecodeFile(file: File): PlannerState? {
        if (!file.exists()) return null
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return null
            val decoded = json.decodeFromString(PlannerState.serializer(), raw)
            decoded.copy(modules = normalizeModules(decoded.modules))
        } catch (_: Exception) {
            null
        }
    }

    fun loadState(): PlannerState = synchronized(writeLock) {
        tryDecodeFile(storageFile)?.let { return it }
        tryDecodeFile(backupFile)?.let { recovered ->
            saveState(recovered)
            return recovered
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
            decoded.copy(modules = normalizeModules(decoded.modules))
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeModules(list: List<ModuleConfig>): List<ModuleConfig> {
        if (list.isEmpty()) return SeedData.DEFAULT_MODULES
        val isLegacy = list.none { it.showInBottomBar != null }
        val byId = SeedData.DEFAULT_MODULES.associateBy { it.id }
        val seen = mutableSetOf<TabId>()
        val result = mutableListOf<ModuleConfig>()
        for (item in list) {
            val def = byId[item.id]
            if (def != null && seen.add(item.id)) {
                result.add(
                    ModuleConfig(
                        id = def.id,
                        label = def.label,
                        enabled = item.enabled,
                        showInBottomBar = item.showInBottomBar
                    )
                )
            }
        }
        for (def in SeedData.DEFAULT_MODULES) {
            if (seen.add(def.id)) {
                result.add(def.copy(showInBottomBar = false))
            }
        }
        if (result.none { it.enabled }) {
            result[0] = result[0].copy(enabled = true)
        }
        if (isLegacy) {
            var pinned = 0
            for (i in result.indices) {
                val m = result[i]
                val pin = m.enabled && pinned < 3
                if (pin) pinned++
                result[i] = m.copy(showInBottomBar = pin)
            }
            return result
        }
        val enabledCount = result.count { it.enabled }
        val maxPinned = if (enabledCount > 4) 3 else 4
        var pinned = 0
        for (i in result.indices) {
            val m = result[i]
            val shouldPin = m.enabled && (m.showInBottomBar == true) && pinned < maxPinned
            if (shouldPin) pinned++
            result[i] = m.copy(showInBottomBar = shouldPin)
        }
        return result
    }
}
