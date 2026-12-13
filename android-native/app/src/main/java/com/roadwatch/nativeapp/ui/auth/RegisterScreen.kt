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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    
    val wards = listOf("A", "B", "C", "D", "E", "F North", "F South", "G North", "G South", "H East", "H West", "K East", "K West", "L", "M East", "M West", "N", "P North", "P South", "R Central", "R North", "R South", "S", "T")

    // Password strength calculation
    val passwordLengthScore = if (password.length >= 8) 1 else 0
    val passwordUpperScore = if (password.any { it.isUpperCase() }) 1 else 0
    val passwordNumberScore = if (password.any { it.isDigit() }) 1 else 0
    val passwordSpecialScore = if (password.any { !it.isLetterOrDigit() }) 1 else 0
    val passwordScore = passwordLengthScore + passwordUpperScore + passwordNumberScore + passwordSpecialScore
    
    val (strengthColor, strengthLabel, strengthProgress) = when (passwordScore) {
        1 -> Triple(RoadWatchTheme.colors.danger, "Weak", 0.25f)
        2 -> Triple(RoadWatchTheme.colors.warning, "Fair", 0.5f)
        3 -> Triple(Color(0xFFF97316), "Good", 0.75f)
        4 -> Triple(RoadWatchTheme.colors.success, "Strong", 1f)
        else -> Triple(Color.Transparent, "", 0f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoadWatchTheme.colors.page)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = RoadWatchTheme.colors.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RoadWatchTheme.colors.border),
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Create Account",
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoadWatchTheme.colors.textPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Join the civic movement today",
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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    placeholder = { Text("Jane Doe") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = RoadWatchTheme.colors.border,
                        focusedBorderColor = RoadWatchTheme.colors.primary
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                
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
                
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = ward,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ward") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = RoadWatchTheme.colors.border,
                            focusedBorderColor = RoadWatchTheme.colors.primary
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        wards.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    ward = selectionOption
                                    expanded = false
                                }
                            )
                        }
                    }
                }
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
                
                if (password.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LinearProgressIndicator(
                            progress = { strengthProgress },
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp),
                            color = strengthColor,
                            trackColor = RoadWatchTheme.colors.elevated
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strengthLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = strengthColor
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        viewModel.register(name, email, password, ward) { error ->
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
                        Text("Creating...")
                    } else {
                        Text("Create Account")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoadWatchTheme.colors.textSecondary
                    )
                    Text(
                        text = "Log in",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = RoadWatchTheme.colors.primary,
                        modifier = Modifier.clickable { onNavigateToLogin() }
                    )
                }
            }
        }
    }
}
