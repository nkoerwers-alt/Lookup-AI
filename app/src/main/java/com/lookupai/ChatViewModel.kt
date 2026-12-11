
package com.lookupai

import androidx.lifecycle.ViewModel
import android.net.Uri
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.UUID

enum class LucidAuthState {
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

    private val _imageGenerating = MutableStateFlow(false)
    val imageGenerating: StateFlow<Boolean> = _imageGenerating.asStateFlow()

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

    private val _webSearch = MutableStateFlow(AIClient.getWebSearchEnabled())
    val webSearch: StateFlow<Boolean> =
        _webSearch.asStateFlow()

    private val _thinkingMode =
        MutableStateFlow(AIClient.getThinkingMode())
    val thinkingMode: StateFlow<LucidThinkingMode> =
        _thinkingMode.asStateFlow()

    fun setThinkingMode(mode: LucidThinkingMode) {
        _thinkingMode.value = mode
        AIClient.saveThinkingMode(mode)
    }

    private val _authState = MutableStateFlow(
        when {
            AIClient.isSignedIn() -> LucidAuthState.GOOGLE
            AIClient.isGuest() -> LucidAuthState.GUEST
            else -> LucidAuthState.SIGNED_OUT
        }
    )
    val authState: StateFlow<LucidAuthState> =
        _authState.asStateFlow()

    private val _account = MutableStateFlow(AIClient.getAccount())
    val account: StateFlow<LucidAccount?> = _account.asStateFlow()



    private val _lucidRoom = MutableStateFlow<LucidRoomSnapshot?>(null)
    val lucidRoom: StateFlow<LucidRoomSnapshot?> = _lucidRoom.asStateFlow()
    private val _roomLoading = MutableStateFlow(false)
    val roomLoading: StateFlow<Boolean> = _roomLoading.asStateFlow()
    private val _roomError = MutableStateFlow<String?>(null)
    val roomError: StateFlow<String?> = _roomError.asStateFlow()
    private var roomPollingJob: Job? = null
    private val _roomHistory = MutableStateFlow<List<LucidRoomSummary>>(emptyList())
    val roomHistory: StateFlow<List<LucidRoomSummary>> = _roomHistory.asStateFlow()

    fun loadRoomHistory() {
        viewModelScope.launch {
            try {
                _roomHistory.value = AIClient.listRooms()
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not load room history."
            }
        }
    }

    fun openLucidRoom(code: String) {
        if (_roomLoading.value) return
        _roomLoading.value = true
        _roomError.value = null
        viewModelScope.launch {
            try {
                _lucidRoom.value = AIClient.joinRoom(code).snapshot
                AIClient.saveActiveRoomCode(code)
                startRoomPolling()
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not open this room."
            } finally {
                _roomLoading.value = false
            }
        }
    }

    fun createLucidRoom() {
        if (_roomLoading.value || _authState.value != LucidAuthState.GOOGLE) return
        _roomLoading.value = true
        _roomError.value = null
        viewModelScope.launch {
            try {
                _lucidRoom.value = AIClient.createRoom().snapshot
                AIClient.saveActiveRoomCode(_lucidRoom.value!!.code)
                startRoomPolling()
                loadRoomHistory()
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not create room."
            } finally { _roomLoading.value = false }
        }
    }

    fun joinLucidRoom(code: String) {
        if (_roomLoading.value) return
        _roomLoading.value = true
        _roomError.value = null
        viewModelScope.launch {
            try {
                _lucidRoom.value = AIClient.joinRoom(code).snapshot
                AIClient.saveActiveRoomCode(_lucidRoom.value!!.code)
                startRoomPolling()
                loadRoomHistory()
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not join room."
            } finally { _roomLoading.value = false }
        }
    }

    private fun startRoomPolling() {
        roomPollingJob?.cancel()
        roomPollingJob = viewModelScope.launch {
            var heartbeat = 0
            while (isActive) {
                val current = _lucidRoom.value ?: break
                try {
                    _lucidRoom.value = AIClient.getRoom(current.code)
                    heartbeat++
                    if (heartbeat >= 5) {
                        AIClient.heartbeatRoom(current.code)
                        heartbeat = 0
                    }
                } catch (e: Exception) {
                    _roomError.value = e.message ?: "Room connection lost."
                }
                delay(3000)
            }
        }
    }

    fun sendLucidRoomMessage(content: String) {
        val room = _lucidRoom.value ?: return
        if (content.isBlank() || _roomLoading.value) return
        viewModelScope.launch {
            try {
                AIClient.sendRoomMessage(room.code, content.trim(), _thinkingMode.value)
                _lucidRoom.value = AIClient.getRoom(room.code)
                _roomError.value = null
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not send message."
            }
        }
    }

    fun leaveLucidRoom(onComplete: () -> Unit = {}) {
        val room = _lucidRoom.value
        roomPollingJob?.cancel()
        roomPollingJob = null
        viewModelScope.launch {
            try { if (room != null) AIClient.leaveRoom(room.code) } catch (_: Exception) { }
            _lucidRoom.value = null
            AIClient.clearActiveRoomCode()
            _roomError.value = null
            loadRoomHistory()
            onComplete()
        }
    }

    fun clearLucidRoomError() { _roomError.value = null }


    init {
        if (_authState.value == LucidAuthState.GOOGLE) {
            loadConversations()
        }
        restoreLucidRoom()
        loadRoomHistory()
    }

