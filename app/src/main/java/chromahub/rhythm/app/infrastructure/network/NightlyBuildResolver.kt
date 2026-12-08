/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.network

import android.content.Context
import android.util.Log
import chromahub.rhythm.app.util.ChangelogFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class NightlyBuild(
    val versionName: String,
    val baseVersionName: String,
    val versionCode: Int,
    val runNumber: Int,
    val headSha: String,
    val buildDateIso: String,
    val changelog: List<String>,
    val releaseNotes: String,
    val artifactSize: Long,
)

object NightlyBuildResolver {
    private const val TAG = "NightlyBuildResolver"

    private const val OWNER = "cromaguy"
    private const val REPO = "Rhythm"
    private const val WORKFLOW_FILE = "nightly.yml"
    private const val BRANCH = "main"
    private const val ARTIFACT_NAME = "Rhythm-Nightly-Artifacts"
    private const val RUNS_TO_SCAN = 15

    const val ARTIFACT_FILE_NAME = "Rhythm-Nightly-Artifacts.zip"
    const val DOWNLOAD_URL =
        "https://nightly.link/cromaguy/Rhythm/workflows/nightly.yml/main/Rhythm-Nightly-Artifacts.zip"

    private const val CACHE_PREFS = "nightly_version_cache"
    private const val KEY_CACHED_SHA = "cached_sha"
    private const val KEY_CACHED_VERSION_NAME = "cached_version_name"
    private const val KEY_CACHED_VERSION_CODE = "cached_version_code"

    private val rawClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    internal data class DeclaredVersion(
        val versionName: String,
        val versionCode: Int,
    )

    suspend fun resolveLatest(
        context: Context,
        api: GitHubApiService = NetworkManager.createGitHubApiService(),
    ): NightlyBuild? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext

        val runsResponse = try {
            api.getWorkflowRuns(OWNER, REPO, WORKFLOW_FILE, perPage = RUNS_TO_SCAN)
        } catch (e: Exception) {
            Log.w(TAG, "Nightly workflow lookup failed", e)
            return@withContext null
        }
        if (!runsResponse.isSuccessful) {
            Log.w(TAG, "Nightly workflow lookup returned HTTP ${runsResponse.code()}")
            return@withContext null
        }

        val candidates = runsResponse.body()?.workflow_runs.orEmpty()
            .filter { it.status == "completed" && it.conclusion == "success" }
            .filter { it.head_branch.equals(BRANCH, ignoreCase = true) }
            .sortedByDescending { it.run_number }

        if (candidates.isEmpty()) {
            Log.w(TAG, "No successful nightly runs on $BRANCH")
            return@withContext null
        }

        var selectedRun: GitHubWorkflowRun? = null
        var artifactSize = 0L
        for (run in candidates) {
            val size = usableArtifactSize(api, run.id) ?: continue
            selectedRun = run
            artifactSize = size
            break
        }

        val chosenRun = selectedRun
        if (chosenRun == null) {
            Log.w(TAG, "No nightly run has a live $ARTIFACT_NAME artifact")
            return@withContext null
        }

        val declared = resolveVersionAtCommit(appContext, chosenRun.head_sha)
        if (declared == null) {
            Log.w(TAG, "Could not read app/build.gradle.kts at ${chosenRun.head_sha.take(7)}")
            return@withContext null
        }

        val baseVersionName = nightlyBaseVersion(declared.versionName)
        val commitMessage = chosenRun.head_commit?.message ?: "New nightly build"

        NightlyBuild(
            versionName = buildVersionName(baseVersionName, chosenRun.run_number, chosenRun.head_sha),
            baseVersionName = baseVersionName,
            versionCode = declared.versionCode,
            runNumber = chosenRun.run_number,
            headSha = chosenRun.head_sha,
            buildDateIso = chosenRun.updated_at,
            changelog = ChangelogFilter.filterLines(commitMessage.lines()),
            releaseNotes = commitMessage,
            artifactSize = artifactSize,
        )
    }

    private suspend fun usableArtifactSize(api: GitHubApiService, runId: Long): Long? =
        try {
            val response = api.getRunArtifacts(OWNER, REPO, runId)
            if (!response.isSuccessful) {
                null
            } else {
                response.body()?.artifacts
                    ?.firstOrNull { it.name == ARTIFACT_NAME && !it.expired }
                    ?.size_in_bytes
            }
        } catch (e: Exception) {
            Log.w(TAG, "Artifact lookup failed for run $runId", e)
            null
        }

    private suspend fun resolveVersionAtCommit(context: Context, sha: String): DeclaredVersion? {
        cachedVersion(context, sha)?.let { return it }

        val url = "https://raw.githubusercontent.com/$OWNER/$REPO/$sha/app/build.gradle.kts"
        val text = try {
            rawClient.newCall(
                Request.Builder()
                    .url(url)
                    .header("User-Agent", "Rhythm-Updater")
                    .build()
            ).execute().use { response ->
                if (response.isSuccessful) response.body.string() else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Version file fetch failed", e)
            null
        }

        val declared = text?.let(::parseDeclaredVersion) ?: return null

        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CACHED_SHA, sha)
            .putString(KEY_CACHED_VERSION_NAME, declared.versionName)
            .putInt(KEY_CACHED_VERSION_CODE, declared.versionCode)
            .apply()

        return declared
    }

    private fun cachedVersion(context: Context, sha: String): DeclaredVersion? {
        val prefs = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_CACHED_SHA, null) != sha) return null
        val versionName = prefs.getString(KEY_CACHED_VERSION_NAME, null) ?: return null
        val versionCode = prefs.getInt(KEY_CACHED_VERSION_CODE, 0)
        if (versionCode <= 0) return null
        return DeclaredVersion(versionName, versionCode)
    }

    internal fun buildVersionName(baseVersionName: String, runNumber: Int, headSha: String): String =
        "${nightlyBaseVersion(baseVersionName)}-nightly-r$runNumber-${headSha.take(7)}"

    internal fun nightlyBaseVersion(versionName: String): String =
        versionName.trim().removePrefix("v").removePrefix("V").replace(" Beta", "")

    internal fun parseDeclaredVersion(gradleText: String): DeclaredVersion? {
        val versionName = Regex("""versionName\s*=\s*(?:overrideVersionName\s*\?:\s*)?"([^"]+)"""")
            .find(gradleText)
            ?.groupValues
            ?.get(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        val versionCode = Regex("""versionCode\s*=\s*(?:overrideVersionCode\s*\?:\s*)?(\d+)""")
            .find(gradleText)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
            ?: return null

        return DeclaredVersion(versionName, versionCode)
    }
}
