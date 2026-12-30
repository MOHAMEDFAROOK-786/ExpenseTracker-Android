package com.example.expensetrackerandroidapp.ui.screens.profile

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.ProfileRepository
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.example.expensetrackerandroidapp.ui.theme.AppThemeManager
import androidx.compose.runtime.collectAsState
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import com.example.expensetrackerandroidapp.data.remote.UpdateProfileRequest
import kotlinx.coroutines.launch
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit, onCategories: () -> Unit, onLogout: () -> Unit) {
    val profile by ProfileRepository.profile.collectAsState()
    val context = LocalContext.current
    val profileCardColor =
        if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
            Color.White
        } else {
            MaterialTheme.colorScheme.surface
        }
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }
    var profileLoadError by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            val response = RetrofitClient
                .getApiService(context)
                .getMyProfile()

            if (response.isSuccessful) {
                val user = response.body()

                if (user != null) {
                    ProfileRepository.update(
                        name = user.fullName,
                        email = user.email,
                        phone = user.phoneNumber,
                        upiId = user.upiId ?: ""
                    )
                }
            }
        } catch (exception: Exception) {
            profileLoadError = ApiErrorHandler.getErrorMessage(exception)

            // Keep the previously saved profile information if loading fails.
        }
    }
    val refreshProfile: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    val response = RetrofitClient
                        .getApiService(context)
                        .getMyProfile()

                    if (response.isSuccessful) {
                        val user = response.body()

                        if (user != null) {
                            ProfileRepository.update(
                                name = user.fullName,
                                email = user.email,
                                phone = user.phoneNumber,
                                upiId = user.upiId ?: ""
                            )
                            profileLoadError = ""
                        }
                    } else {
                        profileLoadError = "Unable to refresh profile"
                    }
                } catch (exception: Exception) {
                    profileLoadError =
                        ApiErrorHandler.getErrorMessage(exception)
                } finally {
                    isRefreshing = false
                }
            }
        }
    }
    val darkModeEnabled = AppThemeManager.isDarkMode
    var editing by remember { mutableStateOf(false) }
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var phone by remember(ProfileRepository.profile.collectAsState().value.phone) { mutableStateOf(
        ProfileRepository.profile.value.phone) }
    var upiId by remember(profile.upiId) {
        mutableStateOf(profile.upiId)
    }
    var error by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordMessage by remember { mutableStateOf("") }
    var isChangingPassword by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(successMessage) {
        if (successMessage.isNotBlank()) {
            delay(2000.milliseconds)
            successMessage = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { padding ->

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = refreshProfile,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            if (profileLoadError.isNotBlank()) {
                Text(
                    text = profileLoadError,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }
            Card(
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(
                    containerColor = profileCardColor
                )
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = Color.Blue, modifier = Modifier.size(50.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text(profile.name.firstOrNull()?.uppercase() ?: "U", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                    }
                    Column { Text(profile.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(profile.email, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = profileCardColor
                )
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Personal information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editing = !editing; error = "" }) { Text(if (editing) "Cancel" else "Edit") }
                    }
                    if (editing) {
                        OutlinedTextField(name, { name = it; error = "" }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(email, { email = it; error = "" }, label = { Text("Email address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() || c == '+' }.take(14) }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("UPI ID (Optional)") },
                            placeholder = { Text("example@oksbi") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = {
                                error = when {
                                    name.isBlank() -> "Name is required"
                                    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                                        "Enter a valid email address"
                                    phone.isBlank() -> "Phone number is required"
                                    else -> ""
                                }

                               // successMessage = "Successfully updated"

                                if (error.isEmpty()) {
                                    scope.launch {
                                        isSaving = true

                                        try {
                                            val response = RetrofitClient
                                                .getApiService(context)
                                                .updateMyProfile(
                                                    UpdateProfileRequest(
                                                        fullName = name.trim(),
                                                        email = email.trim(),
                                                        phoneNumber = phone.trim(),
                                                        upiId = upiId.trim().takeIf { it.isNotEmpty() }
                                                    )
                                                )

                                            if (response.isSuccessful) {
                                                val updatedUser = response.body()

                                                if (updatedUser != null) {
                                                    ProfileRepository.update(
                                                        name = updatedUser.fullName,
                                                        email = updatedUser.email,
                                                        phone = updatedUser.phoneNumber,
                                                        upiId = updatedUser.upiId ?: ""
                                                    )

                                                    name = updatedUser.fullName
                                                    email = updatedUser.email
                                                    phone = updatedUser.phoneNumber
                                                    upiId = updatedUser.upiId ?: ""

                                                    editing = false
                                                    successMessage = "Profile updated successfully"
                                                } else {
                                                    error = "Unable to read updated profile"
                                                }
                                            } else {
                                                error = when (response.code()) {
                                                    400 -> "Invalid profile information"
                                                    401, 403 -> "Session expired. Please log in again."
                                                    409 -> "This email address is already registered"
                                                    else -> "Profile update failed. Please try again."
                                                }
                                            }
                                        } catch (exception: Exception) {
                                            error = ApiErrorHandler.getErrorMessage(exception)
                                        } finally {
                                            isSaving = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isSaving
                        ) {
                            Text(if (isSaving) "Saving..." else "Save changes")

                        }

                    }
                    else {
                        ProfileLine("Name", profile.name)
                        ProfileLine("Email", profile.email)
                        ProfileLine("Phone", profile.phone.ifBlank { "Not added" })
                        ProfileLine("UPI ID", profile.upiId.ifBlank { "Not added" })
                    }
                    if (successMessage.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF2E7D32)
                        ) {
                            Text(
                                text = successMessage,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = profileCardColor
                )
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Appearance", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (darkModeEnabled) "Dark mode is enabled" else "Light mode is enabled",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = darkModeEnabled,
                            onCheckedChange = { AppThemeManager.setDarkMode(context, it) }
                        )
                    }
                    HorizontalDivider()
                    Text("Manage your income and expense categories", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onCategories, modifier = Modifier.fillMaxWidth()) { Text("Manage categories") }
                    OutlinedButton(onClick = { showPassword = true }, modifier = Modifier.fillMaxWidth()) { Text("Change password") }
                }
            }
            OutlinedButton(onClick = { confirmLogout = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Log out") }
//            Text("ExpensTrack • Frontend demo. Profile details are stored locally on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        }
    }
if (showPassword) AlertDialog(
    onDismissRequest = {
        if (!isChangingPassword) {
            showPassword = false
        }
    },
    title = {
        Text("Change password")
    },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = oldPassword,
                onValueChange = {
                    oldPassword = it
                    passwordMessage = ""
                },
                label = { Text("Current password") },
                singleLine = true,
                enabled = !isChangingPassword
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    passwordMessage = ""
                },
                label = { Text("New password") },
                singleLine = true,
                enabled = !isChangingPassword
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    passwordMessage = ""
                },
                label = { Text("Confirm new password") },
                singleLine = true,
                enabled = !isChangingPassword
            )

            if (passwordMessage.isNotBlank()) {
                Text(
                    passwordMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    },
    confirmButton = {
        TextButton(
            enabled = !isChangingPassword,
            onClick = {
                passwordMessage = when {
                    oldPassword.isBlank() ->
                        "Enter your current password"

                    newPassword.length < 8 ->
                        "New password must have at least 8 characters"

                    newPassword != confirmPassword ->
                        "New passwords do not match"

                    else -> ""
                }

                if (passwordMessage.isEmpty()) {
                    scope.launch {
                        isChangingPassword = true

                        try {
                            val response = RetrofitClient
                                .getApiService(context)
                                .changePassword(
                                    com.example.expensetrackerandroidapp.data.remote.ChangePasswordRequest(
                                        currentPassword = oldPassword,
                                        newPassword = newPassword
                                    )
                                )

                            if (response.isSuccessful) {
                                passwordMessage = ""
                                successMessage = "Password changed successfully"

                                oldPassword = ""
                                newPassword = ""
                                confirmPassword = ""

                                showPassword = false
                            } else {
                                passwordMessage = when (response.code()) {
                                    400 -> "Current password is incorrect or new password is invalid"
                                    401 -> "Session expired. Please log in again."
                                    403 -> "You don't have permission to perform this action."
                                    else -> "Password change failed. Please try again."
                                }
                            }

                        } catch (exception: Exception) {
                            passwordMessage =
                                ApiErrorHandler.getErrorMessage(exception)
                        } finally {
                            isChangingPassword = false
                        }
                    }
                }
            }
        ) {
            Text(
                if (isChangingPassword) "Changing..." else "Change password"
            )
        }
    },
    dismissButton = {
        TextButton(
            enabled = !isChangingPassword,
            onClick = {
                showPassword = false
                oldPassword = ""
                newPassword = ""
                confirmPassword = ""
                passwordMessage = ""
            }
        ) {
            Text("Close")
        }
    }
)
    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text("Log out?") },
        text = { Text("Return to the login screen?") },
        confirmButton = {
            TextButton(
                onClick = {
                    confirmLogout = false
                    com.example.expensetrackerandroidapp.data.remote.TokenManager.clearToken(context)
                    onLogout()
                }
            ) { Text("Log out") }
        },
        dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } }
    )
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
