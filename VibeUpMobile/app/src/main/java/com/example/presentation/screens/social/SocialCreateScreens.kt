package com.example.presentation.screens.social

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.User
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val visibilityOptions = listOf(
    "Public" to "Herkes",
    "Followers" to "Takipciler",
    "Friends" to "Arkadaslar",
    "Private" to "Sadece ben"
)

private val messageOptions = listOf(
    "Everyone" to "Herkes",
    "Followers" to "Takipciler",
    "Friends" to "Arkadaslar",
    "Nobody" to "Hic kimse"
)

private data class SelectedSocialMedia(
    val uri: Uri,
    val bytes: ByteArray,
    val fileName: String,
    val contentType: String
) {
    val isImage: Boolean get() = contentType.startsWith("image/")
    val isVideo: Boolean get() = contentType.startsWith("video/")
    val type: String get() = if (isVideo) "Video" else "Gorsel"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onCreated: () -> Unit
) {
    val context = LocalContext.current
    val draftPreferences = remember { context.getSharedPreferences("social_composer", android.content.Context.MODE_PRIVATE) }
    val user by viewModel.currentUser.collectAsState()
    var text by remember { mutableStateOf(draftPreferences.getString("post_text", "").orEmpty()) }
    var visibility by remember { mutableStateOf("Public") }
    var isSubmitting by remember { mutableStateOf(false) }
    var selectedMedia by remember { mutableStateOf<List<SelectedSocialMedia>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val prompts = listOf("Etkinlikten bir an", "Katilimci ariyorum", "Mekan onerisi", "Bugun kesfettim")
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        scope.launch {
            selectedMedia = uris.take(10).mapNotNull { readSelectedSocialMedia(context, it) }
        }
    }

    SocialEditorScaffold(
        title = "Gonderi",
        actionText = "Paylas",
        canSubmit = (text.isNotBlank() || selectedMedia.isNotEmpty()) && !isSubmitting,
        isSubmitting = isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            scope.launch {
                isSubmitting = true
                val uploads = mutableListOf<com.example.domain.model.SocialMediaUpload>()
                selectedMedia.forEach { media ->
                    uploads += viewModel.uploadSocialMedia(media.bytes, media.fileName, media.contentType).getOrElse {
                        isSubmitting = false
                        Toast.makeText(context, it.message ?: "Medya yuklenemedi.", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
                viewModel.createPost(text.trim(), visibility, uploads) { result ->
                    isSubmitting = false
                    result.fold(
                        onSuccess = {
                            draftPreferences.edit().remove("post_text").apply()
                            Toast.makeText(context, "Gonderi paylasildi.", Toast.LENGTH_SHORT).show()
                            onCreated()
                        },
                        onFailure = { Toast.makeText(context, it.message ?: "Gonderi paylasilamadi.", Toast.LENGTH_SHORT).show() }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ComposerIdentityBar(user = user, visibility = visibility, onVisibilityChange = { visibility = it })
            PostComposerCard(
                text = text,
                onTextChange = {
                    if (it.length <= 3000) {
                        text = it
                        draftPreferences.edit().putString("post_text", it).apply()
                    }
                },
                selectedMedia = selectedMedia,
                onPickMedia = { mediaPicker.launch("*/*") },
                onRemoveMedia = { selectedMedia = selectedMedia - it }
            )
            PromptChipRow(prompts = prompts) { prompt ->
                text = if (text.isBlank()) prompt else "$text\n$prompt"
            }
            PublishReadinessRow(textLength = text.length, media = selectedMedia.firstOrNull(), visibility = visibility)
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
    val prompts = listOf("Su an buradayim", "Katilmak isteyen?", "Mac oncesi", "Kisa duyuru")
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            selectedMedia = readSelectedSocialMedia(context, uri)
        }
    }

    SocialEditorScaffold(
        title = "Hikaye",
        actionText = "Yayinla",
        canSubmit = (text.isNotBlank() || selectedMedia != null) && !isSubmitting,
        isSubmitting = isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            scope.launch {
                isSubmitting = true
                val upload = selectedMedia?.let { media ->
                    viewModel.uploadSocialMedia(media.bytes, media.fileName, media.contentType).getOrElse {
                        isSubmitting = false
                        Toast.makeText(context, it.message ?: "Medya yuklenemedi.", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
                viewModel.createStory(text.trim(), visibility, upload) { result ->
                    isSubmitting = false
                    result.fold(
                        onSuccess = {
                            Toast.makeText(context, "Hikaye yayinlandi.", Toast.LENGTH_SHORT).show()
                            onCreated()
                        },
                        onFailure = { Toast.makeText(context, it.message ?: "Hikaye yayinlanamadi.", Toast.LENGTH_SHORT).show() }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ComposerIdentityBar(user = user, visibility = visibility, onVisibilityChange = { visibility = it })
            StoryPreviewComposer(
                text = text,
                onTextChange = { if (it.length <= 1000) text = it },
                selectedMedia = selectedMedia,
                onPickMedia = { mediaPicker.launch("*/*") },
                onRemoveMedia = { selectedMedia = null }
            )
            PromptChipRow(prompts = prompts) { prompt ->
                text = if (text.isBlank()) prompt else "$text $prompt"
            }
            PublishReadinessRow(textLength = text.length, media = selectedMedia, visibility = visibility)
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
                                    onSuccess = { Toast.makeText(context, "Gizlilik ayarlari guncellendi.", Toast.LENGTH_SHORT).show() },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrivacySection("Profil gorunurlugu", draft.profileVisibility, visibilityOptions) { draft = draft.copy(profileVisibility = it) }
            PrivacySection("Katildigim etkinlikler", draft.joinedEventsVisibility, visibilityOptions) { draft = draft.copy(joinedEventsVisibility = it) }
            PrivacySection("Olusturdugum etkinlikler", draft.createdEventsVisibility, visibilityOptions) { draft = draft.copy(createdEventsVisibility = it) }
            PrivacySection("Mesaj alabilenler", draft.messagePermission, messageOptions) { draft = draft.copy(messagePermission = it) }
            SwitchRow("Gecmis etkinlikleri goster", draft.showPastEvents) { draft = draft.copy(showPastEvents = it) }
            SwitchRow("Aktif etkinlikleri goster", draft.showActiveEvents) { draft = draft.copy(showActiveEvents = it) }
            PrivacySection("Varsayilan gonderi gorunurlugu", draft.defaultPostVisibility, visibilityOptions) { draft = draft.copy(defaultPostVisibility = it) }
            PrivacySection("Varsayilan hikaye gorunurlugu", draft.defaultStoryVisibility, visibilityOptions) { draft = draft.copy(defaultStoryVisibility = it) }
            SwitchRow("Ortak etkinlikleri goster", draft.showMutualEvents) { draft = draft.copy(showMutualEvents = it) }
            SwitchRow("Cevrimici durumunu goster", draft.showOnlineStatus) { draft = draft.copy(showOnlineStatus = it) }
            SwitchRow("Okundu bilgisini goster", draft.showReadReceipts) { draft = draft.copy(showReadReceipts = it) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SocialEditorScaffold(
    title: String,
    actionText: String,
    canSubmit: Boolean,
    isSubmitting: Boolean,
    onBackClick: () -> Unit,
    onSubmit: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    enabled = canSubmit,
                    onClick = onSubmit,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(52.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(actionText, fontWeight = FontWeight.Bold)
                }
            }
        },
        content = content
    )
}

@Composable
private fun ComposerIdentityBar(user: User?, visibility: String, onVisibilityChange: (String) -> Unit) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = user?.avatarUrl,
                    contentDescription = user?.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(user?.fullName ?: "VibeUp", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(visibilityLabel(visibility), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Icon(visibilityIcon(visibility), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            VisibilitySelector(value = visibility, options = visibilityOptions, onChange = onVisibilityChange)
        }
    }
}

@Composable
private fun PostComposerCard(
    text: String,
    onTextChange: (String) -> Unit,
    selectedMedia: List<SelectedSocialMedia>,
    onPickMedia: () -> Unit,
    onRemoveMedia: (SelectedSocialMedia) -> Unit
) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text("Bugun ne paylasmak istersin?") },
                minLines = 8,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            if (selectedMedia.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectedMedia, key = { it.uri.toString() }) { media ->
                        Box(Modifier.width(150.dp)) {
                            MediaPreview(selectedMedia = media, compact = true)
                            IconButton(onClick = { onRemoveMedia(media) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Icon(Icons.Default.Close, contentDescription = "Medyayı kaldır")
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onPickMedia, enabled = selectedMedia.size < 10, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedMedia.isEmpty()) "Medya seç" else "${selectedMedia.size}/10 medya")
                }
                Spacer(Modifier.weight(1f))
                Text("${text.length}/3000", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun StoryPreviewComposer(
    text: String,
    onTextChange: (String) -> Unit,
    selectedMedia: SelectedSocialMedia?,
    onPickMedia: () -> Unit,
    onRemoveMedia: () -> Unit
) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.Black)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF111827), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                    )
                )
        ) {
            if (selectedMedia?.isImage == true) {
                AsyncImage(
                    model = selectedMedia.uri,
                    contentDescription = selectedMedia.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.25f), Color.Transparent, Color.Black.copy(0.58f)))))
            } else if (selectedMedia?.isVideo == true) {
                Box(Modifier.fillMaxSize().background(Color(0xFF111827)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(54.dp))
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                    Icon(Icons.Default.AutoStories, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp).size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Hikaye", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Text(
                text = text.ifBlank { if (selectedMedia == null) "Bir an yaz..." else "Medya hikayesi" },
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 22.dp)
            )
        }
    }

    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text("Hikaye metni") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            ComposerToolRow(
                selectedMedia = selectedMedia,
                onPickMedia = onPickMedia,
                onRemoveMedia = onRemoveMedia,
                textLength = text.length,
                maxLength = 1000
            )
        }
    }
}

