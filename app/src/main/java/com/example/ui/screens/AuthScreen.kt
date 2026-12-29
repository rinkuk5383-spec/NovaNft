package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.local.LocalNovaStore
import com.example.data.model.CountryCodes
import com.example.data.model.RegistrationDraft
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val NovaPillGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF7BE8FF), Color(0xFFDFF7FF), Color(0xFFFFD8C2))
)

/**
 * Pure existing-Gmail authentication screen.
 * No new email creation or password/SMS form — customers both register and log in
 * exclusively using their existing Gmail account via Google Sign-In.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    localStore: LocalNovaStore,
    initialReferralCode: String? = null,
    boundPrimaryEmail: String? = null,
    externalAuthError: String? = null,
    onClearExternalError: () -> Unit = {},
    onSubmitRegistration: (RegistrationDraft?) -> Unit,
    onLocalAuthSuccess: (String) -> Unit,
    onGoogleAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showOptionalProfileFields by remember { mutableStateOf(!initialReferralCode.isNullOrBlank()) }
    var isHindi by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Optional registration extras attached to the customer's existing Gmail account on first login
    var preferredUsername by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(CountryCodes.all.first()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var mobileNumber by remember { mutableStateOf("") }
    var referralCodeInput by remember { mutableStateOf(initialReferralCode?.trim()?.uppercase().orEmpty()) }

    LaunchedEffect(initialReferralCode) {
        val prefilledRef = initialReferralCode?.trim()?.uppercase()?.takeIf { it.length >= 4 }
        if (prefilledRef != null) {
            onSubmitRegistration(RegistrationDraft(referralCode = prefilledRef))
        }
    }

    fun signInWithExistingGmail() {
        authError = null
        onClearExternalError()
        val cleanUser = preferredUsername.trim().takeIf { it.length >= 2 }
        val cleanPhone = mobileNumber.trim().takeIf { it.length >= 7 }?.let { "${selectedCountry.dialCode}$it" }
        val cleanRef = referralCodeInput.trim().uppercase().takeIf { it.length >= 4 }
        val draft = if (cleanUser != null || cleanPhone != null || cleanRef != null) {
            RegistrationDraft(
                username = cleanUser,
                countryCode = selectedCountry.fullLabel,
                phoneNumber = cleanPhone,
                referralCode = cleanRef
            )
        } else {
            null
        }
        onSubmitRegistration(draft)
        isGoogleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleLoading = false
                onGoogleAuthSuccess()
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = { isGoogleLoading = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header: LUNANFT logo + Globe language selector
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
                    contentDescription = "LunaNFT Logo",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "LUNANFT",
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
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                // Single-Gmail Security Trust Badge
                Surface(
                    color = AcidMint.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = AcidMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHindi) {
                                "1-क्लिक फ़ोन Gmail लॉगिन • एक फ़ोन में कितनी भी ID बनाएं — कोई ID ब्लॉक नहीं होगी"
                            } else {
                                "1-Click Phone Gmail Login • Unlimited IDs on one phone — Zero Account Blocking"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (isHindi) "स्वागत है" else "Welcome to LunaNFT",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isHindi) {
                        "1 क्लिक में अपने फ़ोन में मौजूद किसी भी Gmail अकाउंट से लॉग इन या नई ID बनाएं। आप एक ही फ़ोन में जितनी चाहें उतनी ID चला सकते हैं — कोई ID ब्लॉक नहीं होगी।"
                    } else {
                        "Sign in or create a new ID in 1 tap using any Gmail account on your phone. Create and switch unlimited IDs on the same phone — IDs are never blocked."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (showOptionalProfileFields) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = if (isHindi) "नए यूज़र के लिए वैकल्पिक जानकारी (Gmail वही रहेगा)" else "Optional Details for New Registration",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            AuthOutlinedField(
                                value = preferredUsername,
                                onValueChange = { preferredUsername = it },
                                placeholder = if (isHindi) "प्रोफ़ाइल नाम / यूज़रनेम (वैकल्पिक)" else "Display Name / Username (Optional)",
                                modifier = Modifier.testTag("signup_username_input")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = selectedCountry.shortLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Select country code",
                                            tint = TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                AuthOutlinedField(
                                    value = mobileNumber,
                                    onValueChange = { if (it.length <= 15) mobileNumber = it.filter { ch -> ch.isDigit() } },
                                    placeholder = if (isHindi) "मोबाइल नंबर (वैकल्पिक)" else "Mobile No. (Optional)",
                                    keyboardType = KeyboardType.Phone,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("signup_mobile_input")
                                )
                            }
                            AuthOutlinedField(
                                value = referralCodeInput,
                                onValueChange = { referralCodeInput = it.uppercase().take(24) },
                                placeholder = if (isHindi) "रेफरल कोड (वैकल्पिक)" else "Referral Code (Optional)",
                                modifier = Modifier.testTag("signup_referral_input")
                            )
                        }
                    }
                }

                val displayError = authError ?: externalAuthError
                if (displayError != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CoralCrimson.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                GradientPillButton(
                    text = if (isHindi) "1-क्लिक फ़ोन Gmail से लॉग इन / नई ID बनाएं" else "1-Click Sign In with Phone Gmail",
                    isLoading = isGoogleLoading,
                    onClick = { signInWithExistingGmail() },
                    modifier = Modifier.testTag("google_sign_in_button")
                )

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showOptionalProfileFields) {
                            if (isHindi) "रेफरल कोड छिपाएँ" else "Hide referral / profile fields"
                        } else {
                            if (isHindi) "रेफरल कोड है? यहाँ दर्ज करें" else "Have a Referral Code? Add before login"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { showOptionalProfileFields = !showOptionalProfileFields }
                            .padding(8.dp)
                            .testTag("toggle_referral_fields_link")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Official 100% Real Platform, Anti-Fake Warning & Upcoming Own Blockchain Card
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .testTag("auth_official_trust_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "100% Real Official Platform",
                                tint = AcidMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) {
                                    "100% रियल ऑफिशियल NFT प्लेटफॉर्म • सावधान रहें"
                                } else {
                                    "100% Real Official NFT Platform • Stay Alert"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = AcidMint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isHindi) {
                                "यह NFT मार्केट का 100% रियल प्लेटफॉर्म है। हमें पता है हमारे नाम से बहुत सारे फेक प्रोजेक्ट आए हैं और आते रहेंगे — कृपया फेक ऐप्स व लिंक्स से सावधान रहें।"
                            } else {
                                "100% Real Official NFT Marketplace. We know many fake copycat projects have appeared in our name and will keep appearing — please stay alert and trust only the official LunaNFT app & website."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Surface(
                            color = AmberGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "🚀 जल्द ही हमारी खुद की ऑफिशियल ब्लॉकचेन (Own Blockchain) भी लॉन्च होने वाली है!"
                                } else {
                                    "🚀 Our Own Official Blockchain is launching soon! • जल्द ही हमारी खुद की ब्लॉकचेन भी लॉन्च होने वाली है!"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- Country Picker Sheet ----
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

    // ---- Language Dialog ----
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
}

@Composable
private fun AuthOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
            .height(56.dp)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = ObsidianVoid,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
