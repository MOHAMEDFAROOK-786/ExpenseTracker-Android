package com.example.expensetrackerandroidapp.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.GroupExpenseRepository
import com.example.expensetrackerandroidapp.data.GroupRepository
import com.example.expensetrackerandroidapp.data.ProfileRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.remote.AuthResponse
import com.example.expensetrackerandroidapp.data.remote.LoginRequest
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import com.example.expensetrackerandroidapp.data.remote.TokenManager
import com.example.expensetrackerandroidapp.ui.components.AuthTextField
import com.example.expensetrackerandroidapp.ui.components.PrimaryAuthButton
import kotlinx.coroutines.launch
import org.json.JSONObject
import com.google.firebase.messaging.FirebaseMessaging
import com.example.expensetrackerandroidapp.data.remote.FcmTokenRepository


@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var keepSignedIn by rememberSaveable { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val emailValid =
        android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    val passwordValid = password.length >= 8

    var passwordVisible by remember {
        mutableStateOf(false)
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp, vertical = 34.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Welcome Back 👋",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        Text(
            "Sign in to continue",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(34.dp))

        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                serverError = null
            },
            label = "Email Address",
            placeholder = "Enter your email",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            isError = submitted && !emailValid,
            supportingText = if (submitted && !emailValid)
                "Enter a valid email address" else null
        )

        Spacer(Modifier.height(18.dp))


        AuthTextField(
            value = password,
            onValueChange = {
                password = it
                serverError = null
            },
            label = "Password",
            placeholder = "Enter your password",
            keyboardOptions = KeyboardOptions(
                keyboardType = if (passwordVisible) {
                    KeyboardType.Text
                } else {
                    KeyboardType.Password
                }
            ),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            isError = submitted && !passwordValid,
            supportingText = if (submitted && !passwordValid)
                "Password must contain at least 8 characters" else null,
            trailingIcon = {
                IconButton(
                    onClick = {
                        passwordVisible = !passwordVisible
                    }
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Filled.Visibility
                        } else {
                            Icons.Filled.VisibilityOff
                        },
                        contentDescription = if (passwordVisible) {
                            "Hide password"
                        } else {
                            "Show password"
                        }
                    )
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = keepSignedIn,
                onCheckedChange = { keepSignedIn = it }
            )

            Text(
                "Keep me signed in",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.weight(1f))

            TextButton(
                onClick =onForgotPasswordClick
            ) {
                Text("Forgot Password?")
            }
        }

        if (serverError != null) {
            Text(
                text = serverError.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        PrimaryAuthButton(
            text = if (isLoading) "Signing in..." else "Login",
            enabled = !isLoading,
            onClick = {
                submitted = true
                serverError = null

                if (emailValid && passwordValid && !isLoading) {
                    scope.launch {
                        isLoading = true

                        try {
                            val api = RetrofitClient.getApiService(context)

                            val response = api.login(
                                LoginRequest(
                                    email = email.trim(),
                                    password = password
                                )
                            )

                            if (response.isSuccessful) {
                                val authResponse: AuthResponse? = response.body()

                                if (authResponse != null &&
                                    authResponse.token.isNotBlank()
                                ) {
                                    TokenManager.saveToken(
                                        context,
                                        authResponse.token
                                    )
                                    // Register Firebase token after successful login
                                    FirebaseMessaging.getInstance().token
                                        .addOnSuccessListener { firebaseToken ->
                                            scope.launch {
                                                FcmTokenRepository.registerToken(
                                                    context,
                                                    firebaseToken
                                                )
                                            }
                                        }
                                        .addOnFailureListener { exception ->
                                            exception.printStackTrace()
                                        }
                                    ProfileRepository.saveUserId(
                                        authResponse.userId
                                    )
                                    TransactionRepository.activateUser(
                                        authResponse.userId
                                    )

                                    GroupRepository.initialize(context)
                                    GroupExpenseRepository.initialize(context)

                                    ProfileRepository.update(
                                        name = authResponse.fullName,
                                        email = authResponse.email,
                                        phone = ProfileRepository.profile.value.phone
                                    )

                                    onLoginSuccess()
                                } else {
                                    serverError = "Invalid response received from server."
                                }
                            } else {
                                val errorText =
                                    response.errorBody()?.string()

                                val message = try {
                                    JSONObject(errorText ?: "")
                                        .optString(
                                            "message",
                                            "Login failed. Check your credentials."
                                        )
                                } catch (_: Exception) {
                                    "Login failed. Check your credentials."
                                }

                                serverError = message
                            }
                        } catch (_: Exception) {
                            serverError =
                                "Unable to connect to server. Check that Spring Boot is running."
                        } finally {
                            isLoading = false
                        }
                    }
                }
            }
        )

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Don't have an account?",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onRegisterClick) {
                Text("Register", fontWeight = FontWeight.Bold)
            }
        }
    }
}
