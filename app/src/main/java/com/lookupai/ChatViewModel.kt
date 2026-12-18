
package com.lookupai

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class FennAuthState {
    SIGNED_OUT,
    GUEST,
    GOOGLE
}

class ChatViewModel : ViewModel() {

    private val _messages =
        MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> =
        _messages.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _conversations =
        MutableStateFlow<List<SavedConversation>>(emptyList())
    val conversations: StateFlow<List<SavedConversation>> =
        _conversations.asStateFlow()

    private val _currentConversationId =
        MutableStateFlow(UUID.randomUUID().toString())
    val currentConversationId: StateFlow<String> =
        _currentConversationId.asStateFlow()

    private val _webSearch = MutableStateFlow(false)
    val webSearch: StateFlow<Boolean> =
        _webSearch.asStateFlow()

    private val _webUsage = MutableStateFlow<FennWebUsage?>(null)
    val webUsage: StateFlow<FennWebUsage?> =
        _webUsage.asStateFlow()

    private val _aiUsage = MutableStateFlow<FennAiUsage?>(null)
    val aiUsage: StateFlow<FennAiUsage?> =
        _aiUsage.asStateFlow()

    private val _guestMessagesRemaining =
        MutableStateFlow(AIClient.getGuestMessagesRemaining())
    val guestMessagesRemaining: StateFlow<Int> =
        _guestMessagesRemaining.asStateFlow()

    private val _thinkingMode =
        MutableStateFlow(AIClient.getThinkingMode())
    val thinkingMode: StateFlow<FennThinkingMode> =
        _thinkingMode.asStateFlow()

    fun setThinkingMode(mode: FennThinkingMode) {
        _thinkingMode.value = mode
        AIClient.saveThinkingMode(mode)
    }

    private val _authState = MutableStateFlow(
        when {
            AIClient.isSignedIn() -> FennAuthState.GOOGLE
            AIClient.isGuest() -> FennAuthState.GUEST
            else -> FennAuthState.SIGNED_OUT
        }
    )
    val authState: StateFlow<FennAuthState> =
        _authState.asStateFlow()

    private val _account = MutableStateFlow(AIClient.getAccount())
    val account: StateFlow<FennAccount?> = _account.asStateFlow()

    init {
        if (_authState.value == FennAuthState.GOOGLE) {
            loadConversations()
        }
        refreshWebUsage()
        refreshAiUsage()
    }

    fun toggleWebSearch() {
        setWebSearch(!_webSearch.value)
    }

    fun setWebSearch(enabled: Boolean) {
        _webSearch.value = enabled
        if (enabled) refreshWebUsage()
    }

    // Load the remaining Fenn Web searches for today.
    // Keep the last known value when the backend cannot answer.
    fun refreshWebUsage() {
        if (_authState.value == FennAuthState.SIGNED_OUT) {
            _webUsage.value = null
            return
        }

        viewModelScope.launch {
            try {
                _webUsage.value = AIClient.getWebUsage()
            } catch (_: Exception) {
            }
        }
    }

    fun refreshAiUsage() {
        if (_authState.value != FennAuthState.GOOGLE) {
            _aiUsage.value = null
            return
        }

        viewModelScope.launch {
            try {
                _aiUsage.value = AIClient.getAiUsage()
            } catch (_: Exception) {
                // Keep the last known value if the usage endpoint is unavailable.
            }
        }
    }

    fun onGoogleSignedIn() {
        _authState.value = FennAuthState.GOOGLE
        _account.value = AIClient.getAccount()
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = false
        _error.value = null
        loadConversations()
        refreshWebUsage()
        refreshAiUsage()
    }

    fun continueAsGuest() {
        if (_loading.value) return

        AIClient.startGuestMode()
        _authState.value = FennAuthState.GUEST
        _guestMessagesRemaining.value = AIClient.getGuestMessagesRemaining()
        _account.value = null
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = false
        _error.value = null
        refreshWebUsage()
    }

    fun signOut() {
        if (_loading.value) return

        AIClient.signOut()
        _authState.value = FennAuthState.SIGNED_OUT
        _account.value = null
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = false
        _error.value = null
        _webUsage.value = null
        _aiUsage.value = null
    }

    fun askAI(question: String, imageUri: Uri? = null) {
        if ((question.isBlank() && imageUri == null) || _loading.value) return
        if (_authState.value == FennAuthState.SIGNED_OUT) return

        if (_authState.value == FennAuthState.GUEST && _guestMessagesRemaining.value <= 0) {
            _error.value = "You have used all 10 guest messages."
            return
        }

        _error.value = null

        val previousMessages = _messages.value
        val useWebSearch = _webSearch.value
        val mode = _thinkingMode.value

        _messages.value = previousMessages + ChatMessage(
            text = question.ifBlank { "Photo attached" },
            isUser = true,
            createdAt = System.currentTimeMillis()
        )
        _loading.value = true

        val currentId = _currentConversationId.value

        viewModelScope.launch {
            try {
                val response = AIClient.ask(
                    question = question,
                    conversationId = currentId,
                    previousMessages = previousMessages,
                    webSearch = useWebSearch,
                    thinkingMode = mode,
                    imageUri = imageUri
                )

                _currentConversationId.value = response.conversationId

                if (_authState.value == FennAuthState.GUEST) {
                    _guestMessagesRemaining.value = AIClient.consumeGuestMessage()
                }

                _messages.value += ChatMessage(
                    text = response.answer,
                    isUser = false,
                    sources = response.sources,
                    createdAt = System.currentTimeMillis()
                )

                if (_authState.value == FennAuthState.GOOGLE) {
                    loadConversations()
                    refreshAiUsage()
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Something went wrong."
            } finally {
                _loading.value = false
                if (useWebSearch) refreshWebUsage()
            }
        }
    }

    fun loadConversations() {
        if (_authState.value != FennAuthState.GOOGLE) {
            _conversations.value = emptyList()
            return
        }

        viewModelScope.launch {
            try {
                _conversations.value = AIClient.getConversations()
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not load chat history."
            }
        }
    }

    fun openConversation(id: String) {
        if (_loading.value ||
            _authState.value != FennAuthState.GOOGLE
        ) return

        viewModelScope.launch {
            try {
                _error.value = null
                val conversation = AIClient.getConversation(id)

                _currentConversationId.value = conversation.id
                _messages.value = conversation.messages
                _webSearch.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not open conversation."
            }
        }
    }

    fun deleteConversation(id: String) {
        if (_authState.value != FennAuthState.GOOGLE) return

        viewModelScope.launch {
            try {
                AIClient.deleteConversation(id)

                if (_currentConversationId.value == id) {
                    clearChat()
                }

                loadConversations()
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not delete conversation."
            }
        }
    }

    fun clearChat() {
        if (_loading.value) return

        _messages.value = emptyList()
        _error.value = null
        _currentConversationId.value = UUID.randomUUID().toString()
    }

    fun loadMemories(onResult: (List<String>) -> Unit) {
        if (_authState.value != FennAuthState.GOOGLE) {
            onResult(emptyList())
            return
        }

        viewModelScope.launch {
            try {
                onResult(AIClient.getMemories())
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not load memories."
            }
        }
    }

    fun deleteMemories() {
        if (_authState.value != FennAuthState.GOOGLE) return

        viewModelScope.launch {
            try {
                AIClient.deleteMemories()
                _error.value = null
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not delete memories."
            }
        }
    }
}
