package com.example.presentation.screens.auth

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.BuildConfig
import com.example.presentation.components.LoadingState
import com.example.presentation.components.AppAdaptiveFieldRow
import com.example.presentation.components.appFormWidth
import com.example.presentation.viewmodel.AppViewModel
import com.example.presentation.viewmodel.AuthUiState
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveScreenPadding
import com.example.ui.theme.responsiveTitleSizeSp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TestLoginAccount(
    val label: String,
    val emailOrPhone: String,
    val password: String
)

private val testLoginAccounts = listOf(
    TestLoginAccount("Kullanıcı", "batuhan@example.com", "Password123!"),
    TestLoginAccount("Admin", "admin@vibeup.local", "Password123!"),
    TestLoginAccount("Mekan Sahibi", "owner@vibeup.local", "Password123!")
)

@Composable
fun SplashScreen(
    viewModel: AppViewModel,
    onNavigate: (Boolean) -> Unit
) {
    var animateIcon by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        animateIcon = true
        viewModel.checkSession { isLoggedIn ->
            onNavigate(isLoggedIn)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_vibeup),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x6604092A),
                            Color(0x33020A24),
                            Color(0x8802081D)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = responsiveScreenPadding(), vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            AnimatedVisibility(
                visible = animateIcon,
                enter = fadeIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) +
                        scaleIn(initialScale = 0.6f)
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "VibeUp",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Meet. Move. Connect.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color.White.copy(alpha = 0.88f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    
    var emailOrPhoneError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val authState by viewModel.authState.collectAsState()
    val screenPadding = responsiveScreenPadding()

    LaunchedEffect(Unit) {
        val (savedRememberMe, savedLoginId) = viewModel.loadRememberMeLogin()
        rememberMe = savedRememberMe
        if (!savedLoginId.isNullOrBlank()) {
            emailOrPhone = savedLoginId
        }
    }

    // Real-time validation helper
    fun validate(): Boolean {
        var isValid = true
        val input = emailOrPhone.trim()
        
        if (input.isEmpty()) {
            emailOrPhoneError = "E-posta veya telefon alanı zorunludur."
            isValid = false
        } else if (input.contains("@")) {
            val res = com.example.domain.validation.EmailValidator.validate(input)
            emailOrPhoneError = res.errorMessage
            if (!res.isValid) isValid = false
        } else {
            val res = com.example.domain.validation.PhoneValidator.validate(input)
            emailOrPhoneError = res.errorMessage
            if (!res.isValid) isValid = false
        }

        val passRes = com.example.domain.validation.PasswordValidator.validate(password)
        passwordError = passRes.errorMessage
        if (!passRes.isValid) isValid = false

        return isValid
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .padding(screenPadding)
                .appFormWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Tekrar Hoş Geldiniz!",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = responsiveTitleSizeSp()
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Hesabınıza giriş yaparak sosyalleşmeye başlayın",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))

            // Error Message Card
            if (authState is AuthUiState.Error) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = (authState as AuthUiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // High Fidelity Inputs
            com.example.presentation.components.AppEmailOrPhoneField(
                value = emailOrPhone,
                onValueChange = {
                    emailOrPhone = it
                    if (emailOrPhoneError != null) {
                        emailOrPhoneError = null
                    }
                },
                label = "E-posta veya Telefon Numarası",
                placeholder = "ornek@mail.com veya 543 409 9475",
                errorText = emailOrPhoneError,
                leadingIcon = Icons.Default.Email,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            com.example.presentation.components.AppTextField(
                value = password,
                onValueChange = { 
                    password = it
                    if (passwordError != null) {
                        passwordError = null
                    }
                },
                label = "Şifre",
                errorText = passwordError,
                leadingIcon = Icons.Default.VpnKey,
                keyboardType = KeyboardType.Password,
                maxLength = 64,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it }
                )
                Text(
                    text = "Beni hatırla",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                )
            }

            if (BuildConfig.DEBUG) {
                TestLoginAccountsCard(
                    accounts = testLoginAccounts,
                    onSelect = { account ->
                        emailOrPhone = account.emailOrPhone
                        password = account.password
                        rememberMe = true
                        emailOrPhoneError = null
                        passwordError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
            }

            // Submit Button
            com.example.presentation.components.AppPrimaryButton(
                text = "Giriş Yap",
                onClick = { 
                    if (validate()) {
                        viewModel.loginUser(
                            emailOrPhone.trim(),
                            password,
                            rememberMe,
                            onLoginSuccess
                        )
                    }
                },
                isLoading = authState == AuthUiState.Loading,
                enabled = authState != AuthUiState.Loading,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation trigger to Register Screen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onNavigateToRegister() }
            ) {
                Text(
                    text = "Hesabınız yok mu? ",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                )
                Text(
                    text = "Kayıt Olun",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    viewModel: AppViewModel,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf("") }
    var avatarUploading by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var usernameAvailable by remember { mutableStateOf<Boolean?>(null) }
    val selectedInterests = remember { mutableStateListOf<String>() }
    val selectedPurposes = remember { mutableStateListOf<String>() }
    val authState by viewModel.authState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isLoading = authState == AuthUiState.Loading
    val contact = email.trim()
    val interests = listOf("Futbol", "Basketbol", "Voleybol", "Tenis", "Koşu", "Bisiklet", "Kamp", "SUP board", "Yüzme", "Doğa yürüyüşü", "Fitness", "Yoga", "Kahve buluşmaları", "Konser", "Festival", "Networking")
    val purposes = listOf("Etkinliklere katılmak istiyorum", "Yeni arkadaşlar edinmek istiyorum", "Spor grupları bulmak istiyorum", "Kamp/doğa aktiviteleri bulmak istiyorum", "Kendi etkinliğimi oluşturmak istiyorum", "Kulüp/topluluk takip etmek istiyorum")
    val compact = isCompactWidth()
    val screenPadding = responsiveScreenPadding()
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            avatarUploading = true
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                avatarUploading = false
                Toast.makeText(context, "Görsel okunamadı.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "profile-avatar.jpg"
            viewModel.uploadOnboardingAvatar(bytes, fileName) { result ->
                avatarUploading = false
                result.fold(
                    onSuccess = {
                        avatarUrl = it.avatarUrl
                        scope.launch { snackbarHostState.showSnackbar("Profil fotoğrafı yüklendi.") }
                    },
                    onFailure = {
                        scope.launch { snackbarHostState.showSnackbar(it.message ?: "Profil fotoğrafı yüklenemedi.") }
                    }
                )
            }
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        scope.launch { snackbarHostState.showSnackbar(if (granted) "Konum izni açıldı." else "Konum izni verilmedi, uygulama çalışmaya devam eder.") }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { snackbarHostState.showSnackbar(if (granted) "Bildirim izni açıldı." else "Bildirim izni verilmedi.") }
    }

    LaunchedEffect(username) {
        usernameAvailable = null
        if (Regex("^[A-Za-z0-9._]{3,20}$").matches(username)) {
            viewModel.checkUsername(username) { usernameAvailable = it.getOrNull() }
        }
    }

    fun validateAccount(): Boolean {
        formError = when {
            firstName.isBlank() -> "Ad boş olamaz."
            lastName.isBlank() -> "Soyad boş olamaz."
            email.isBlank() -> "E-posta zorunludur."
            !com.example.domain.validation.EmailValidator.validate(email).isValid -> "Geçerli bir e-posta girin."
            phone.isNotBlank() && !com.example.domain.validation.PhoneValidator.validate(phone).isValid -> "Geçerli bir telefon numarası girin."
            password.length < 8 -> "Şifre en az 8 karakter olmalı."
            confirmPassword != password -> "Şifre tekrarı eşleşmiyor."
            !acceptedTerms -> "KVKK ve kullanım şartlarını onaylamalısınız."
            else -> null
        }
        return formError == null
    }

    fun validateBasicProfile(): Boolean {
        val birthValidation = com.example.domain.validation.BirthDateValidator.validate(birthDate)
        formError = when {
            !Regex("^[A-Za-z0-9._]{3,20}$").matches(username) -> "Kullanıcı adı 3-20 karakter olmalı."
            usernameAvailable == false -> "Bu kullanıcı adı alınmış."
            !birthValidation.isValid -> birthValidation.errorMessage
            city.isBlank() -> "Şehir zorunlu."
            else -> null
        }
        return formError == null
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .padding(screenPadding)
                .appFormWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PersonAdd, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = when (step) {
                    1 -> "Hesabını oluştur"
                    2 -> "Kodunu doğrula"
                    3 -> "Profilini hazırla"
                    4 -> "İlgi alanların"
                    5 -> "VibeUp hedefin"
                    else -> "Son adım"
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.primary
            )
            Text("$step/6", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { step / 6f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(100.dp)))
            Spacer(Modifier.height(18.dp))

            val errorText = formError ?: (authState as? AuthUiState.Error)?.message
            if (!errorText.isNullOrBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(errorText, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            when (step) {
                1 -> {
                    if (compact) {
                        com.example.presentation.components.AppTextField(firstName, { firstName = it; formError = null }, "Ad", leadingIcon = Icons.Default.Badge, modifier = Modifier.padding(bottom = 14.dp))
                        com.example.presentation.components.AppTextField(lastName, { lastName = it; formError = null }, "Soyad", leadingIcon = Icons.Default.Badge, modifier = Modifier.padding(bottom = 14.dp))
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            com.example.presentation.components.AppTextField(firstName, { firstName = it; formError = null }, "Ad", leadingIcon = Icons.Default.Badge, modifier = Modifier.weight(1f))
                            com.example.presentation.components.AppTextField(lastName, { lastName = it; formError = null }, "Soyad", leadingIcon = Icons.Default.Badge, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    com.example.presentation.components.AppTextField(email, { email = it; formError = null }, "E-posta", leadingIcon = Icons.Default.Email, keyboardType = KeyboardType.Email, modifier = Modifier.padding(bottom = 14.dp))
                    com.example.presentation.components.AppPhoneField(
                        value = phone,
                        onValueChange = { phone = it; formError = null },
                        label = "Telefon",
                        placeholder = "543 409 9475",
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                    com.example.presentation.components.AppTextField(password, { password = it; formError = null }, "Şifre", leadingIcon = Icons.Default.VpnKey, keyboardType = KeyboardType.Password, modifier = Modifier.padding(bottom = 14.dp))
                    com.example.presentation.components.AppTextField(confirmPassword, { confirmPassword = it; formError = null }, "Şifre tekrar", leadingIcon = Icons.Default.Lock, keyboardType = KeyboardType.Password, modifier = Modifier.padding(bottom = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(acceptedTerms, { acceptedTerms = it; formError = null })
                        Text(
                            "KVKK ve kullanım şartlarını kabul ediyorum.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    com.example.presentation.components.AppPrimaryButton("Devam et", {
                        if (validateAccount()) {
                            viewModel.registerUser(firstName.trim(), lastName.trim(), email.trim(), com.example.domain.validation.PhoneValidator.normalize(phone), password, confirmPassword, acceptedTerms) { step = 2 }
                        }
                    }, isLoading = isLoading, enabled = !isLoading, modifier = Modifier.fillMaxWidth())
                }
                2 -> {
                    Text(
                        "E-posta doğrulama kodunu gir. Geliştirme ortamında kod: 123456",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    com.example.presentation.components.AppTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it; formError = null },
                        label = "Doğrulama kodu",
                        leadingIcon = Icons.Default.Password,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.padding(bottom = 16.dp),
                        valueFormatter = com.example.domain.validation.OtpInputFormatter::format
                    )
                    com.example.presentation.components.AppPrimaryButton("Doğrula", {
                        if (otpCode.length == 6) viewModel.verifyRegisterCode(contact, otpCode) { step = 3 } else formError = "6 haneli kodu girin."
                    }, isLoading = isLoading, enabled = !isLoading, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        viewModel.resendRegisterCode(contact) { result ->
                            scope.launch { snackbarHostState.showSnackbar(if (result.isSuccess) "Kod tekrar gönderildi." else result.exceptionOrNull()?.message ?: "Kod gönderilemedi.") }
                        }
                    }, enabled = !isLoading) { Text("Kodu tekrar gönder") }
                }
                3 -> {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUrl.isNotBlank()) {
                                AsyncImage(model = avatarUrl, contentDescription = "Profil fotoğrafı", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                            }
                        }
                        FilledTonalButton(onClick = { avatarPicker.launch("image/*") }, enabled = !avatarUploading) {
                            if (avatarUploading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.PhotoCamera, null)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (avatarUrl.isBlank()) "Fotoğraf ekle" else "Değiştir")
                        }
                    }
                    com.example.presentation.components.AppTextField(
                        value = username,
                        onValueChange = { username = it; formError = null },
                        label = "Kullanıcı adı",
                        errorText = if (usernameAvailable == true) "Uygun" else null,
                        leadingIcon = Icons.Default.AlternateEmail,
                        modifier = Modifier.padding(bottom = 14.dp),
                        valueFormatter = com.example.domain.validation.UsernameInputFormatter::format,
                        significantChar = com.example.domain.validation.UsernameInputFormatter::isSignificant
                    )
                    com.example.presentation.components.AppBirthDateField(
                        value = birthDate,
                        onValueChange = { birthDate = it; formError = null },
                        label = "Doğum tarihi",
                        placeholder = "1995-06-30",
                        leadingIcon = Icons.Default.Cake,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                    com.example.presentation.components.AppProvinceDistrictSelectRow(
                        province = city,
                        onProvinceChange = { city = it; formError = null },
                        district = district,
                        onDistrictChange = { district = it },
                        districtOptional = true,
                        provinceError = if (formError == "Şehir zorunlu.") formError else null,
                        useFilledStyle = true
                    )
                    Spacer(Modifier.height(16.dp))
                    com.example.presentation.components.AppPrimaryButton("Profili kaydet", {
                        if (validateBasicProfile()) {
                            val normalizedBirthDate = com.example.domain.validation.BirthDateInputFormatter.format(birthDate)
                            viewModel.updateOnboardingBasicProfile(username, normalizedBirthDate, city, district.ifBlank { null }, avatarUrl.ifBlank { null }) { if (it.isSuccess) step = 4 }
                        }
                    }, isLoading = isLoading, enabled = !isLoading, modifier = Modifier.fillMaxWidth())
                }
                4 -> {
                    Text("En az 3 seçim önerilir, istersen geçebilirsin.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        interests.forEach { item ->
                            FilterChip(
                                selected = item in selectedInterests,
                                onClick = { if (item in selectedInterests) selectedInterests.remove(item) else selectedInterests.add(item) },
                                label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton({ step = 5 }, modifier = Modifier.weight(1f)) { Text("Geç") }
                        Button({ viewModel.updateOnboardingInterests(selectedInterests.toList()) { step = 5 } }, modifier = Modifier.weight(1f)) { Text("Kaydet") }
                    }
                }
                5 -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        purposes.forEach { item ->
                            FilterChip(
                                selected = item in selectedPurposes,
                                onClick = { if (item in selectedPurposes) selectedPurposes.remove(item) else selectedPurposes.add(item) },
                                label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton({ step = 6 }, modifier = Modifier.weight(1f)) { Text("Geç") }
                        Button({ viewModel.updateOnboardingPreferences(selectedPurposes.toList()) { step = 6 } }, modifier = Modifier.weight(1f)) { Text("Kaydet") }
                    }
                }
                else -> {
                    Text("Konum ve bildirim izinlerini uygulama içinde daha sonra da açabilirsin.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    ListItem(
                        headlineContent = { Text("Konum") },
                        supportingContent = { Text("Yakındaki etkinlikleri daha iyi önerir.") },
                        leadingContent = { Icon(Icons.Default.MyLocation, null) },
                        trailingContent = {
                            FilledTonalButton(onClick = {
                                locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }) { Text("İzin ver") }
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Bildirimler") },
                        supportingContent = { Text("Mesaj, davet ve sosyal etkileşimleri kaçırmazsın.") },
                        leadingContent = { Icon(Icons.Default.Notifications, null) },
                        trailingContent = {
                            FilledTonalButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    scope.launch { snackbarHostState.showSnackbar("Bildirim izni zaten açık.") }
                                }
                            }) { Text("İzin ver") }
                        }
                    )
                    Spacer(Modifier.height(18.dp))
                    com.example.presentation.components.AppPrimaryButton("VibeUp'a başla", { viewModel.completeOnboarding(onRegisterSuccess) }, isLoading = isLoading, enabled = !isLoading, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(22.dp))
            if (step == 1) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onNavigateToLogin() }) {
                    Text("Zaten hesabınız var mı? ", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)))
                    Text("Giriş Yapın", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
                }
            } else {
                TextButton(onClick = { step = (step - 1).coerceAtLeast(1) }, enabled = !isLoading) { Text("Geri") }
            }
        }
    }
}

@Composable
private fun TestLoginAccountsCard(
    accounts: List<TestLoginAccount>,
    onSelect: (TestLoginAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Test hesapları (geliştirme)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Şifre: Password123!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            accounts.forEach { account ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(account) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = account.emailOrPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
