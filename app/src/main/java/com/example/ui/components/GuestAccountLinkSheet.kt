package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.firebase.findActivity
import com.example.firebase.linkGuestWithEmailPassword
import com.example.firebase.linkGuestWithGoogle
import com.example.firebase.linkGuestWithPhoneOtp
import com.example.firebase.sendPhoneVerificationCode
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private enum class LinkMethodTab(val label: String) {
    GOOGLE("Google"),
    EMAIL("Email"),
    PHONE("Phone")
}

/**
 * Bottom sheet allowing an anonymous Guest user to link their session to a permanent
 * Google, Email/Password, or Phone OTP credential via FirebaseAuth `linkWithCredential`.
 * Explicitly catches FirebaseAuthUserCollisionException and offers signing into the existing account.
 */
@Composable
fun GuestAccountLinkSheet(
    onLinkedSuccess: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context.findActivity() ?: context) }

    var activeTab by remember { mutableStateOf(LinkMethodTab.GOOGLE) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var collisionMessage by remember { mutableStateOf<String?>(null) }
    var collisionSignInAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Email state
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Phone state (+91 default)
    var countryCode by remember { mutableStateOf("+91") }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    IosBottomSheet(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = "Link Account",
        subtitle = "Preserve your Charya history, Pro trial, and cloud backup across devices."
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IosSegmentedControl(
                options = LinkMethodTab.entries.map { it.label },
                selectedOption = activeTab.label,
                onSelect = { label ->
                    haptics.select()
                    activeTab = LinkMethodTab.entries.firstOrNull { it.label == label } ?: activeTab
                    errorMessage = null
                    infoMessage = null
                    collisionMessage = null
                    collisionSignInAction = null
                },
                testTagPrefix = "guest_link_tab"
            )

            val activeError = errorMessage
            if (!activeError.isNullOrBlank()) {
                Text(
                    text = activeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(vc.red.copy(alpha = 0.12f))
                        .padding(12.dp)
                        .testTag("guest_link_error_text")
                )
            }

            val activeInfo = infoMessage
            if (!activeInfo.isNullOrBlank()) {
                Text(
                    text = activeInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.green,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(vc.green.copy(alpha = 0.12f))
                        .padding(12.dp)
                )
            }

            // Explicit FirebaseAuthUserCollisionException recovery banner
            val activeCollision = collisionMessage
            if (!activeCollision.isNullOrBlank() && collisionSignInAction != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.amber.copy(alpha = 0.14f))
                        .border(BorderStroke(1.dp, vc.amber.copy(alpha = 0.5f)), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                        .testTag("guest_link_collision_card"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = vc.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Account Already Exists",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                    }
                    Text(
                        text = activeCollision,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.foreground.copy(alpha = 0.8f)
                    )
                    PrimaryAccentButton(
                        text = "Sign In to Existing Account",
                        enabled = !isLoading,
                        onClick = {
                            haptics.select()
                            isLoading = true
                            collisionSignInAction?.invoke()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_link_sign_in_existing_button")
                    )
                }
            }

            when (activeTab) {
                LinkMethodTab.GOOGLE -> {
                    Text(
                        text = "Connect your Google account to keep all local progress synced safely in the cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    PrimaryAccentButton(
                        text = if (isLoading) "Linking Google…" else "Link with Google",
                        icon = Icons.Filled.AccountCircle,
                        enabled = !isLoading,
                        onClick = {
                            haptics.tap()
                            errorMessage = null
                            collisionMessage = null
                            collisionSignInAction = null
                            isLoading = true
                            linkGuestWithGoogle(
                                context = context,
                                credentialManager = credentialManager,
                                onSuccess = {
                                    isLoading = false
                                    haptics.success()
                                    onLinkedSuccess("Google account linked! Cloud backup is now active.")
                                },
                                onCollision = { msg, signInExisting ->
                                    isLoading = false
                                    haptics.warning()
                                    collisionMessage = msg
                                    collisionSignInAction = signInExisting
                                },
                                onError = { msg ->
                                    isLoading = false
                                    haptics.warning()
                                    errorMessage = msg
                                },
                                onCancelled = {
                                    isLoading = false
                                },
                                scope = scope
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_link_google_button")
                    )
                }

                LinkMethodTab.EMAIL -> {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = vc.accent,
                            unfocusedBorderColor = vc.border,
                            focusedTextColor = vc.foreground,
                            unfocusedTextColor = vc.foreground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_link_email_input")
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Create password (6+ chars)") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = vc.muted
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = vc.accent,
                            unfocusedBorderColor = vc.border,
                            focusedTextColor = vc.foreground,
                            unfocusedTextColor = vc.foreground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_link_password_input")
                    )

                    PrimaryAccentButton(
                        text = if (isLoading) "Linking Email…" else "Link Email & Password",
                        icon = Icons.Filled.Email,
                        enabled = !isLoading,
                        onClick = {
                            haptics.tap()
                            errorMessage = null
                            collisionMessage = null
                            collisionSignInAction = null
                            isLoading = true
                            linkGuestWithEmailPassword(
                                emailRaw = emailInput,
                                password = passwordInput,
                                onSuccess = {
                                    isLoading = false
                                    haptics.success()
                                    onLinkedSuccess("Email linked! Cloud backup is now active.")
                                },
                                onCollision = { msg, signInExisting ->
                                    isLoading = false
                                    haptics.warning()
                                    collisionMessage = msg
                                    collisionSignInAction = signInExisting
                                },
                                onError = { msg ->
                                    isLoading = false
                                    haptics.warning()
                                    errorMessage = msg
                                },
                                scope = scope
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_link_email_submit_button")
                    )
                }

                LinkMethodTab.PHONE -> {
                    if (verificationId == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = countryCode,
                                onValueChange = { if (it.length <= 5) countryCode = it },
                                label = { Text("Code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = vc.accent,
                                    unfocusedBorderColor = vc.border,
                                    focusedTextColor = vc.foreground,
                                    unfocusedTextColor = vc.foreground
                                ),
                                modifier = Modifier.weight(0.32f)
                            )
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { next ->
                                    val digits = next.filter { it.isDigit() }
                                    if (digits.length <= 12) phoneInput = digits
                                },
                                label = { Text("10-digit phone number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = vc.accent,
                                    unfocusedBorderColor = vc.border,
                                    focusedTextColor = vc.foreground,
                                    unfocusedTextColor = vc.foreground
                                ),
                                modifier = Modifier
                                    .weight(0.68f)
                                    .testTag("guest_link_phone_input")
                            )
                        }

                        Text(
                            text = "SMS/OTP verification is on the way. Google and Email linking are active now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )

                        PrimaryAccentButton(
                            text = if (isLoading) "Sending OTP…" else "Send Verification Code",
                            icon = Icons.Filled.PhoneAndroid,
                            enabled = !isLoading,
                            onClick = {
                                haptics.tap()
                                val cleanDigits = phoneInput.filter { it.isDigit() }
                                if (cleanDigits.length < 10) {
                                    errorMessage = "Enter a valid 10-digit phone number."
                                    return@PrimaryAccentButton
                                }
                                val formatted = "${countryCode.trim().ifBlank { "+91" }}$cleanDigits"
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                sendPhoneVerificationCode(
                                    context = context,
                                    phoneNumberRaw = formatted,
                                    resendToken = null,
                                    onCodeSent = { verId, token ->
                                        isLoading = false
                                        verificationId = verId
                                        resendToken = token
                                        resendCooldown = 30
                                        infoMessage = "6-digit code sent to $formatted"
                                    },
                                    onAutoVerified = {
                                        isLoading = false
                                        onLinkedSuccess("Phone verified and synced!")
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_link_send_otp_button")
                        )
                    } else {
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { next ->
                                val digits = next.filter { it.isDigit() }
                                if (digits.length <= 6) otpInput = digits
                            },
                            label = { Text("6-digit OTP code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = vc.accent,
                                unfocusedBorderColor = vc.border,
                                focusedTextColor = vc.foreground,
                                unfocusedTextColor = vc.foreground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_link_otp_input")
                        )

                        PrimaryAccentButton(
                            text = if (isLoading) "Linking Phone…" else "Verify & Link Phone",
                            enabled = !isLoading && otpInput.length == 6,
                            onClick = {
                                haptics.tap()
                                val verId = verificationId ?: return@PrimaryAccentButton
                                errorMessage = null
                                collisionMessage = null
                                collisionSignInAction = null
                                isLoading = true
                                linkGuestWithPhoneOtp(
                                    verificationId = verId,
                                    otpCode = otpInput,
                                    onSuccess = {
                                        isLoading = false
                                        haptics.success()
                                        onLinkedSuccess("Phone number linked! Cloud backup is active.")
                                    },
                                    onCollision = { msg, signInExisting ->
                                        isLoading = false
                                        haptics.warning()
                                        collisionMessage = msg
                                        collisionSignInAction = signInExisting
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        haptics.warning()
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_link_verify_otp_button")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isLoading) {
                                        verificationId = null
                                        otpInput = ""
                                        resendCooldown = 0
                                    }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Edit Number",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.muted
                                )
                            }
                            val canResend = !isLoading && resendCooldown == 0
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = canResend) {
                                        val formatted = "${countryCode.trim().ifBlank { "+91" }}${phoneInput.filter { it.isDigit() }}"
                                        isLoading = true
                                        sendPhoneVerificationCode(
                                            context = context,
                                            phoneNumberRaw = formatted,
                                            resendToken = resendToken,
                                            onCodeSent = { verId, token ->
                                                isLoading = false
                                                verificationId = verId
                                                resendToken = token
                                                resendCooldown = 30
                                                infoMessage = "New code sent."
                                            },
                                            onAutoVerified = {
                                                isLoading = false
                                                onLinkedSuccess("Phone verified and synced!")
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                errorMessage = msg
                                            },
                                            scope = scope
                                        )
                                    }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (resendCooldown > 0) "Resend in ${resendCooldown}s" else "Resend OTP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (canResend) vc.accent else vc.muted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
