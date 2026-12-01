package com.example.update

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import com.example.BuildConfig
import com.example.data.model.AppReleaseInfo
import com.example.data.repository.LedgerRepository
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
    data object OfflineOrUnavailable : UpdateCheckResult
}

data class UpdateSourceConfig(
    val githubRepo: String = "",
    val jsonUrl: String = ""
)

object AppUpdateChecker {
    private const val KEY_LAST_DISMISSED_TAG = "last_dismissed_update_tag"
    private const val KEY_GITHUB_REPO = "update_source_github_repo"
    private const val KEY_JSON_URL = "update_source_json_url"
    private const val CONNECT_TIMEOUT_MS = 4500
    private const val READ_TIMEOUT_MS = 4500

    fun loadSourceConfig(prefs: SharedPreferences): UpdateSourceConfig = UpdateSourceConfig(
        githubRepo = prefs.getString(KEY_GITHUB_REPO, "") ?: "",
        jsonUrl = prefs.getString(KEY_JSON_URL, "") ?: ""
    )

    fun saveSourceConfig(prefs: SharedPreferences, githubRepo: String, jsonUrl: String): UpdateSourceConfig {
        val cleanRepo = normalizeGithubRepo(githubRepo).takeIf { it.isNotBlank() } ?: githubRepo.trim()
        val cleanUrl = jsonUrl.trim()
        prefs.edit()
            .putString(KEY_GITHUB_REPO, cleanRepo)
            .putString(KEY_JSON_URL, cleanUrl)
            .apply()
        return UpdateSourceConfig(cleanRepo, cleanUrl)
    }

    fun normalizeGithubRepo(input: String): String {
        val trimmed = input.trim().removeSuffix(".git").trim('/')
        val withoutPrefix = trimmed
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
        val parts = withoutPrefix.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val owner = parts[0]
        val repo = parts[1]
        val validRegex = Regex("^[A-Za-z0-9._-]+$")
        return if (validRegex.matches(owner) && validRegex.matches(repo)) "$owner/$repo" else ""
    }

