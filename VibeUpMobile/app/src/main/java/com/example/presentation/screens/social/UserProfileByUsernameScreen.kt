package com.example.presentation.screens.social

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.presentation.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileByUsernameScreen(
    viewModel: AppViewModel,
    username: String,
    onBackClick: () -> Unit,
    onOpenChat: (String) -> Unit = {},
    onReportUser: (String) -> Unit = {}
) {
    var userId by remember(username) { mutableStateOf<String?>(null) }
    var error by remember(username) { mutableStateOf<String?>(null) }
    var isLoading by remember(username) { mutableStateOf(true) }

    LaunchedEffect(username) {
        isLoading = true
        viewModel.getProfileDetailByUsername(username).fold(
            onSuccess = {
                userId = it.userId
                error = null
                isLoading = false
            },
            onFailure = {
                error = it.message ?: "Profil bulunamadı."
                isLoading = false
            }
        )
    }

    when {
        isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        userId != null -> UserProfileScreen(
            viewModel = viewModel,
            userId = userId!!,
            onBackClick = onBackClick,
            onOpenChat = onOpenChat,
            onReportUser = onReportUser
        )
        else -> Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("@$username", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PersonOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(10.dp))
                    Text(error ?: "Profil bulunamadı.", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
