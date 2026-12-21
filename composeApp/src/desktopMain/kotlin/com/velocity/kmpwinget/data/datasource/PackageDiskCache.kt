package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.core.BuildConfig
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File

object PackageDiskCache {

    private const val SCHEMA_VERSION = 1
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000
    private const val FILE_NAME = "installed-packages.json"

    private val json = Json { ignoreUnknownKeys = true }

    private fun cacheFile(): File {
        val base = System.getenv("LOCALAPPDATA") ?: System.getProperty("java.io.tmpdir")
        return File(base, "KMPWinGet\\cache\\$FILE_NAME")
    }

    fun load(): List<Package> {
        return try {
            val file = cacheFile()
            if (!file.isFile) return emptyList()
            decodePayload(file.readText())
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun save(packages: List<Package>) {
        if (packages.isEmpty()) return
        try {
            val file = cacheFile()
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "$FILE_NAME.tmp")
            temp.writeText(encodePayload(packages))
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
        } catch (_: Throwable) {
        }
    }

    internal fun encodePayload(
        packages: List<Package>,
        savedAt: Long = System.currentTimeMillis()
    ): String {
        val root = buildJsonObject {
            put("schema", SCHEMA_VERSION)
            put("appVersion", BuildConfig.APP_VERSION)
            put("savedAt", savedAt)
            put("packages", buildJsonArray { packages.forEach { add(encodePackage(it)) } })
        }
        return root.toString()
    }

    internal fun decodePayload(
        text: String,
        now: Long = System.currentTimeMillis()
    ): List<Package> {
        return try {
            val root = json.parseToJsonElement(text).jsonObject
            if (root["schema"]?.jsonPrimitive?.intOrNull != SCHEMA_VERSION) return emptyList()
            if (root["appVersion"]?.jsonPrimitive?.contentOrNull != BuildConfig.APP_VERSION) return emptyList()

            val savedAt = root["savedAt"]?.jsonPrimitive?.longOrNull ?: return emptyList()
            if (now - savedAt > MAX_AGE_MS) return emptyList()

            root["packages"]?.jsonArray?.mapNotNull(::decodePackage).orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodePackage(pkg: Package): JsonObject = buildJsonObject {
        put("id", pkg.id)
        put("name", pkg.name)
        put("version", pkg.version)
        pkg.availableVersion?.let { put("availableVersion", it) }
        put("source", pkg.source.name)
        pkg.publisher?.let { put("publisher", it) }
        pkg.description?.let { put("description", it) }
        pkg.installDate?.let { put("installDate", it) }
        pkg.estimatedSize?.let { put("estimatedSize", it) }
        pkg.matchedWingetId?.let { put("matchedWingetId", it) }
        pkg.iconPath?.let { put("iconPath", it) }
        pkg.uninstallString?.let { put("uninstallString", it) }
        pkg.quietUninstallString?.let { put("quietUninstallString", it) }
        pkg.installLocation?.let { put("installLocation", it) }
        pkg.updatePlan?.let { plan ->
            put(
                "updatePlan",
                buildJsonObject {
                    put("source", plan.source.name)
                    plan.targetId?.let { put("targetId", it) }
                    plan.wingetVerb?.let { put("wingetVerb", it) }
                    plan.executablePath?.let { put("executablePath", it) }
                    plan.scoopAppName?.let { put("scoopAppName", it) }
                    put("reason", plan.reason)
                }
            )
        }
    }

    private fun decodePackage(element: JsonElement): Package? {
        return try {
            val obj = element.jsonObject
            val id = obj.string("id") ?: return null
            val name = obj.string("name") ?: return null

            val plan = obj["updatePlan"]?.jsonObject?.let { planObj ->
                PackageUpdatePlan(
                    source = PackageUpdateSource.valueOf(
                        planObj.string("source") ?: PackageUpdateSource.WINGET_SILENT.name
                    ),
                    targetId = planObj.string("targetId"),
                    wingetVerb = planObj.string("wingetVerb"),
                    executablePath = planObj.string("executablePath"),
                    scoopAppName = planObj.string("scoopAppName"),
                    reason = planObj.string("reason") ?: ""
                )
            }

            Package(
                id = id,
                name = name,
                version = obj.string("version") ?: "",
                availableVersion = obj.string("availableVersion"),
                source = PackageSource.valueOf(obj.string("source") ?: PackageSource.WINGET.name),
                publisher = obj.string("publisher"),
                description = obj.string("description"),
                installDate = obj.string("installDate"),
                estimatedSize = obj.string("estimatedSize"),
                matchedWingetId = obj.string("matchedWingetId"),
                iconPath = obj.string("iconPath"),
                uninstallString = obj.string("uninstallString"),
                quietUninstallString = obj.string("quietUninstallString"),
                installLocation = obj.string("installLocation"),
                updatePlan = plan
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun JsonObject.string(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull
}
