package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.GoogleSignInButton
import com.example.ui.theme.AcidMint
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private const val AUTHORIZED_ADMIN_EMAIL = "rinkuk5383@gmail.com"

@Composable
fun AdminAuthScreen(
    accessDeniedMessage: String?,
    onAdminOtpSuccess: (String) -> Unit,
    onGoogleAdminSuccess: () -> Unit,
    onClearDeniedAndSignOut: () -> Unit
) {
    var adminEmail by remember { mutableStateOf(AUTHORIZED_ADMIN_EMAIL) }
    var otpInput by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var noticeMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000L)
            countdown -= 1
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = NeonViolet.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("NOVANFT ADMIN", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("Standalone Governance Panel", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }

            if (accessDeniedMessage != null) {
                Surface(
                    color = CoralCrimson.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CoralCrimson.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(accessDeniedMessage, color = CoralCrimson, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onClearDeniedAndSignOut) {
                            Text("Sign Out Current Account", color = TextPrimary)
                        }
                    }
                }
            }

            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Admin OTP Verification", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        "Sign in directly via OTP without creating a Gmail account to manage users, NFTs, fees, and announcements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = adminEmail,
                        onValueChange = {
                            adminEmail = it
                            errorMsg = null
                        },
                        label = { Text("Authorized Admin Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_email_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = {
                                otpInput = it.filter { ch -> ch.isDigit() }.take(6)
                                errorMsg = null
                            },
                            placeholder = { Text("6-digit Admin OTP", color = TextMuted) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ObsidianVoid,
                                unfocusedContainerColor = ObsidianVoid,
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_otp_input")
                        )
                        OutlinedButton(
                            onClick = {
                                if (!adminEmail.trim().equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)) {
                                    errorMsg = "Only authorized admin ($AUTHORIZED_ADMIN_EMAIL) can request OTP."
                                } else {
                                    val code = (100000..999999).random().toString()
                                    generatedOtp = code
                                    countdown = 60
                                    errorMsg = null
                                    noticeMsg = "Admin OTP code: $code"
                                }
                            },
                            enabled = countdown == 0,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("admin_get_otp_button")
                        ) {
                            Text(if (countdown > 0) "${countdown}s" else "Get OTP", color = NeonCyan)
                        }
                    }

                    if (noticeMsg != null) {
                        Surface(color = AcidMint.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(noticeMsg!!, color = AcidMint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (errorMsg != null) {
                        Surface(color = CoralCrimson.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(errorMsg!!, color = CoralCrimson, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }

                    Button(
                        onClick = {
                            when {
                                !adminEmail.trim().equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) ->
                                    errorMsg = "Unauthorized admin email."
                                generatedOtp == null ->
                                    errorMsg = "Tap 'Get OTP' first to generate your admin code."
                                otpInput != generatedOtp ->
                                    errorMsg = "Admin OTP does not match."
                                else -> onAdminOtpSuccess(adminEmail.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_otp_login_button")
                    ) {
                        Text("Enter Admin Control Center", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
                Text("  OR CLOUD ADMIN SYNC  ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
            }

            GoogleSignInButton(
                onAuthSuccess = onGoogleAdminSuccess,
                onAuthError = { errorMsg = it }
            )
        }
    }
}