    fun compareVersions(remoteVersionName: String, currentVersionName: String): Int {
        val cleanRemote = remoteVersionName.trim().removePrefix("v").removePrefix("V")
        val cleanCurrent = currentVersionName.trim().removePrefix("v").removePrefix("V")
        if (cleanRemote.isBlank()) return 0
        val remoteParts = cleanRemote.split(".", "-", "_").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val currentParts = cleanCurrent.split(".", "-", "_").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        if (remoteParts.isEmpty()) return 0
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    fun isReleaseNewer(
        release: AppReleaseInfo,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): Boolean {
        val safeUrl = release.updateUrl.trim()
        if (!safeUrl.startsWith("https://", ignoreCase = true)) return false
        if (release.latestVersionCode > currentVersionCode) return true
        return release.latestVersionName.isNotBlank() &&
            compareVersions(release.latestVersionName, currentVersionName) > 0
    }

    fun parseGithubReleaseJson(jsonBody: String): AppReleaseInfo? = runCatching {
        val obj = JsonReader(jsonBody).parseObject() ?: return@runCatching null
        if (obj.boolean("draft") == true) return@runCatching null
        val tagName = obj.string("tag_name").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank {
            obj.string("name").trim()
        }
        val notes = obj.string("body").trim()
        val htmlUrl = obj.string("html_url").trim()
        var apkDownloadUrl = ""
        val assets = obj.array("assets")
        if (assets != null) {
            for (item in assets) {
                @Suppress("UNCHECKED_CAST")
                val asset = item as? Map<String, Any?> ?: continue
                val assetName = asset.string("name")
                val url = asset.string("browser_download_url").trim()
                if (url.startsWith("https://", ignoreCase = true) &&
                    assetName.endsWith(".apk", ignoreCase = true)
                ) {
                    apkDownloadUrl = url
                    break
                }
            }
        }
        val finalUrl = apkDownloadUrl.ifBlank { htmlUrl }
        if (!finalUrl.startsWith("https://", ignoreCase = true)) return@runCatching null
        val numericCode = versionName.filter(Char::isDigit).toIntOrNull() ?: 0
        AppReleaseInfo(
            latestVersionCode = numericCode,
            latestVersionName = versionName.ifBlank { tagName },
            updateUrl = finalUrl,
            releaseNotesBn = notes,
            releaseNotesEn = notes,
            mandatory = false
        )
    }.getOrNull()

    fun parseCustomVersionJson(jsonBody: String): AppReleaseInfo? = runCatching {
        val obj = JsonReader(jsonBody).parseObject() ?: return@runCatching null
        val versionCode = obj.int("latestVersionCode") ?: obj.int("versionCode") ?: 0
        val versionName = obj.string("latestVersionName")
            .ifBlank { obj.string("versionName") }
            .trim()
        val updateUrl = obj.string("updateUrl")
            .ifBlank { obj.string("apkUrl") }
            .ifBlank { obj.string("downloadUrl") }
            .trim()
        if (!updateUrl.startsWith("https://", ignoreCase = true)) return@runCatching null
        val fallbackNotes = obj.string("notes").ifBlank { obj.string("changelog") }
        val notesBn = obj.string("releaseNotesBn").ifBlank { fallbackNotes }.trim()
        val notesEn = obj.string("releaseNotesEn").ifBlank { fallbackNotes }.trim()
        val mandatory = obj.boolean("mandatory") ?: false
        AppReleaseInfo(
            latestVersionCode = versionCode,
            latestVersionName = versionName.ifBlank { versionCode.toString() },
            updateUrl = updateUrl,
            releaseNotesBn = notesBn,
            releaseNotesEn = notesEn,
            mandatory = mandatory
        )
    }.getOrNull()

    private fun Map<String, Any?>.string(key: String): String = (this[key] as? String).orEmpty()
    private fun Map<String, Any?>.boolean(key: String): Boolean? = this[key] as? Boolean
    private fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()
    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.array(key: String): List<Any?>? = this[key] as? List<Any?>

    private class JsonReader(private val src: String) {
        private var pos = 0

        @Suppress("UNCHECKED_CAST")
        fun parseObject(): Map<String, Any?>? {
            skipWhitespace()
            return if (pos < src.length && src[pos] == '{') readObject() else null
        }

        private fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) error("Unexpected end")
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') error("Expected ':'")
                pos++
                map[key] = readValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                } else {
                    error("Expected ',' or '}'")
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            pos++ // skip '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list += readValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                } else {
                    error("Expected ',' or ']'")
                }
            }
            return list
        }

        private fun readString(): String {
            if (src[pos] != '"') error("Expected '\"'")
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun readBoolean(): Boolean = if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else if (src.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            error("Invalid boolean")
        }

        private fun readNull(): Any? {
            if (src.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null")
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-+0123456789.eE") pos++
            val raw = src.substring(start, pos)
            return if ('.' in raw || 'e' in raw || 'E' in raw) raw.toDouble() else raw.toLong()
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    suspend fun checkForUpdate(
        repository: LedgerRepository,
        sourceConfig: UpdateSourceConfig = UpdateSourceConfig()
    ): UpdateCheckResult {
        var hadReachableSource = false

        // 1. Check Firestore app_config/latest_release
        val firestoreRelease = repository.fetchLatestAppRelease()
        if (firestoreRelease != null) {
            hadReachableSource = true
            if (isReleaseNewer(firestoreRelease)) {
                return UpdateCheckResult.UpdateAvailable(
                    firestoreRelease.copy(updateUrl = firestoreRelease.updateUrl.trim())
                )
            }
        }

        // 2. Check custom version.json HTTPS URL if configured
        val cleanJsonUrl = sourceConfig.jsonUrl.trim()
        if (cleanJsonUrl.startsWith("https://", ignoreCase = true)) {
            val body = fetchHttpsText(cleanJsonUrl)
            if (body != null) {
                hadReachableSource = true
                val parsed = parseCustomVersionJson(body)
                if (parsed != null && isReleaseNewer(parsed)) {
                    return UpdateCheckResult.UpdateAvailable(parsed)
                }
            }
        }

        // 3. Check GitHub Releases API if owner/repo configured
        val repoSlug = normalizeGithubRepo(sourceConfig.githubRepo)
        if (repoSlug.isNotBlank()) {
            val apiUrl = "https://api.github.com/repos/$repoSlug/releases/latest"
            val body = fetchHttpsText(apiUrl, acceptHeader = "application/vnd.github+json")
            if (body != null) {
                hadReachableSource = true
                val parsed = parseGithubReleaseJson(body)
                if (parsed != null && isReleaseNewer(parsed)) {
                    return UpdateCheckResult.UpdateAvailable(parsed)
                }
            }
        }

        return if (hadReachableSource) {
            UpdateCheckResult.UpToDate(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
        } else {
            UpdateCheckResult.OfflineOrUnavailable
        }
    }

    private suspend fun fetchHttpsText(url: String, acceptHeader: String = "application/json"): String? =
        withContext(Dispatchers.IO) {
            if (!url.startsWith("https://", ignoreCase = true)) return@withContext null
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", acceptHeader)
                    setRequestProperty("User-Agent", "ByaktigotoHisab-Android/${BuildConfig.VERSION_NAME}")
                }
                val code = connection.responseCode
                if (code in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }

    fun shouldAutoPrompt(prefs: SharedPreferences, release: AppReleaseInfo): Boolean {
        if (release.mandatory) return true
        val tag = "${release.latestVersionCode}_${release.latestVersionName}"
        return prefs.getString(KEY_LAST_DISMISSED_TAG, "") != tag
    }

    fun markDismissed(prefs: SharedPreferences, release: AppReleaseInfo) {
        val tag = "${release.latestVersionCode}_${release.latestVersionName}"
        prefs.edit().putString(KEY_LAST_DISMISSED_TAG, tag).apply()
    }

    fun openUpdateLink(context: Context, url: String): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
