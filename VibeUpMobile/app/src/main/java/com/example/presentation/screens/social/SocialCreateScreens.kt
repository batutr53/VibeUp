package com.example.presentation.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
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
import coil.compose.AsyncImage
import com.example.domain.model.User
import com.example.presentation.viewmodel.AppViewModel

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

    SocialEditorScaffold(
        title = "Yeni Gönderi",
        actionText = "Paylaş",
        canSubmit = text.isNotBlank() && !isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            isSubmitting = true
            viewModel.createPost(text.trim(), visibility) { result ->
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
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 3000) text = it },
                placeholder = { Text("Bugün ne oldu? Etkinlik anını, düşünceni veya duyurunu paylaş...") },
                minLines = 8,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            )
            Text(
                text = "${text.length}/3000",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
            SuggestionCard(
                icon = Icons.Default.Event,
                title = "Etkinlik bağlantılı gönderiler",
                body = "Backend destekli. Bir sonraki adımda etkinlik seçici ve çoklu medya yükleme bu ekrana eklenecek."
            )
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

    SocialEditorScaffold(
        title = "Yeni Hikaye",
        actionText = "Yayınla",
        canSubmit = text.isNotBlank() && !isSubmitting,
        onBackClick = onBackClick,
        onSubmit = {
            isSubmitting = true
            viewModel.createStory(text.trim(), visibility) { result ->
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
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.length <= 1000) text = it },
                        placeholder = { Text("Hikayene kısa bir not yaz...") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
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
                actions = { TextButton(enabled = canSubmit, onClick = onSubmit) { Text(actionText, fontWeight = FontWeight.Bold) } }
            )
        },
        content = content
    )
}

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
