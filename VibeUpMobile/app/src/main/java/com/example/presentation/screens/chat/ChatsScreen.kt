package com.example.presentation.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.VibeUpApp
import com.example.presentation.components.AppScreenTitle
import com.example.presentation.components.AppSearchBar
import com.example.presentation.components.EmptyState
import com.example.presentation.components.LoadingContent
import com.example.presentation.viewmodel.ChatsViewModel
import com.example.ui.theme.spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    onNavigateToChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as VibeUpApp).container
    val viewModel: ChatsViewModel = viewModel(
        factory = ChatsViewModel.provideFactory(appContainer)
    )

    val chats by viewModel.chats.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredChats = remember(chats, searchQuery) {
        if (searchQuery.isBlank()) {
            chats
        } else {
            chats.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    (it.lastMessageText?.contains(searchQuery, ignoreCase = true) ?: false)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppScreenTitle(text = "Sohbetler")
                        if (isLoading || isRefreshing) {
                            Spacer(modifier = Modifier.width(12.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Yenile",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("chats_screen")
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { viewModel.onSearchChanged(it) },
                    placeholder = "Sohbet ara...",
                    onClearClick = { viewModel.onSearchChanged("") },
                    modifier = Modifier
                        .padding(horizontal = MaterialTheme.spacing.lg, vertical = MaterialTheme.spacing.sm)
                        .testTag("chats_search_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                when {
                    isLoading && chats.isEmpty() -> {
                        LoadingContent(message = "Sohbetler yükleniyor...")
                    }

                    errorMessage != null && chats.isEmpty() -> {
                        EmptyState(
                            message = errorMessage ?: "Sohbetler yüklenemedi.",
                            icon = Icons.Default.ChatBubbleOutline,
                            actionText = "Tekrar dene",
                            onActionClick = { viewModel.refresh() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    filteredChats.isEmpty() -> {
                        EmptyState(
                            message = if (searchQuery.isNotEmpty()) {
                                "Aradığın kriterlere uygun sohbet bulunamadı."
                            } else {
                                "Henüz sohbet grubun yok. Bir etkinliğe katıldığında sohbetin burada görünecek."
                            },
                            icon = Icons.Default.ChatBubbleOutline,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredChats, key = { it.id }) { room ->
                                ChatRoomListItem(
                                    room = room,
                                    onClick = { onNavigateToChat(room.id) }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(start = 76.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
