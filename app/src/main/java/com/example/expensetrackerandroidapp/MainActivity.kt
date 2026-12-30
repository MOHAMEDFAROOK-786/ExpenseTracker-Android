
package com.example.expensetrackerandroidapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.example.expensetrackerandroidapp.data.CategoryRepository
import com.example.expensetrackerandroidapp.data.GroupExpenseRepository
import com.example.expensetrackerandroidapp.data.GroupRepository
import com.example.expensetrackerandroidapp.data.GroupSettlementRepository
import com.example.expensetrackerandroidapp.data.ProfileRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.remote.AppUpdateChecker
import com.example.expensetrackerandroidapp.data.remote.AppUpdateInfo
import com.example.expensetrackerandroidapp.data.remote.AppUpdateInstaller
import com.example.expensetrackerandroidapp.navigation.ExpenseTrackerNavigation
import com.example.expensetrackerandroidapp.ui.components.AppUpdateDialog
import com.example.expensetrackerandroidapp.ui.theme.AppThemeManager
import com.example.expensetrackerandroidapp.ui.theme.ExpenseTrackerAndroidAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var notificationType by mutableStateOf<String?>(null)
    private var notificationReferenceId by mutableStateOf<String?>(null)

    private fun readNotificationIntent(intent: Intent?) {
        notificationType = intent?.getStringExtra("notification_type")
        notificationReferenceId =
            intent?.getStringExtra("notification_reference_id")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readNotificationIntent(intent)
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            Log.d("FCM_PERMISSION", "Notification permission granted: $isGranted")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ProfileRepository.initialize(applicationContext)
        readNotificationIntent(intent)
        TransactionRepository.initialize(applicationContext)
        GroupRepository.initialize(applicationContext)
        GroupExpenseRepository.initialize(applicationContext)
        GroupSettlementRepository.initialize(applicationContext)
        CategoryRepository.initialize(applicationContext)
        AppThemeManager.initialize(applicationContext)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val controller = WindowCompat.getInsetsController(
            window,
            window.decorView
        )

        controller.hide(
            WindowInsetsCompat.Type.statusBars() or
                    WindowInsetsCompat.Type.navigationBars()
        )

        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            val context = LocalContext.current

            var updateInfo by remember {
                mutableStateOf<AppUpdateInfo?>(null)
            }

            var isDownloading by remember {
                mutableStateOf(false)
            }

            var updateError by remember {
                mutableStateOf<String?>(null)
            }

            val updateScope = rememberCoroutineScope()

            // Check GitHub for a newer app version when the app starts.
            LaunchedEffect(Unit) {
                try {
                    val packageInfo = context.packageManager.getPackageInfo(
                        context.packageName,
                        0
                    )

                    val currentVersionCode =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            packageInfo.longVersionCode.toInt()
                        } else {
                            @Suppress("DEPRECATION")
                            packageInfo.versionCode
                        }

                    updateInfo = AppUpdateChecker.checkForUpdate(
                        currentVersionCode
                    )
                } catch (e: Exception) {
                    Log.e("APP_UPDATE", "Could not check for updates", e)
                }
            }

            ExpenseTrackerAndroidAppTheme {
                Box(modifier = Modifier.fillMaxSize()) {

                    ExpenseTrackerNavigation(
                        notificationType = notificationType,
                        notificationReferenceId = notificationReferenceId,
                        onNotificationHandled = {
                            notificationType = null
                            notificationReferenceId = null
                        }
                    )

                    updateInfo?.let { info ->
                        AppUpdateDialog(
                            updateInfo = info,
                            isDownloading = isDownloading,
                            onUpdateClick = {
                                if (!isDownloading) {
                                    updateScope.launch {
                                        isDownloading = true
                                        updateError = null

                                        try {
                                            val apkFile =
                                                AppUpdateInstaller.downloadApk(
                                                    context,
                                                    info.apkUrl
                                                )

                                            AppUpdateInstaller.installApk(
                                                context,
                                                apkFile
                                            )
                                        } catch (e: Exception) {
                                            Log.e(
                                                "APP_UPDATE",
                                                "Update download or installation failed",
                                                e
                                            )

                                            updateError =
                                                e.localizedMessage
                                                    ?: "Unable to download the update."
                                        } finally {
                                            isDownloading = false
                                        }
                                    }
                                }
                            },
                            onDismiss = {
                                updateInfo = null
                            }
                        )
                    }

                    updateError?.let { error ->
                        AlertDialog(
                            onDismissRequest = {
                                updateError = null
                            },
                            title = {
                                Text("Update Failed")
                            },
                            text = {
                                Text(error)
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        updateError = null
                                    }
                                ) {
                                    Text("OK")
                                }
                            }
                        )
                    }
                }
            }
        }

        // Request notification permission on Android 13+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }
}