    private fun restoreLucidRoom() {
        val savedCode = AIClient.getActiveRoomCode() ?: return
        viewModelScope.launch {
            try {
                val restored = AIClient.getRoom(savedCode)
                _lucidRoom.value = restored
                _roomError.value = null
                startRoomPolling()
            } catch (e: Exception) {
                _roomError.value = e.message ?: "Could not restore your room."
            }
        }
    }

    fun toggleWebSearch() {
        setWebSearch(!_webSearch.value)
    }

    fun setWebSearch(enabled: Boolean) {
        _webSearch.value = enabled
        AIClient.saveWebSearchEnabled(enabled)
    }

    fun onGoogleSignedIn() {
        _authState.value = LucidAuthState.GOOGLE
        _account.value = AIClient.getAccount()
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = AIClient.getWebSearchEnabled()
        _error.value = null
        loadConversations()
    }

    fun continueAsGuest() {
        if (_loading.value) return

        AIClient.startGuestMode()
        _authState.value = LucidAuthState.GUEST
        _account.value = null
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = AIClient.getWebSearchEnabled()
        _error.value = null
    }

    fun signOut() {
        if (_loading.value) return

        AIClient.signOut()
        _authState.value = LucidAuthState.SIGNED_OUT
        _account.value = null
        _messages.value = emptyList()
        _conversations.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _webSearch.value = AIClient.getWebSearchEnabled()
        _error.value = null
    }

    fun generateImage(prompt: String) {
        if (prompt.isBlank() || _loading.value) return
        if (_authState.value != LucidAuthState.GOOGLE) {
            _error.value = "Image generation requires a Google account."
            return
        }

        _error.value = null
        _messages.value = _messages.value + ChatMessage(prompt.trim(), true)
        _imageGenerating.value = true
        _loading.value = true

        viewModelScope.launch {
            try {
                val imageDataUrl = AIClient.generateImage(prompt)
                _messages.value = _messages.value + ChatMessage(
                    text = "Here's the image I created.",
                    isUser = false,
                    imageDataUrl = imageDataUrl
                )
            } catch (e: Exception) {
                _error.value = e.message ?: "Image generation failed."
            } finally {
                _imageGenerating.value = false
                _loading.value = false
            }
        }
    }

    fun askAI(question: String, imageUri: Uri? = null) {
        if ((question.isBlank() && imageUri == null) || _loading.value) return
        if (_authState.value == LucidAuthState.SIGNED_OUT) return
        if (imageUri != null && _authState.value != LucidAuthState.GOOGLE) {
            _error.value = "Photo recognition requires a Google account."
            return
        }

        val actualQuestion = question.trim().ifBlank {
            if (imageUri != null) "What is in this photo?" else ""
        }
        val visibleQuestion = if (imageUri != null) {
            "📷 " + actualQuestion
        } else actualQuestion

        _error.value = null

        val previousMessages = _messages.value
        val useWebSearch = _webSearch.value
        val selectedThinkingMode = _thinkingMode.value

        _messages.value = previousMessages + ChatMessage(visibleQuestion, true)
        _loading.value = true

        val currentId = _currentConversationId.value

        viewModelScope.launch {
            try {
                val assistantIndex = _messages.value.size
                val visibleAnswer = StringBuilder()
                var assistantMessageAdded = false

                val response = AIClient.ask(
                    question = actualQuestion,
                    conversationId = currentId,
                    previousMessages = previousMessages,
                    webSearch = useWebSearch,
                    thinkingMode = selectedThinkingMode,
                    imageUri = imageUri,
                    onDelta = { delta ->
                        visibleAnswer.append(delta)
                        val updated = _messages.value.toMutableList()
                        if (!assistantMessageAdded) {
                            updated.add(ChatMessage(text = visibleAnswer.toString(), isUser = false))
                            assistantMessageAdded = true
                        } else {
                            val current = updated.getOrNull(assistantIndex)
                            if (current != null && !current.isUser) {
                                updated[assistantIndex] = current.copy(text = visibleAnswer.toString())
                            }
                        }
                        _messages.value = updated
                    }
                )

                _currentConversationId.value = response.conversationId

                // The final event may add source citations after the live token stream.
                val finalMessages = _messages.value.toMutableList()
                if (assistantMessageAdded) {
                    val current = finalMessages.getOrNull(assistantIndex)
                    if (current != null && !current.isUser) {
                        finalMessages[assistantIndex] = current.copy(text = response.answer)
                    }
                } else {
                    finalMessages.add(ChatMessage(text = response.answer, isUser = false))
                }
                _messages.value = finalMessages

                if (_authState.value == LucidAuthState.GOOGLE) {
                    loadConversations()
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Something went wrong."
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadConversations() {
        if (_authState.value != LucidAuthState.GOOGLE) {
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
            _authState.value != LucidAuthState.GOOGLE
        ) return

        viewModelScope.launch {
            try {
                _error.value = null
                val conversation = AIClient.getConversation(id)

                _currentConversationId.value = conversation.id
                _messages.value = conversation.messages
                _webSearch.value = AIClient.getWebSearchEnabled()
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not open conversation."
            }
        }
    }

    fun deleteConversation(id: String) {
        if (_authState.value != LucidAuthState.GOOGLE) return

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
        if (_authState.value != LucidAuthState.GOOGLE) {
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
        if (_authState.value != LucidAuthState.GOOGLE) return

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
