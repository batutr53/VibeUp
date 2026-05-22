package com.example.presentation.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.presentation.components.LoadingState
import com.example.presentation.viewmodel.AppViewModel
import com.example.presentation.viewmodel.AuthUiState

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
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(
                visible = animateIcon,
                enter = fadeIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) +
                        scaleIn(initialScale = 0.6f)
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsKabaddi,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "AktifBul",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Spor, Etkinlik & Sosyal Mekan Rezervasyonu",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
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
    
    var emailOrPhoneError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val authState by viewModel.authState.collectAsState()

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
                .padding(24.dp)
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
                    fontWeight = FontWeight.Bold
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
            com.example.presentation.components.AppTextField(
                value = emailOrPhone,
                onValueChange = { 
                    emailOrPhone = it
                    if (emailOrPhoneError != null) {
                        // Clear on change
                        emailOrPhoneError = null
                    }
                },
                label = "E-posta veya Telefon Numarası",
                placeholder = "ornek@mail.com veya 0555...",
                errorText = emailOrPhoneError,
                leadingIcon = Icons.Default.Email,
                maxLength = 100,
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
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Submit Button
            com.example.presentation.components.AppPrimaryButton(
                text = "Giriş Yap",
                onClick = { 
                    if (validate()) {
                        viewModel.loginUser(emailOrPhone.trim(), password, onLoginSuccess)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: AppViewModel,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    
    var fullNameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val authState by viewModel.authState.collectAsState()

    // Client-side validator
    fun validate(): Boolean {
        var isValid = true

        val nameRes = com.example.domain.validation.FullNameValidator.validate(fullName)
        fullNameError = nameRes.errorMessage
        if (!nameRes.isValid) isValid = false

        val emailRes = com.example.domain.validation.EmailValidator.validate(email)
        emailError = emailRes.errorMessage
        if (!emailRes.isValid) isValid = false

        val phoneRes = com.example.domain.validation.PhoneValidator.validate(phone)
        phoneError = phoneRes.errorMessage
        if (!phoneRes.isValid) isValid = false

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
                .padding(24.dp)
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
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Aramıza Katılın!",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Bilgilerinizi girerek saniyeler içinde kaydolun",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))

            // Error Alert Card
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

            // Input Fields
            com.example.presentation.components.AppTextField(
                value = fullName,
                onValueChange = { 
                    fullName = it
                    if (fullNameError != null) fullNameError = null
                },
                label = "Ad Soyad",
                errorText = fullNameError,
                leadingIcon = Icons.Default.Badge,
                maxLength = 80,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            com.example.presentation.components.AppTextField(
                value = email,
                onValueChange = { 
                    email = it
                    if (emailError != null) emailError = null
                },
                label = "E-posta Adresi",
                errorText = emailError,
                leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email,
                maxLength = 100,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            com.example.presentation.components.AppTextField(
                value = phone,
                onValueChange = { 
                    // Sanitize input to allow user typing spaces but restrict max character values
                    phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }
                    if (phoneError != null) phoneError = null
                },
                label = "Telefon Numarası",
                placeholder = "0555 555 55 55",
                errorText = phoneError,
                leadingIcon = Icons.Default.Phone,
                keyboardType = KeyboardType.Phone,
                maxLength = 16,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            com.example.presentation.components.AppTextField(
                value = password,
                onValueChange = { 
                    password = it
                    if (passwordError != null) passwordError = null
                },
                label = "Şifre",
                errorText = passwordError,
                leadingIcon = Icons.Default.VpnKey,
                keyboardType = KeyboardType.Password,
                maxLength = 64,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Submit Button
            com.example.presentation.components.AppPrimaryButton(
                text = "Kayıt Ol",
                onClick = { 
                    if (validate()) {
                        val normalizedPhone = com.example.domain.validation.PhoneValidator.normalize(phone)
                        viewModel.registerUser(fullName, email.trim(), normalizedPhone, password, onRegisterSuccess)
                    }
                },
                isLoading = authState == AuthUiState.Loading,
                enabled = authState != AuthUiState.Loading,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation trigger to login Screen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onNavigateToLogin() }
            ) {
                Text(
                    text = "Zaten hesabınız var mı? ",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                )
                Text(
                    text = "Giriş Yapın",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
