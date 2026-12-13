package com.roadwatch.nativeapp.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoadWatchTheme.colors.page)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = RoadWatchTheme.colors.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RoadWatchTheme.colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome Back",
                        style = MaterialTheme.typography.headlineLarge,
                        color = RoadWatchTheme.colors.textPrimary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "Log in to your Road Watch account",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoadWatchTheme.colors.textSecondary,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    if (errorMessage != null) {
                        Surface(
                            color = RoadWatchTheme.colors.danger.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, RoadWatchTheme.colors.danger.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Error",
                                    tint = RoadWatchTheme.colors.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoadWatchTheme.colors.danger
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        placeholder = { Text("you@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = RoadWatchTheme.colors.border,
                            focusedBorderColor = RoadWatchTheme.colors.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            val image = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = image, contentDescription = null, tint = RoadWatchTheme.colors.textMuted, modifier = Modifier.size(20.dp))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = RoadWatchTheme.colors.border,
                            focusedBorderColor = RoadWatchTheme.colors.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            viewModel.login(email, password) { error ->
                                isLoading = false
                                errorMessage = error
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.primary)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Signing in...")
                        } else {
                            Text("Sign In")
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Don't have an account? ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoadWatchTheme.colors.textSecondary
                        )
                        Text(
                            text = "Sign up",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoadWatchTheme.colors.primary,
                            modifier = Modifier.clickable { onNavigateToRegister() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = RoadWatchTheme.colors.border)
            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                color = RoadWatchTheme.colors.elevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Demo Credentials",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoadWatchTheme.colors.textMuted,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            modifier = Modifier.clickable {
                                email = "user@roadwatch.in"
                                password = "user@123"
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Citizen", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("user@roadwatch.in", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
                            Text("user@123", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
                        }
                        Column(
                            modifier = Modifier.clickable {
                                email = "admin@roadwatch.in"
                                password = "admin@123"
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Admin", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("admin@roadwatch.in", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
                            Text("admin@123", style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
