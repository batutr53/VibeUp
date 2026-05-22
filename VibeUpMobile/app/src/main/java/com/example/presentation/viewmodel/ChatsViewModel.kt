package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppContainer
import com.example.domain.model.ChatRoom
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatsViewModel(
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _chats = MutableStateFlow<List<ChatRoom>>(emptyList())
    val chats: StateFlow<List<ChatRoom>> = _chats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        loadChats()
    }

    fun loadChats() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            when (val result = chatRepository.getMyChats()) {
                is NetworkResult.Success -> {
                    _chats.value = result.data
                    _isLoading.value = false
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Sohbetler yüklenemedi. İnternet bağlantını kontrol et."
                    _isLoading.value = false
                }
                NetworkResult.Loading -> {
                    _isLoading.value = true
                }
            }
        }
    }

    fun refresh() {
        _isRefreshing.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            when (val result = chatRepository.getMyChats()) {
                is NetworkResult.Success -> {
                    _chats.value = result.data
                    _isRefreshing.value = false
                }
                is NetworkResult.Error -> {
                    _errorMessage.value = result.message ?: "Sohbetler güncellenemedi."
                    _isRefreshing.value = false
                }
                NetworkResult.Loading -> {}
            }
        }
    }

    fun onSearchChanged(value: String) {
        _searchQuery.value = value
    }

    // Helper list to return filtered chats
    val filteredChats: List<ChatRoom>
        get() = if (searchQuery.value.isBlank()) {
            chats.value
        } else {
            chats.value.filter {
                it.title.contains(searchQuery.value, ignoreCase = true) ||
                (it.lastMessageText?.contains(searchQuery.value, ignoreCase = true) ?: false)
            }
        }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ChatsViewModel(container.chatRepository) as T
                }
            }
    }
}
