package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.domain.model.AppUpdateInfo
import com.velocity.kmpwinget.domain.repository.IAppUpdateRepository
import com.velocity.kmpwinget.domain.service.VersionComparator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration

class AppUpdateRepositoryImpl : IAppUpdateRepository {

    private val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    override suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo = withContext(Dispatchers.IO) {
        val embedded = embeddedChangelog()
        try {
            val request = HttpRequest.newBuilder()
                .uri(URI.create("$GITHUB_API/releases/latest"))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "kmp-winget-desktop")
                .GET()
                .build()

            val response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            if (response.statusCode() == 404) {
                return@withContext AppUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = null,
                    changelogMarkdown = embedded?.changelog ?: NO_CHANGELOG,
                    downloadUrl = null,
                    releaseUrl = "$GITHUB_WEB/releases",
                    publishedAt = null,
                    isUpdateAvailable = false,
                    error = "No GitHub release has been published yet."
                )
            }
            if (response.statusCode() !in 200..299) {
                return@withContext AppUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = null,
                    changelogMarkdown = embedded?.changelog ?: NO_CHANGELOG,
                    downloadUrl = null,
                    releaseUrl = "$GITHUB_WEB/releases",
                    publishedAt = null,
                    isUpdateAvailable = false,
                    error = "GitHub returned HTTP ${response.statusCode()} while checking for updates."
                )
            }

            val release = Json.parseToJsonElement(response.body()).jsonObject
            val latestVersion = release["tag_name"]?.jsonPrimitive?.contentOrNull
                ?.trim()
                ?.removePrefix("v")
                ?.removePrefix("V")
                ?.ifBlank { null }
            val releaseBody = release["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val changelog = extractChangelog(releaseBody).ifBlank {
                embedded?.changelog ?: NO_CHANGELOG
            }
            val assets = release["assets"]?.jsonArray.orEmpty()
            val asset = assets
                .mapNotNull { it.jsonObject }
                .firstOrNull { asset ->
                    asset["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".msi", ignoreCase = true) == true
                }
                ?: assets
                    .mapNotNull { it.jsonObject }
                    .firstOrNull { asset ->
                        asset["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".exe", ignoreCase = true) == true
                    }

            val downloadUrl = asset?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
            val isUpdateAvailable = latestVersion != null &&
                VersionComparator.isNewer(currentVersion, latestVersion)
            val effectiveChangelog = if (!isUpdateAvailable && embedded != null) {
                embedded.changelog.ifBlank { changelog }
            } else {
                changelog
            }

            AppUpdateInfo(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
                changelogMarkdown = effectiveChangelog,
                downloadUrl = downloadUrl,
                releaseUrl = release["html_url"]?.jsonPrimitive?.contentOrNull,
                publishedAt = release["published_at"]?.jsonPrimitive?.contentOrNull,
                isUpdateAvailable = isUpdateAvailable
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppUpdateInfo(
                currentVersion = currentVersion,
                latestVersion = null,
                changelogMarkdown = embedded?.changelog ?: NO_CHANGELOG,
                downloadUrl = null,
                releaseUrl = "$GITHUB_WEB/releases",
                publishedAt = null,
                isUpdateAvailable = false,
                error = "Could not reach GitHub: ${e.message ?: "unknown error"}"
            )
        }
    }

    override suspend fun downloadInstaller(
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val url = info.downloadUrl
            ?: throw IllegalStateException("This release does not include a downloadable installer.")
        val fileName = url.substringAfterLast('/').substringBefore('?').ifBlank { "kmpwinget-update.msi" }
        val directory = Files.createTempDirectory("kmpwinget-update-")
        val target = directory.resolve(fileName)

        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofMinutes(10))
            .header("User-Agent", "kmp-winget-desktop")
            .GET()
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
        if (response.statusCode() !in 200..299) {
            throw IllegalStateException("Download failed with HTTP ${response.statusCode()}.")
        }

        val total = response.headers().firstValueAsLong("Content-Length").orElse(-1L)
        response.body().use { input ->
            Files.newOutputStream(target).use { output ->
                val buffer = ByteArray(64 * 1024)
                var downloaded = 0L
                var read: Int
                while (input.read(buffer).also { read = it } > 0) {
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0) {
                        onProgress((downloaded.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f))
                    }
                }
            }
        }
        if (total <= 0) onProgress(1f)
        target.toAbsolutePath().toString()
    }

    override fun launchInstaller(path: String): Boolean {
        return try {
            val file = Path.of(path)
            if (!Files.isRegularFile(file)) return false
            val lower = path.lowercase()
            when {
                lower.endsWith(".msi") -> ProcessBuilder(
                    "msiexec.exe", "/i", file.toAbsolutePath().toString(), "/qb"
                ).start()
                else -> ProcessBuilder(file.toAbsolutePath().toString()).start()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun extractChangelog(body: String): String {
        val start = body.indexOf(CHANGELOG_START)
        val end = body.indexOf(CHANGELOG_END)
        if (start >= 0 && end > start) {
            return body.substring(start + CHANGELOG_START.length, end).trim()
        }
        return body.trim()
    }

    private fun embeddedChangelog(): EmbeddedChangelog? {
        return try {
            val stream = javaClass.getResourceAsStream("/changelog.json") ?: return null
            val text = stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val root = Json.parseToJsonElement(text).jsonObject
            EmbeddedChangelog(
                version = root["version"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                changelog = root["changelog_markdown"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        } catch (_: Exception) {
            null
        }
    }

    private data class EmbeddedChangelog(
        val version: String,
        val changelog: String
    )

    private companion object {
        const val GITHUB_API = "https://api.github.com/repos/StarkDroid/kmp-winget"
        const val GITHUB_WEB = "https://github.com/StarkDroid/kmp-winget"
        const val CHANGELOG_START = "<!-- KMPWINGET_CHANGELOG_START -->"
        const val CHANGELOG_END = "<!-- KMPWINGET_CHANGELOG_END -->"
        const val NO_CHANGELOG = "No changelog is available for this build yet."
    }
}
