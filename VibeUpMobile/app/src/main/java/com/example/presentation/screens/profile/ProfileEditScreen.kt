package com.example.presentation.screens.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.presentation.components.AppAdaptiveFieldRow
import com.example.presentation.components.AppBirthDateField
import com.example.presentation.components.AppOutlinedField
import com.example.presentation.components.appFormWidth
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveHorizontalPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val user = currentUser ?: return

    var username by remember(user.id) { mutableStateOf(user.username) }
    var birthDate by remember(user.id) { mutableStateOf(user.birthDate) }
    var city by remember(user.id) { mutableStateOf(user.city) }
    var district by remember(user.id) { mutableStateOf(user.district) }
    var bio by remember(user.id) { mutableStateOf(user.bio) }
    var avatarUrl by remember(user.id) { mutableStateOf(user.avatarUrl) }
    var coverImageUrl by remember(user.id) { mutableStateOf(user.coverImageUrl) }
    val selectedInterests = remember(user.id) { mutableStateListOf<String>().also { it.addAll(user.interests) } }
    val selectedPurposes = remember(user.id) { mutableStateListOf<String>().also { it.addAll(user.purposePreferences) } }

    var avatarUploading by remember { mutableStateOf(false) }
    var coverUploading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var usernameAvailable by remember { mutableStateOf<Boolean?>(null) }
    var usernameChecking by remember { mutableStateOf(false) }

    val interests = listOf(
        "Futbol", "Basketbol", "Voleybol", "Tenis", "Koşu", "Bisiklet", "Kamp", "SUP board",
        "Yüzme", "Doğa yürüyüşü", "Fitness", "Yoga", "Kahve buluşmaları", "Konser", "Festival", "Networking"
    )
    val purposes = listOf(
        "Etkinliklere katılmak istiyorum", "Yeni arkadaşlar edinmek istiyorum", "Spor grupları bulmak istiyorum",
        "Kamp/doğa aktiviteleri bulmak istiyorum", "Kendi etkinliğimi oluşturmak istiyorum", "Kulüp/topluluk takip etmek istiyorum"
    )

    LaunchedEffect(username, user.username) {
        usernameAvailable = null
        if (!Regex("^[A-Za-z0-9._]{3,20}$").matches(username)) return@LaunchedEffect
        if (username.equals(user.username, ignoreCase = true)) {
            usernameAvailable = true
            return@LaunchedEffect
        }
        usernameChecking = true
        delay(450)
        viewModel.checkUsername(username) { result ->
            usernameChecking = false
            usernameAvailable = result.getOrNull()
        }
    }

    fun readImageBytes(uri: android.net.Uri, onReady: (ByteArray, String) -> Unit) {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                error = "Görsel okunamadı."
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "profile-image.jpg"
            onReady(bytes, fileName)
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        readImageBytes(uri) { bytes, fileName ->
            avatarUploading = true
            viewModel.uploadOnboardingAvatar(bytes, fileName) { result ->
                avatarUploading = false
                result.fold(
                    onSuccess = {
                        avatarUrl = it.avatarUrl
                        error = null
                    },
                    onFailure = { error = it.message ?: "Profil fotoğrafı yüklenemedi." }
                )
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        readImageBytes(uri) { bytes, fileName ->
            coverUploading = true
            viewModel.uploadCover(bytes, fileName) { result ->
                coverUploading = false
                result.fold(
                    onSuccess = {
                        coverImageUrl = it.coverImageUrl
                        error = null
                    },
                    onFailure = { error = it.message ?: "Kapak fotoğrafı yüklenemedi." }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profili Düzenle", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val birthValidation = com.example.domain.validation.BirthDateValidator.validate(birthDate)
                            error = when {
                                !Regex("^[A-Za-z0-9._]{3,20}$").matches(username) -> "Kullanıcı adı 3-20 karakter olmalı."
                                usernameAvailable == false -> "Bu kullanıcı adı kullanılamaz."
                                !birthValidation.isValid -> birthValidation.errorMessage
                                city.isBlank() -> "Şehir zorunlu."
                                selectedInterests.size < 3 -> "En az 3 ilgi alanı seç."
                                selectedPurposes.isEmpty() -> "En az 1 hedef seç."
                                else -> null
                            }
                            if (error != null) return@TextButton
                            saving = true
                            viewModel.saveProfileCompletion(
                                username = username,
                                birthDate = com.example.domain.validation.BirthDateInputFormatter.format(birthDate),
                                city = city,
                                district = district.ifBlank { null },
                                bio = bio,
                                interests = selectedInterests.toList(),
                                purposePreferences = selectedPurposes.toList(),
                                avatarUrl = avatarUrl.ifBlank { null }
                            ) { result ->
                                saving = false
                                result.fold(
                                    onSuccess = {
                                        Toast.makeText(context, "Profil güncellendi.", Toast.LENGTH_SHORT).show()
                                        onBackClick()
                                    },
                                    onFailure = { error = it.message ?: "Profil kaydedilemedi." }
                                )
                            }
                        },
                        enabled = !saving && !avatarUploading && !coverUploading
                    ) {
                        if (saving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Kaydet", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = responsiveHorizontalPadding(), vertical = 16.dp)
                .appFormWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (coverImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = coverImageUrl,
                        contentDescription = "Kapak",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { coverPicker.launch("image/*") }, enabled = !coverUploading) {
                        if (coverUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Kapak")
                    }
                    if (coverImageUrl.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.deleteCover { result ->
                                    result.fold(
                                        onSuccess = { coverImageUrl = "" },
                                        onFailure = { error = it.message }
                                    )
                                }
                            },
                            enabled = !coverUploading
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Kapağı kaldır", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = user.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { avatarPicker.launch("image/*") }, enabled = !avatarUploading) {
                        if (avatarUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (avatarUrl.isBlank()) "Fotoğraf yükle" else "Değiştir")
                    }
                    if (avatarUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                viewModel.deleteAvatar { result ->
                                    result.fold(
                                        onSuccess = { avatarUrl = "" },
                                        onFailure = { error = it.message }
                                    )
                                }
                            },
                            enabled = !avatarUploading
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fotoğrafı kaldır", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            AppOutlinedField(
                value = username,
                onValueChange = {
                    username = it
                    error = null
                },
                label = "Kullanıcı adı",
                errorText = if (usernameAvailable == false) "Bu kullanıcı adı alınmış." else null,
                supportingText = when {
                    usernameChecking -> "Kontrol ediliyor..."
                    usernameAvailable == true && !username.equals(user.username, ignoreCase = true) -> "Kullanıcı adı uygun."
                    else -> null
                },
                valueFormatter = com.example.domain.validation.UsernameInputFormatter::format,
                significantChar = com.example.domain.validation.UsernameInputFormatter::isSignificant
            )
            AppBirthDateField(
                value = birthDate,
                onValueChange = { birthDate = it; error = null },
                label = "Doğum tarihi",
                placeholder = "1995-06-30"
            )
            AppAdaptiveFieldRow(
                first = {
                    AppOutlinedField(value = city, onValueChange = { city = it; error = null }, label = "Şehir")
                },
                second = {
                    AppOutlinedField(value = district, onValueChange = { district = it }, label = "İlçe")
                }
            )
            AppOutlinedField(
                value = bio,
                onValueChange = { bio = it },
                label = "Bio",
                maxLength = 500,
                singleLine = false,
                minLines = 3,
                maxLines = 6
            )

            Text("İlgi alanları", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                interests.forEach { item ->
                    FilterChip(
                        selected = item in selectedInterests,
                        onClick = { if (item in selectedInterests) selectedInterests.remove(item) else selectedInterests.add(item) },
                        label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            Text("VibeUp hedefin", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                purposes.forEach { item ->
                    FilterChip(
                        selected = item in selectedPurposes,
                        onClick = { if (item in selectedPurposes) selectedPurposes.remove(item) else selectedPurposes.add(item) },
                        label = { Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
