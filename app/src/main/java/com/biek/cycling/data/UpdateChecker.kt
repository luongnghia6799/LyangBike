package com.biek.cycling.data

import com.biek.cycling.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data class UpToDate(
        val localSha: String,
        val remoteSha: String,
        val commitMessage: String
    ) : UpdateCheckResult()

    data class UpdateAvailable(
        val localSha: String,
        val remoteSha: String,
        val commitMessage: String,
        val downloadUrl: String,
        val releaseTag: String?
    ) : UpdateCheckResult()

    data class Error(val message: String) : UpdateCheckResult()
}

object UpdateChecker {

    const val DEFAULT_REPO = "luongnghia6799/LyangBike"
    const val DEFAULT_BRANCH = "main"

    suspend fun checkGitHubSha(
        repoInput: String = DEFAULT_REPO,
        branchInput: String = DEFAULT_BRANCH
    ): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val repo = normalizeRepo(repoInput)
            if (repo.isBlank() || !repo.contains("/")) {
                return@withContext UpdateCheckResult.Error(
                    "Vui lòng nhập đúng tên repo GitHub (VD: tenban/biek)"
                )
            }
            val branch = branchInput.trim().ifBlank { "main" }
            val localSha = BuildConfig.GIT_SHA.trim().lowercase()

            try {
                // 1. Fetch latest commit SHA on branch
                val commitUrl = "https://api.github.com/repos/$repo/commits/$branch"
                val commitJson = httpGetJson(commitUrl)
                    ?: return@withContext UpdateCheckResult.Error(
                        "Không tìm thấy repo \"$repo\" hoặc nhánh \"$branch\" trên GitHub."
                    )

                val fullSha = commitJson.optString("sha", "").trim().lowercase()
                if (fullSha.length < 7) {
                    return@withContext UpdateCheckResult.Error("Không đọc được mã SHA từ GitHub.")
                }
                val shortRemoteSha = fullSha.take(7)
                val commitObj = commitJson.optJSONObject("commit")
                val commitMsg = commitObj?.optString("message", "")
                    ?.lineSequence()?.firstOrNull()?.trim().orEmpty()
                    .ifBlank { "Bản cập nhật mới" }

                val isSameSha = localSha != "dev" &&
                    localSha.length >= 7 &&
                    (fullSha.startsWith(localSha) || localSha.startsWith(shortRemoteSha))

                if (isSameSha) {
                    return@withContext UpdateCheckResult.UpToDate(
                        localSha = localSha.take(7),
                        remoteSha = shortRemoteSha,
                        commitMessage = commitMsg
                    )
                }

                // 2. Check latest Release for direct APK download link (fallback to releases page)
                var downloadUrl = "https://github.com/$repo/releases"
                var releaseTag: String? = null
                val releaseJson = httpGetJson("https://api.github.com/repos/$repo/releases/latest")
                if (releaseJson != null) {
                    releaseTag = releaseJson.optString("tag_name", "").ifBlank { null }
                    val htmlUrl = releaseJson.optString("html_url", "")
                    if (htmlUrl.isNotBlank()) downloadUrl = htmlUrl

                    val assets = releaseJson.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "").lowercase()
                            val url = asset.optString("browser_download_url", "")
                            if (name.endsWith(".apk") && url.isNotBlank()) {
                                downloadUrl = url
                                break
                            }
                        }
                    }
                }

                UpdateCheckResult.UpdateAvailable(
                    localSha = localSha.take(7),
                    remoteSha = shortRemoteSha,
                    commitMessage = commitMsg,
                    downloadUrl = downloadUrl,
                    releaseTag = releaseTag
                )
            } catch (e: Exception) {
                UpdateCheckResult.Error("Lỗi kết nối GitHub: ${e.localizedMessage ?: "Không có mạng"}")
            }
        }

    private fun normalizeRepo(raw: String): String {
        return raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
    }

    private fun httpGetJson(urlStr: String): JSONObject? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DapChieu-Android-App")
        }
        return try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
