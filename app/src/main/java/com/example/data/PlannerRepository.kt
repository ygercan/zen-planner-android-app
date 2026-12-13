package com.example.data

import android.content.Context
import com.example.model.ModuleConfig
import com.example.model.PlannerState
import com.example.model.TabId
import kotlinx.serialization.json.Json
import java.io.File

class PlannerRepository(context: Context) {
    private val storageFile = File(context.filesDir, "zen-planner-v1.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun loadState(): PlannerState {
        return try {
            if (!storageFile.exists()) {
                val empty = SeedData.createEmptyState()
                saveState(empty)
                empty
            } else {
                val raw = storageFile.readText()
                val decoded = json.decodeFromString(PlannerState.serializer(), raw)
                decoded.copy(modules = normalizeModules(decoded.modules))
            }
        } catch (_: Exception) {
            SeedData.createEmptyState()
        }
    }

    fun saveState(state: PlannerState) {
        try {
            val encoded = json.encodeToString(PlannerState.serializer(), state)
            storageFile.writeText(encoded)
        } catch (_: Exception) {
            // Ignore write errors on constrained storage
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
        val byId = SeedData.DEFAULT_MODULES.associateBy { it.id }
        val seen = mutableSetOf<TabId>()
        val result = mutableListOf<ModuleConfig>()
        for (item in list) {
            val def = byId[item.id]
            if (def != null && seen.add(item.id)) {
                result.add(ModuleConfig(def.id, def.label, item.enabled))
            }
        }
        for (def in SeedData.DEFAULT_MODULES) {
            if (seen.add(def.id)) result.add(def)
        }
        if (result.none { it.enabled }) {
            result[0] = result[0].copy(enabled = true)
        }
        return result
    }
}