@Composable
private fun ComposerToolRow(
    selectedMedia: SelectedSocialMedia?,
    onPickMedia: () -> Unit,
    onRemoveMedia: () -> Unit,
    textLength: Int,
    maxLength: Int
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onPickMedia, shape = RoundedCornerShape(8.dp)) {
            Icon(if (selectedMedia == null) Icons.Default.PhotoCamera else Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (selectedMedia == null) "Medya" else "Degistir")
        }
        if (selectedMedia != null) {
            TextButton(onClick = onRemoveMedia) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Kaldir")
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            "$textLength/$maxLength",
            style = MaterialTheme.typography.labelSmall,
            color = if (textLength > maxLength * 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MediaPreview(selectedMedia: SelectedSocialMedia?, compact: Boolean) {
    if (selectedMedia == null) return

    if (selectedMedia.isImage) {
        AsyncImage(
            model = selectedMedia.uri,
            contentDescription = selectedMedia.fileName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 128.dp else 220.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(selectedMedia.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text(selectedMedia.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PromptChipRow(prompts: List<String>, onPromptClick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        prompts.take(4).forEach { prompt ->
            Surface(
                onClick = { onPromptClick(prompt) },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = prompt,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun PublishReadinessRow(textLength: Int, media: SelectedSocialMedia?, visibility: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ReadinessPill(Icons.Default.CheckCircle, if (textLength > 0) "Metin" else "Bos", textLength > 0, Modifier.weight(1f))
        ReadinessPill(if (media == null) Icons.Default.MoreHoriz else Icons.Default.Image, media?.type ?: "Medya", media != null, Modifier.weight(1f))
        ReadinessPill(visibilityIcon(visibility), visibilityLabel(visibility), true, Modifier.weight(1f))
    }
}

@Composable
private fun ReadinessPill(icon: ImageVector, label: String, active: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(5.dp))
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
    val fallbackName = if (contentType.startsWith("video/")) "social-video.mp4" else "social-image.jpg"
    val fileName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: fallbackName
    SelectedSocialMedia(uri = uri, bytes = bytes, fileName = fileName, contentType = contentType)
}

private fun visibilityLabel(value: String): String = visibilityOptions.firstOrNull { it.first == value }?.second ?: value

private fun visibilityIcon(value: String): ImageVector = when (value) {
    "Public" -> Icons.Default.Public
    "Private" -> Icons.Default.Lock
    "Friends", "Followers" -> Icons.Default.Groups
    else -> Icons.Default.Public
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
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontWeight = FontWeight.ExtraBold)
            VisibilitySelector(value = value, options = options, onChange = onChange)
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
