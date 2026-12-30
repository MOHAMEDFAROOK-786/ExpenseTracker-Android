
package com.example.expensetrackerandroidapp.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

object AppUpdateInstaller {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun downloadApk(
        context: Context,
        apkUrl: String
    ): File = withContext(Dispatchers.IO) {

        require(apkUrl.startsWith("https://")) {
            "Invalid APK download URL"
        }

        val updatesDirectory = File(context.cacheDir, "updates")

        if (!updatesDirectory.exists()) {
            updatesDirectory.mkdirs()
        }

        val apkFile = File(
            updatesDirectory,
            "expensetrack-update.apk"
        )

        val request = Request.Builder()
            .url(apkUrl)
            .build()

        client.newCall(request).execute().use { response ->

            if (!response.isSuccessful) {
                throw IOException("APK download failed: ${response.code}")
            }

            val body = response.body
                ?: throw IOException("Empty APK download")

            body.byteStream().use { input ->
                apkFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        if (!apkFile.exists() || apkFile.length() == 0L) {
            throw IOException("Downloaded APK is empty")
        }

        apkFile
    }

    fun installApk(
        context: Context,
        apkFile: File
    ) {

        val apkUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(installIntent)
    }
}
