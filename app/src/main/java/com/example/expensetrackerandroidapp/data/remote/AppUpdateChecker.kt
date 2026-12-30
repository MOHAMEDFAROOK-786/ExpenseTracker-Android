
package com.example.expensetrackerandroidapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val forceUpdate: Boolean
)

object AppUpdateChecker {

    private const val VERSION_URL =
        "https://raw.githubusercontent.com/MOHAMEDFAROOK-786/ExpenseTracker-Android/main/version.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(
        currentVersionCode: Int
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {

        try {
            val request = Request.Builder()
                .url(VERSION_URL)
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->

                if (!response.isSuccessful) {
                    return@withContext null
                }

                val jsonText = response.body?.string()
                    ?: return@withContext null

                val json = JSONObject(jsonText)

                val updateInfo = AppUpdateInfo(
                    latestVersionCode = json.getInt("latestVersionCode"),
                    latestVersionName = json.getString("latestVersionName"),
                    releaseNotes = json.optString("releaseNotes", ""),
                    apkUrl = json.getString("apkUrl"),
                    forceUpdate = json.optBoolean("forceUpdate", false)
                )

                if (updateInfo.latestVersionCode > currentVersionCode &&
                    updateInfo.apkUrl.startsWith("https://")
                ) {
                    updateInfo
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "APP_UPDATE",
                "Update check failed",
                e
            )
            null
        }
    }
}
