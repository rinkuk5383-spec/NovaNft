package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.CountryCodes
import com.example.data.model.CountryDialItem
import com.example.data.model.NovaCatalog
import com.example.data.model.RegistrationDraft
import com.example.data.remote.GoogleSignInButton
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.theme.AcidMint
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private val NovaPillGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF7BE8FF), Color(0xFFDFF7FF), Color(0xFFFFD8C2))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onSubmitRegistration: (RegistrationDraft?) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var isHindi by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authNotice by remember { mutableStateOf<String?>(null) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Sign Up state
    var signUpUsername by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var signUpConfirmPassword by remember { mutableStateOf("") }
    var signUpPasswordVisible by remember { mutableStateOf(false) }
    var signUpConfirmVisible by remember { mutableStateOf(false) }
    var selectedCountry by remember { mutableStateOf(CountryCodes.all.first()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var mobileNumber by remember { mutableStateOf("") }
    var signUpEmail by remember { mutableStateOf("") }
    var verificationCodeInput by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var otpCountdown by remember { mutableIntStateOf(0) }
    var referralCodeInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(otpCountdown) {
        if (otpCountdown > 0) {
            delay(1000L)
            otpCountdown -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header matching screenshot: NOVANFT logo + globe language icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_novanft_foreground),
                    contentDescription = "NOVANFT Logo",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "NOVANFT",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }
            IconButton(
                onClick = { showLanguageDialog = true },
                modifier = Modifier.testTag("auth_language_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = "Select language",
                    tint = TextPrimary
                )
            }
        }
        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                if (!isSignUpMode) {
                    // --- LOGIN VIEW (Screenshot 1) ---
                    Text(
                        text = if (isHindi) "स्वागत है" else "welcome",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(26.dp))

                    RequiredFieldLabel(
                        text = if (isHindi) "यूज़रनेम / ईमेल" else "Username / Email",
                        prefixStar = true,
                        starColor = NeonCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AuthOutlinedField(
                        value = loginIdentifier,
                        onValueChange = {
                            loginIdentifier = it
                            authError = null
                        },
                        placeholder = if (isHindi) "यूज़रनेम या ईमेल दर्ज करें" else "Please enter Username / Email",
                        keyboardType = KeyboardType.Email,
                        modifier = Modifier.testTag("login_identifier_input")
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    RequiredFieldLabel(
                        text = if (isHindi) "पासवर्ड" else "Password",
                        prefixStar = true,
                        starColor = NeonCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AuthOutlinedField(
                        value = loginPassword,
                        onValueChange = {
                            loginPassword = it
                            authError = null
                        },
                        placeholder = if (isHindi) "अपना पासवर्ड दर्ज करें" else "Please enter your password",
                        isPassword = true,
                        passwordVisible = loginPasswordVisible,
                        onTogglePassword = { loginPasswordVisible = !loginPasswordVisible },
                        modifier = Modifier.testTag("login_password_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showForgotPasswordDialog = true },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text(
                                text = if (isHindi) "पासवर्ड भूल गए?" else "Forgot Password?",
                                color = NeonCyan,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    AuthFeedbackBanner(error = authError, notice = authNotice)

                    Spacer(modifier = Modifier.height(14.dp))
                    GradientPillButton(
                        text = if (isHindi) "लॉग इन" else "Log in",
                        isLoading = isLoading,
                        onClick = {
                            if (loginIdentifier.isBlank() || loginPassword.length < 6) {
                                authError = if (isHindi) {
                                    "कृपया सही यूज़रनेम/ईमेल और कम से कम 6 अक्षरों का पासवर्ड दर्ज करें।"
                                } else {
                                    "Please enter your Username / Email and at least a 6-character password."
                                }
                            } else {
                                authError = null
                                isLoading = true
                                val draft = RegistrationDraft(
                                    username = loginIdentifier.trim().substringBefore("@"),
                                    email = if (loginIdentifier.contains("@")) loginIdentifier.trim() else null,
                                    passwordHash = NovaCatalog.hashPassword(loginPassword)
                                )
                                onSubmitRegistration(draft)
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            }
                        },
                        modifier = Modifier.testTag("login_submit_button")
                    )

                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHindi) "खाता नहीं है? " else "Don't have an account? ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isHindi) "साइन अप करें" else "Sign up",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan,
                            modifier = Modifier
                                .clickable {
                                    authError = null
                                    authNotice = null
                                    isSignUpMode = true
                                }
                                .padding(4.dp)
                                .testTag("switch_to_signup_link")
                        )
                    }
                } else {
                    // --- SIGN UP VIEW (Screenshot 2) ---
                    RequiredFieldLabel(
                        text = if (isHindi) "यूज़रनेम / ईमेल" else "Username / Email",
                        prefixStar = false,
                        starColor = CoralCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthOutlinedField(
                        value = signUpUsername,
                        onValueChange = {
                            signUpUsername = it
                            authError = null
                        },
                        placeholder = if (isHindi) "यूज़रनेम दर्ज करें" else "Please enter user name",
                        modifier = Modifier.testTag("signup_username_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    RequiredFieldLabel(
                        text = if (isHindi) "पासवर्ड" else "Password",
                        prefixStar = false,
                        starColor = CoralCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthOutlinedField(
                        value = signUpPassword,
                        onValueChange = {
                            signUpPassword = it
                            authError = null
                        },
                        placeholder = if (isHindi) "अपना पासवर्ड दर्ज करें" else "Please enter your password",
                        isPassword = true,
                        passwordVisible = signUpPasswordVisible,
                        onTogglePassword = { signUpPasswordVisible = !signUpPasswordVisible },
                        modifier = Modifier.testTag("signup_password_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isHindi) "पासवर्ड दोबारा दर्ज करें" else "Please re-enter your password",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthOutlinedField(
                        value = signUpConfirmPassword,
                        onValueChange = {
                            signUpConfirmPassword = it
                            authError = null
                        },
                        placeholder = if (isHindi) "पासवर्ड दोबारा दर्ज करें" else "Please re-enter your password",
                        isPassword = true,
                        passwordVisible = signUpConfirmVisible,
                        onTogglePassword = { signUpConfirmVisible = !signUpConfirmVisible },
                        modifier = Modifier.testTag("signup_confirm_password_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isHindi) "मोबाइल नंबर" else "Mobile no.",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = ObsidianVoid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                .clickable { showCountryPicker = true }
                                .testTag("country_code_selector")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = selectedCountry.shortLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Select country code",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AuthOutlinedField(
                            value = mobileNumber,
                            onValueChange = {
                                if (it.length <= 15) mobileNumber = it.filter { ch -> ch.isDigit() }
                            },
                            placeholder = if (isHindi) "मोबाइल नंबर दर्ज करें" else "Enter Mobile No.",
                            keyboardType = KeyboardType.Phone,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("signup_mobile_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    RequiredFieldLabel(
                        text = if (isHindi) "ईमेल" else "Email",
                        prefixStar = false,
                        starColor = CoralCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthOutlinedField(
                        value = signUpEmail,
                        onValueChange = {
                            signUpEmail = it
                            authError = null
                        },
                        placeholder = if (isHindi) "अपना ईमेल दर्ज करें" else "Please enter your email",
                        keyboardType = KeyboardType.Email,
                        modifier = Modifier.testTag("signup_email_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AuthOutlinedField(
                            value = verificationCodeInput,
                            onValueChange = {
                                verificationCodeInput = it.filter { ch -> ch.isDigit() }.take(6)
                                authError = null
                            },
                            placeholder = if (isHindi) "ईमेल वेरिफिकेशन कोड" else "Email verification code",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("signup_otp_input")
                        )
                        OutlinedButton(
                            onClick = {
                                if (!signUpEmail.contains("@") || !signUpEmail.contains(".")) {
                                    authError = if (isHindi) "पहले सही ईमेल दर्ज करें।" else "Enter a valid email before requesting verification code."
                                } else {
                                    val code = (100000..999999).random().toString()
                                    generatedOtp = code
                                    otpCountdown = 60
                                    authError = null
                                    authNotice = "Verification code sent to ${signUpEmail.trim()}: $code"
                                }
                            },
                            enabled = otpCountdown == 0,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AcidMint.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("get_verification_code_button")
                        ) {
                            Text(
                                text = if (otpCountdown > 0) "${otpCountdown}s" else if (isHindi) "प्राप्त करें" else "Get",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    RequiredFieldLabel(
                        text = if (isHindi) "रेफरल कोड" else "Referral code",
                        prefixStar = false,
                        starColor = CoralCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthOutlinedField(
                        value = referralCodeInput,
                        onValueChange = { referralCodeInput = it.uppercase().take(24) },
                        placeholder = if (isHindi) "रेफरल कोड दर्ज करें (वैकल्पिक)" else "Please enter your Referral Code",
                        modifier = Modifier.testTag("signup_referral_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    AuthFeedbackBanner(error = authError, notice = authNotice)

                    Spacer(modifier = Modifier.height(14.dp))
                    GradientPillButton(
                        text = if (isHindi) "साइन अप करें" else "Sign up",
                        isLoading = isLoading,
                        onClick = {
                            val err = validateSignUp(
                                username = signUpUsername,
                                pass = signUpPassword,
                                confirm = signUpConfirmPassword,
                                email = signUpEmail,
                                otpInput = verificationCodeInput,
                                expectedOtp = generatedOtp,
                                isHindi = isHindi
                            )
                            if (err != null) {
                                authError = err
                            } else {
                                authError = null
                                isLoading = true
                                val draft = RegistrationDraft(
                                    username = signUpUsername.trim(),
                                    email = signUpEmail.trim(),
                                    countryCode = selectedCountry.fullLabel,
                                    phoneNumber = mobileNumber.trim().takeIf { it.isNotBlank() },
                                    passwordHash = NovaCatalog.hashPassword(signUpPassword),
                                    referralCode = referralCodeInput.trim().takeIf { it.length >= 4 }
                                )
                                onSubmitRegistration(draft)
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            }
                        },
                        modifier = Modifier.testTag("signup_submit_button")
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHindi) "पहले से खाता है? " else "Have an account? ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isHindi) "लॉग इन करें" else "Log in",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan,
                            modifier = Modifier
                                .clickable {
                                    authError = null
                                    authNotice = null
                                    isSignUpMode = false
                                }
                                .padding(4.dp)
                                .testTag("switch_to_login_link")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
                    Text(
                        text = if (isHindi) "  या  " else "  OR  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
                }
                Spacer(modifier = Modifier.height(14.dp))

                GoogleSignInButton(
                    onAuthSuccess = {
                        onSubmitRegistration(null)
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> authError = msg }
                )
            }
        }
    }

    if (showCountryPicker) {
        var countryQuery by remember { mutableStateOf("") }
        val filteredCountries = remember(countryQuery) {
            val q = countryQuery.trim().lowercase()
            if (q.isBlank()) CountryCodes.all
            else CountryCodes.all.filter {
                it.name.lowercase().contains(q) || it.dialCode.lowercase().contains(q)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showCountryPicker = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (isHindi) "देश और डायल कोड चुनें" else "Select Country / Dial Code",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = countryQuery,
                    onValueChange = { countryQuery = it },
                    placeholder = { Text(if (isHindi) "देश या +कोड खोजें..." else "Search country or +code...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                    trailingIcon = {
                        if (countryQuery.isNotEmpty()) {
                            IconButton(onClick = { countryQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear country search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                        .testTag("country_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    items(filteredCountries, key = { "${it.name}_${it.dialCode}" }) { country ->
                        val active = country == selectedCountry
                        Surface(
                            color = if (active) ObsidianCard else ObsidianVoid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (active) NeonCyan else ObsidianBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedCountry = country
                                    showCountryPicker = false
                                }
                                .testTag("country_item_${country.name}_${country.dialCode}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(country.flag, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(country.name, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(country.dialCode, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                    if (active) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = AcidMint, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Select Language", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (!isHindi) ObsidianCard else ObsidianVoid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (!isHindi) NeonCyan else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                isHindi = false
                                showLanguageDialog = false
                            }
                    ) {
                        Text("English (Default)", color = TextPrimary, modifier = Modifier.padding(14.dp))
                    }
                    Surface(
                        color = if (isHindi) ObsidianCard else ObsidianVoid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isHindi) NeonCyan else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                isHindi = true
                                showLanguageDialog = false
                            }
                    ) {
                        Text("हिन्दी (Hindi)", color = TextPrimary, modifier = Modifier.padding(14.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = NeonCyan)
                }
            }
        )
    }

    if (showForgotPasswordDialog) {
        var resetEmail by remember { mutableStateOf(loginIdentifier) }
        var resetCode by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var sentCode by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            containerColor = ObsidianSurface,
            title = { Text(if (isHindi) "पासवर्ड रीसेट करें" else "Reset Password", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Registered Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = resetCode,
                            onValueChange = { resetCode = it.take(6) },
                            label = { Text("OTP Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val code = (100000..999999).random().toString()
                            sentCode = code
                        }) {
                            Text("Get", color = NeonCyan)
                        }
                    }
                    if (sentCode != null) {
                        Text("Verification code: $sentCode", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                    }
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password (6+ chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (sentCode != null && resetCode == sentCode && newPass.length >= 6) {
                            loginIdentifier = resetEmail
                            loginPassword = newPass
                            authNotice = "Password updated. Tap Log in to authenticate."
                            showForgotPasswordDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

private fun validateSignUp(
    username: String,
    pass: String,
    confirm: String,
    email: String,
    otpInput: String,
    expectedOtp: String?,
    isHindi: Boolean
): String? {
    if (username.trim().length < 2) {
        return if (isHindi) "कम से कम 2 अक्षरों का यूज़रनेम दर्ज करें।" else "Please enter a valid username (2+ characters)."
    }
    if (pass.length < 6) {
        return if (isHindi) "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।" else "Password must be at least 6 characters."
    }
    if (pass != confirm) {
        return if (isHindi) "दोनों पासवर्ड मेल नहीं खाते।" else "Passwords do not match."
    }
    if (!email.contains("@") || !email.contains(".")) {
        return if (isHindi) "सही ईमेल पता दर्ज करें।" else "Please enter a valid email address."
    }
    if (expectedOtp == null) {
        return if (isHindi) "कोड पाने के लिए 'Get' बटन दबाएं।" else "Tap 'Get' to receive your email verification code."
    }
    if (otpInput != expectedOtp) {
        return if (isHindi) "ईमेल वेरिफिकेशन कोड गलत है।" else "Email verification code does not match."
    }
    return null
}

@Composable
private fun RequiredFieldLabel(
    text: String,
    prefixStar: Boolean,
    starColor: Color
) {
    Text(
        text = buildAnnotatedString {
            if (prefixStar) {
                withStyle(SpanStyle(color = starColor, fontWeight = FontWeight.Bold)) {
                    append("* ")
                }
                append(text)
            } else {
                append(text)
                withStyle(SpanStyle(color = starColor, fontWeight = FontWeight.Bold)) {
                    append("*")
                }
            }
        },
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary
    )
}

@Composable
private fun AuthOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle password visibility",
                        tint = TextSecondary
                    )
                }
            }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianVoid,
            unfocusedContainerColor = ObsidianVoid,
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = ObsidianBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = NeonCyan
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun GradientPillButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(50))
            .background(NovaPillGradient)
            .clickable(enabled = !isLoading, onClick = onClick)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = ObsidianVoid,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = ObsidianVoid,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AuthFeedbackBanner(error: String?, notice: String?) {
    if (error != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = CoralCrimson.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CoralCrimson.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        ) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = CoralCrimson,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
    if (notice != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = AcidMint.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        ) {
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = AcidMint,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
