package com.example.presentation.screens.social

import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.User
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveMediaHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val visibilityOptions = listOf(
    "Public" to "Herkes",
    "Followers" to "Takipçiler",
    "Friends" to "Arkadaşlar",
    "Private" to "Sadece ben"
)

private val messageOptions = listOf(
    "Everyone" to "Herkes",
    "Followers" to "Takipçiler",
    "Friends" to "Arkadaşlar",
    "Nobody" to "Hiç kimse"
)

private data class SelectedSocialMedia(
    val uri: Uri,
    val bytes: ByteArray,
    val fileName: String,
    val contentType: String
) {
    val isImage: Boolean get() = contentType.startsWith("image/")
    val type: String get() = if (contentType.startsWith("video/")) "Video" else "Image"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onCreated: () -> Unit
) {
    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsState()
    var text by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("Public") }
    var isSubmitting by remember { mutableStateOf(false) }
    var selectedMedia by remember { mutableStateOf<SelectedSocialMedia?>(null) }
    val scope = rememberCoroutineScope()
    val promptChips = listOf(
        "Etkinlikten bir an paylaş",
        "Bugün ne keşfettin?",
        "Katılımcı arıyorum",
        "Mekan önerisi"
    )
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            selectedMedia = readSelectedSocialMedia(context, uri)
        }
    }

    SocialEditorScaffold(
        title = "Yeni Gönderi",
        actionText = "Paylaş",
        canSubmit = (text.isNotBlank() || selectedMedia != null) && !isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            scope.launch {
                isSubmitting = true
                val upload = selectedMedia?.let { media ->
                    viewModel.uploadSocialMedia(media.bytes, media.fileName, media.contentType).getOrElse {
                        isSubmitting = false
                        Toast.makeText(context, it.message ?: "Medya yüklenemedi.", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
                viewModel.createPost(text.trim(), visibility, upload) { result ->
                    isSubmitting = false
                    result.fold(
                        onSuccess = {
                            Toast.makeText(context, "Gönderi paylaşıldı.", Toast.LENGTH_SHORT).show()
                            onCreated()
                        },
                        onFailure = { Toast.makeText(context, it.message ?: "Gönderi paylaşılamadı.", Toast.LENGTH_SHORT).show() }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AuthorRow(user = user)
            EditorHeroCard(
                icon = Icons.Default.Edit,
                title = "Profil akışında yayınla",
                body = "Düşünceni, etkinlik çağrını veya gün içindeki anını takipçilerinle paylaş."
            )
            VisibilitySelector(value = visibility, options = visibilityOptions, onChange = { visibility = it })
            PromptChipRow(
                prompts = promptChips,
                onPromptClick = { prompt ->
                    if (text.isBlank()) text = prompt else text = "$text\n$prompt"
                }
            )
            MediaPickerCard(
                selectedMedia = selectedMedia,
                onPick = { mediaPicker.launch("*/*") },
                onRemove = { selectedMedia = null }
            )
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.length <= 3000) text = it },
                        placeholder = { Text("Bugün ne oldu? Etkinlik anını, düşünceni veya duyurunu paylaş...") },
                        minLines = 8,
                        maxLines = 14,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${text.length}/3000",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (text.length > 2700) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = visibilityLabel(visibility),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            CapabilityRow()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStoryScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onCreated: () -> Unit
) {
    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsState()
    var text by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("Public") }
    var isSubmitting by remember { mutableStateOf(false) }
    var selectedMedia by remember { mutableStateOf<SelectedSocialMedia?>(null) }
    val scope = rememberCoroutineScope()
    val storyPrompts = listOf("Şu an buradayım", "Katılmak isteyen?", "Maç öncesi", "Kısa duyuru")
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            selectedMedia = readSelectedSocialMedia(context, uri)
        }
    }

    SocialEditorScaffold(
        title = "Yeni Hikaye",
        actionText = "Yayınla",
        canSubmit = (text.isNotBlank() || selectedMedia != null) && !isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            scope.launch {
                isSubmitting = true
                val upload = selectedMedia?.let { media ->
                    viewModel.uploadSocialMedia(media.bytes, media.fileName, media.contentType).getOrElse {
                        isSubmitting = false
                        Toast.makeText(context, it.message ?: "Medya yüklenemedi.", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
                viewModel.createStory(text.trim(), visibility, upload) { result ->
                    isSubmitting = false
                    result.fold(
                        onSuccess = {
                            Toast.makeText(context, "Hikaye 24 saat yayında.", Toast.LENGTH_SHORT).show()
                            onCreated()
                        },
                        onFailure = { Toast.makeText(context, it.message ?: "Hikaye yayınlanamadı.", Toast.LENGTH_SHORT).show() }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AuthorRow(user = user)
            VisibilitySelector(value = visibility, options = visibilityOptions, onChange = { visibility = it })
            PromptChipRow(
                prompts = storyPrompts,
                onPromptClick = { prompt ->
                    if (text.isBlank()) text = prompt else text = "$text $prompt"
                }
            )
            MediaPickerCard(
                selectedMedia = selectedMedia,
                onPick = { mediaPicker.launch("*/*") },
                onRemove = { selectedMedia = null }
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(responsiveMediaHeight() + 96.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (selectedMedia?.isImage == true) {
                            AsyncImage(
                                model = selectedMedia?.uri,
                                contentDescription = "Hikaye medyası",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        Text(
                            text.ifBlank { if (selectedMedia == null) "Hikayene kısa bir not yaz..." else "Medya hikayesi" },
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 30.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        OutlinedTextField(
                            value = text,
                            onValueChange = { if (it.length <= 1000) text = it },
                            placeholder = { Text("Metni buraya yaz") },
                            minLines = 4,
                            maxLines = 7,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }
            }
            SuggestionCard(
                icon = Icons.Default.AutoStories,
                title = "24 saatlik görünürlük",
                body = "Hikaye backend’de otomatik sona erme zamanı ile kaydedilir ve feed/story listesinde süresi dolunca görünmez."
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettingsScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val user = currentUser ?: return
    var draft by remember(user) { mutableStateOf(user) }
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gizlilik", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri") } },
                actions = {
                    TextButton(
                        enabled = !isSubmitting,
                        onClick = {
                            isSubmitting = true
                            viewModel.updatePrivacy(draft) { result ->
                                isSubmitting = false
                                result.fold(
                                    onSuccess = { Toast.makeText(context, "Gizlilik ayarları güncellendi.", Toast.LENGTH_SHORT).show() },
                                    onFailure = { Toast.makeText(context, it.message ?: "Ayarlar kaydedilemedi.", Toast.LENGTH_SHORT).show() }
                                )
                            }
                        }
                    ) { Text("Kaydet", fontWeight = FontWeight.Bold) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            PrivacySection(
                title = "Profil görünürlüğü",
                value = draft.profileVisibility,
                options = visibilityOptions,
                onChange = { draft = draft.copy(profileVisibility = it) }
            )
            PrivacySection(
                title = "Katıldığım etkinlikler",
                value = draft.joinedEventsVisibility,
                options = visibilityOptions,
                onChange = { draft = draft.copy(joinedEventsVisibility = it) }
            )
            PrivacySection(
                title = "Oluşturduğum etkinlikler",
                value = draft.createdEventsVisibility,
                options = visibilityOptions,
                onChange = { draft = draft.copy(createdEventsVisibility = it) }
            )
            PrivacySection(
                title = "Mesaj alabilenler",
                value = draft.messagePermission,
                options = messageOptions,
                onChange = { draft = draft.copy(messagePermission = it) }
            )
            SwitchRow(
                title = "Geçmiş etkinlikleri göster",
                checked = draft.showPastEvents,
                onCheckedChange = { draft = draft.copy(showPastEvents = it) }
            )
            SwitchRow(
                title = "Aktif etkinlikleri göster",
                checked = draft.showActiveEvents,
                onCheckedChange = { draft = draft.copy(showActiveEvents = it) }
            )
            PrivacySection(
                title = "Varsayılan gönderi görünürlüğü",
                value = draft.defaultPostVisibility,
                options = visibilityOptions,
                onChange = { draft = draft.copy(defaultPostVisibility = it) }
            )
            PrivacySection(
                title = "Varsayılan hikaye görünürlüğü",
                value = draft.defaultStoryVisibility,
                options = visibilityOptions,
                onChange = { draft = draft.copy(defaultStoryVisibility = it) }
            )
            SwitchRow(
                title = "Ortak etkinlikleri göster",
                checked = draft.showMutualEvents,
                onCheckedChange = { draft = draft.copy(showMutualEvents = it) }
            )
            SwitchRow(
                title = "Çevrimiçi durumunu göster",
                checked = draft.showOnlineStatus,
                onCheckedChange = { draft = draft.copy(showOnlineStatus = it) }
            )
            SwitchRow(
                title = "Okundu bilgisini göster",
                checked = draft.showReadReceipts,
                onCheckedChange = { draft = draft.copy(showReadReceipts = it) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SocialEditorScaffold(
    title: String,
    actionText: String,
    canSubmit: Boolean,
    onBackClick: () -> Unit,
    onSubmit: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri") } },
                actions = {
                    Button(
                        enabled = canSubmit,
                        onClick = onSubmit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(actionText, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        content = content
    )
}

@Composable
private fun EditorHeroCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PromptChipRow(prompts: List<String>, onPromptClick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        prompts.take(2).forEach { prompt ->
            Surface(
                onClick = { onPromptClick(prompt) },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = prompt,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun CapabilityRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            Icons.Default.Event to "Etkinlik",
            Icons.Default.PhotoCamera to "Medya",
            Icons.Default.Groups to "Kulüp"
        ).forEach { (icon, label) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun MediaPickerCard(
    selectedMedia: SelectedSocialMedia?,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Medya", fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (selectedMedia == null) "Fotoğraf veya video ekle" else "${selectedMedia.type} seçildi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onPick, shape = RoundedCornerShape(14.dp)) {
                    Text(if (selectedMedia == null) "Seç" else "Değiştir")
                }
            }
            if (selectedMedia != null) {
                if (selectedMedia.isImage) {
                    AsyncImage(
                        model = selectedMedia.uri,
                        contentDescription = selectedMedia.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(selectedMedia.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }
                TextButton(onClick = onRemove) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Medyayı kaldır")
                }
            }
        }
    }
}

private suspend fun readSelectedSocialMedia(
    context: android.content.Context,
    uri: Uri
): SelectedSocialMedia? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val contentType = resolver.getType(uri) ?: "image/jpeg"
    if (!contentType.startsWith("image/") && !contentType.startsWith("video/")) {
        return@withContext null
    }
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
    val fallbackName = if (contentType.startsWith("video/")) "story-video.mp4" else "social-image.jpg"
    val fileName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: fallbackName
    SelectedSocialMedia(uri = uri, bytes = bytes, fileName = fileName, contentType = contentType)
}

private fun visibilityLabel(value: String): String = visibilityOptions.firstOrNull { it.first == value }?.second ?: value

@Composable
private fun AuthorRow(user: User?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = user?.avatarUrl,
            contentDescription = user?.fullName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(user?.fullName ?: "VibeUp", fontWeight = FontWeight.ExtraBold)
            Text("Sosyal profilinde yayınlanacak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun VisibilitySelector(value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = value == option.first,
                onClick = { onChange(option.first) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                label = {
                    Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            )
        }
    }
}

@Composable
private fun PrivacySection(title: String, value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontWeight = FontWeight.ExtraBold)
            VisibilitySelector(value = value, options = options, onChange = onChange)
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontWeight = FontWeight.Bold)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SuggestionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
