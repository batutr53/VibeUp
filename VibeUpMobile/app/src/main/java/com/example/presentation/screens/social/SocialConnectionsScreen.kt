package com.example.presentation.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.SocialConnection
import com.example.presentation.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialConnectionsScreen(viewModel: AppViewModel, userId: String, mode: String, onBackClick: () -> Unit, onUserClick: (String) -> Unit) {
    var connections by remember(userId, mode) { mutableStateOf<List<SocialConnection>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val followers = mode.equals("followers", true)
    LaunchedEffect(userId, mode) {
        (if (followers) viewModel.getFollowers(userId) else viewModel.getFollowing(userId)).fold(
            onSuccess = { connections = it },
            onFailure = { error = it.message ?: "Liste alinamadi." }
        )
        loading = false
    }
    Scaffold(topBar = { TopAppBar(title = { Text(if (followers) "Takipciler" else "Takip Edilenler") }, navigationIcon = { IconButton(onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } }) }) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text(error.orEmpty()) }
            connections.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Liste bos.") }
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(connections, key = { it.userId }) { connection ->
                    Row(Modifier.fillMaxWidth().clickable { onUserClick(connection.userId) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(connection.avatarUrl, connection.fullName, Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentScale = ContentScale.Crop)
                        Spacer(Modifier.size(12.dp))
                        Column { Text(connection.fullName, fontWeight = FontWeight.Bold); Text("@${connection.username.orEmpty()}", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}
