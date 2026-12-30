
package com.example.expensetrackerandroidapp.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable

import com.example.expensetrackerandroidapp.data.remote.AppUpdateInfo

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!updateInfo.forceUpdate && !isDownloading) {
                onDismiss()
            }
        },
        title = {
            Text("Update Available!")
        },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(
                    "A new version of ExpensTrack is available."
                )

                Text(
                    "Version ${updateInfo.latestVersionName}"
                )

                if (updateInfo.releaseNotes.isNotBlank()) {
                    Text(
                        "\n${updateInfo.releaseNotes}"
                    )
                }

                if (isDownloading) {
                    CircularProgressIndicator()
                    Text("Downloading update...")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onUpdateClick,
                enabled = !isDownloading
            ) {
                Text(
                    if (isDownloading) "Downloading..." else "Update Now"
                )
            }
        },
        dismissButton = {
            if (!updateInfo.forceUpdate) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDownloading
                ) {
                    Text("Later")
                }
            }
        }
    )
}
