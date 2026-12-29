
package com.example.expensetrackerandroidapp.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.remote.RegisterRequest
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import com.example.expensetrackerandroidapp.ui.components.AuthTextField
import com.example.expensetrackerandroidapp.ui.components.PrimaryAuthButton
import kotlinx.coroutines.launch
import org.json.JSONObject
import androidx.compose.foundation.layout.imePadding
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onLoginClick: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    var submitted by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    var passwordVisible by rememberSaveable {
        mutableStateOf(false)
    }

    var confirmPasswordVisible by rememberSaveable {
        mutableStateOf(false)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val emailValid =
        android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    val phoneValid = phone.filter(Char::isDigit).length in 10..13
    val passwordValid = password.length >= 8
    val confirmValid = confirmPassword == password && confirmPassword.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            "Create Account",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(7.dp))
        Text(
            "Join us and start tracking",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(25.dp))

        AuthTextField(
            value = name,
            onValueChange = {
                name = it
                serverError = null
            },
            label = "Full Name",
            placeholder = "Enter your full name",
            isError = submitted && name.isBlank(),
            supportingText = if (submitted && name.isBlank())
                "Name is required" else null
        )

        Spacer(Modifier.height(13.dp))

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

        Spacer(Modifier.height(13.dp))

        AuthTextField(
            value = phone,
            onValueChange = {
                phone = it.filter(Char::isDigit).take(13)
                serverError = null
            },
            label = "Phone Number",
            placeholder = "Enter your phone number",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone
            ),
            isError = submitted && !phoneValid,
            supportingText = if (submitted && !phoneValid)
                "Enter a valid phone number" else null
        )

        Spacer(Modifier.height(13.dp))

        AuthTextField(
            value = password,
            onValueChange = {
                password = it
                serverError = null
            },
            label = "Password",
            placeholder = "Create a password",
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

        Spacer(Modifier.height(13.dp))

        AuthTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
            },
            label = "Confirm Password",
            placeholder = "Re-enter your password",
            keyboardOptions = KeyboardOptions(
                keyboardType = if (confirmPasswordVisible) {
                    KeyboardType.Text
                } else {
                    KeyboardType.Password
                }
            ),
            visualTransformation = if (confirmPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            isError = submitted && !confirmValid,
            supportingText = if (submitted && !confirmValid)
                "Passwords do not match" else null,
            trailingIcon = {
                IconButton(
                    onClick = {
                        confirmPasswordVisible = !confirmPasswordVisible
                    }
                ) {
                    Icon(
                        imageVector = if (confirmPasswordVisible) {
                            Icons.Filled.Visibility
                        } else {
                            Icons.Filled.VisibilityOff
                        },
                        contentDescription = if (confirmPasswordVisible) {
                            "Hide password"
                        } else {
                            "Show password"
                        }
                    )
                }
            }
        )

        if (serverError != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = serverError.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (successMessage != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = successMessage.orEmpty(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(22.dp))

        PrimaryAuthButton(
            text = if (isLoading) "Creating Account..." else "Create Account",
            enabled = !isLoading,
            onClick = {
                submitted = true
                serverError = null
                successMessage = null

                if (
                    name.isNotBlank() &&
                    emailValid &&
                    phoneValid &&
                    passwordValid &&
                    confirmValid &&
                    !isLoading
                ) {
                    scope.launch {
                        isLoading = true

                        try {
                            val api = RetrofitClient.getApiService(context)

                            val response = api.register(
                                RegisterRequest(
                                    fullName = name.trim(),
                                    email = email.trim(),
                                    phoneNumber = phone.trim(),
                                    password = password
                                )
                            )

                            if (response.isSuccessful) {
                                successMessage = "Registration successful!"

                                onRegisterSuccess()
                            } else {
                                val errorText =
                                    response.errorBody()?.string()

                                serverError = try {
                                    JSONObject(errorText ?: "")
                                        .optString(
                                            "message",
                                            "Registration failed. Please try again."
                                        )
                                } catch (exception: Exception) {
                                    "Registration failed. Please try again."
                                }
                            }
                        } catch (exception: Exception) {
                            serverError =
                                "Unable to connect to server. Check that Spring Boot is running."
                        } finally {
                            isLoading = false
                        }
                    }
                }
            }
        )

        Spacer(Modifier.height(15.dp))

        TextButton(
            onClick = onLoginClick,
            modifier = Modifier.align(
                androidx.compose.ui.Alignment.CenterHorizontally
            )
        ) {
            Text(
                "Already have an account?  Login",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
