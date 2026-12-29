
package com.example.expensetrackerandroidapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.GroupRepository
import com.example.expensetrackerandroidapp.data.GroupExpenseRepository
import com.example.expensetrackerandroidapp.data.CategoryRepository
import com.example.expensetrackerandroidapp.data.ProfileRepository
import com.example.expensetrackerandroidapp.navigation.ExpenseTrackerNavigation
import com.example.expensetrackerandroidapp.ui.theme.ExpenseTrackerAndroidAppTheme
import com.example.expensetrackerandroidapp.ui.theme.AppThemeManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.expensetrackerandroidapp.data.GroupSettlementRepository
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
            if (isGranted) {
                android.util.Log.d(
                    "FCM_PERMISSION",
                    "Notification permission granted"
                )
            } else {
                android.util.Log.d(
                    "FCM_PERMISSION",
                    "Notification permission denied"
                )
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load the saved user identity before loading account-specific data.
        ProfileRepository.initialize(applicationContext)
        readNotificationIntent(intent)
        TransactionRepository.initialize(applicationContext)
        GroupRepository.initialize(applicationContext)
        GroupExpenseRepository.initialize(applicationContext)
        GroupSettlementRepository.initialize(applicationContext)
        CategoryRepository.initialize(applicationContext)
        AppThemeManager.initialize(applicationContext)

        enableEdgeToEdge()

        // Enable immersive full-screen mode
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val controller = WindowCompat.getInsetsController(
            window,
            window.decorView
        )

        controller.hide(
            WindowInsetsCompat.Type.statusBars() or
                    WindowInsetsCompat.Type.navigationBars()
        )

        // Allow temporary system bars when swiping from screen edges
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            ExpenseTrackerAndroidAppTheme {
                ExpenseTrackerNavigation(
                    notificationType = notificationType,
                    notificationReferenceId = notificationReferenceId,
                    onNotificationHandled = {
                        notificationType = null
                        notificationReferenceId = null
                    }
                )
            }
        }

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(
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
