

package com.example.expensetrackerandroidapp.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.example.expensetrackerandroidapp.data.remote.ForgotPasswordRequest
import com.example.expensetrackerandroidapp.data.remote.ResetPasswordRequest
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import com.example.expensetrackerandroidapp.data.remote.VerifyResetOtpRequest
import com.example.expensetrackerandroidapp.ui.components.AuthTextField
import com.example.expensetrackerandroidapp.ui.components.PrimaryAuthButton
import kotlinx.coroutines.launch


@Composable
fun ForgotPasswordScreen(
    onBackToLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(1) }
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var resetToken by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(25.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Forgot Password?",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(8.dp))

        Text(
            when (step) {
                1 -> "Enter your registered email to receive an OTP."
                2 -> "Enter the six-digit OTP sent to your email."
                else -> "Create your new password."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(28.dp))

        when (step) {
            1 -> {
                AuthTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        message = ""
                    },
                    label = "Email Address",
                    placeholder = "Enter your registered email",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    )
                )

                Spacer(Modifier.height(20.dp))

                PrimaryAuthButton(
                    text = if (isLoading) "Sending OTP..." else "Send OTP",
                    enabled = !isLoading,
                    onClick = {
                        val validEmail = android.util.Patterns.EMAIL_ADDRESS
                            .matcher(email.trim()).matches()

                        if (!validEmail) {
                            message = "Enter a valid email address."
                            isError = true
                            return@PrimaryAuthButton
                        }

                        scope.launch {
                            isLoading = true
                            message = ""

                            try {
                                val response = RetrofitClient
                                    .getApiService(context)
                                    .forgotPassword(
                                        ForgotPasswordRequest(email.trim())
                                    )

                                if (response.isSuccessful) {
                                    step = 2
                                    message = "If the account exists, an OTP has been sent."
                                    isError = false
                                } else {
                                    message = "Unable to send OTP. Please try again."
                                    isError = true
                                }
                            } catch (e: Exception) {
                                message = "Unable to connect to server."
                                isError = true
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                )
            }

            2 -> {
                AuthTextField(
                    value = otp,
                    onValueChange = {
                        otp = it.filter(Char::isDigit).take(6)
                        message = ""
                    },
                    label = "Six-digit OTP",
                    placeholder = "Enter OTP",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    )
                )

                Spacer(Modifier.height(20.dp))

                PrimaryAuthButton(
                    text = if (isLoading) "Verifying..." else "Verify OTP",
                    enabled = !isLoading,
                    onClick = {
                        if (otp.length != 6) {
                            message = "Enter the complete six-digit OTP."
                            isError = true
                            return@PrimaryAuthButton
                        }

                        scope.launch {
                            isLoading = true
                            message = ""

                            try {
                                val response = RetrofitClient
                                    .getApiService(context)
                                    .verifyResetOtp(
                                        VerifyResetOtpRequest(email.trim(), otp)
                                    )

                                if (response.isSuccessful) {
                                    val body = response.body()
                                    if (body != null &&
                                        body.resetToken.isNotBlank()
                                    ) {
                                        resetToken = body.resetToken
                                        step = 3
                                        message = "OTP verified successfully."
                                        isError = false
                                    } else {
                                        message = "Invalid server response."
                                        isError = true
                                    }
                                } else {
                                    message = "Invalid or expired OTP."
                                    isError = true
                                }
                            } catch (e: Exception) {
                                message = "Unable to connect to server."
                                isError = true
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                )
            }

            3 -> {
                AuthTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        message = ""
                    },
                    label = "New Password",
                    placeholder = "Enter new password",
                    visualTransformation = PasswordVisualTransformation()
                )

                Spacer(Modifier.height(16.dp))

                AuthTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        message = ""
                    },
                    label = "Confirm Password",
                    placeholder = "Confirm new password",
                    visualTransformation = PasswordVisualTransformation()
                )

                Spacer(Modifier.height(20.dp))

                PrimaryAuthButton(
                    text = if (isLoading) "Resetting..." else "Reset Password",
                    enabled = !isLoading,
                    onClick = {
                        when {
                            newPassword.length < 8 -> {
                                message = "Password must contain at least 8 characters."
                                isError = true
                            }
                            newPassword != confirmPassword -> {
                                message = "Passwords do not match."
                                isError = true
                            }
                            else -> {
                                scope.launch {
                                    isLoading = true
                                    message = ""

                                    try {
                                        val response = RetrofitClient
                                            .getApiService(context)
                                            .resetPassword(
                                                ResetPasswordRequest(
                                                    email.trim(),
                                                    resetToken,
                                                    newPassword
                                                )
                                            )

                                        if (response.isSuccessful) {
                                            message = "Password reset successfully. Please log in."
                                            isError = false
                                            step = 4
                                        } else {
                                            message = "Unable to reset password. Please try again."
                                            isError = true
                                        }
                                    } catch (e: Exception) {
                                        message = "Unable to connect to server."
                                        isError = true
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        }
                    }
                )
            }

            4 -> {
                PrimaryAuthButton(
                    text = "Back to Login",
                    onClick = onBackToLogin
                )
            }
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = message,
                color = if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(Modifier.height(20.dp))

        if (step != 4) {
            TextButton(
                onClick = onBackToLogin,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Back to Login")
            }
        }
    }
}
