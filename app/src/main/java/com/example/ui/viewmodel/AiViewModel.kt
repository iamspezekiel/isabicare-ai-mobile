package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.remote.AiRepository
import com.example.data.remote.AuthRepository
import com.example.domain.model.AiTool
import com.example.domain.model.ChatAttachment
import com.example.domain.model.ChatMessage
import com.example.util.NetworkMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiUiState(
    val selectedTool: AiTool = AiTool.GENERAL_QA,
    val inputText: String = "",
    val attachment: ChatAttachment? = null,
    val isSending: Boolean = false,
    val streamingReply: String? = null,
    val errorMessage: String? = null,
    val isOfflineMode: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(
    private val aiRepository: AiRepository,
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository,
    private val networkMonitor: NetworkMonitor? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AiUiState(isOfflineMode = !(networkMonitor?.isCurrentlyConnected() ?: true))
    )
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val userKeyFlow = authRepository.authStateFlow()
        .map { it?.uid ?: "guest" }
        .distinctUntilChanged()

    val messages: StateFlow<List<ChatMessage>> = userKeyFlow
        .flatMapLatest { userKey -> aiRepository.observeMessages(userKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun currentUserKey(): String = authRepository.currentUser?.uid ?: "guest"

    init {
        viewModelScope.launch {
            preferencesManager.selectedAiToolId.collect { id ->
                if (!id.isNullOrBlank()) {
                    _uiState.update { it.copy(selectedTool = AiTool.fromId(id)) }
                }
            }
        }
        viewModelScope.launch {
            val onlineFlow = networkMonitor?.isOnline ?: flowOf(true)
            combine(onlineFlow, preferencesManager.manualOfflineMode) { online, manualOffline ->
                !online || manualOffline
            }.collect { offline ->
                _uiState.update { it.copy(isOfflineMode = offline) }
            }
        }
    }

    fun selectTool(tool: AiTool) {
        _uiState.update { it.copy(selectedTool = tool) }
        viewModelScope.launch { preferencesManager.setSelectedAiToolId(tool.id) }
    }

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun attachFile(attachment: ChatAttachment?) {
        _uiState.update { it.copy(attachment = attachment) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun sendQuery(overrideQuery: String? = null) {
        val current = _uiState.value
        val attachmentToSend = current.attachment
        val rawQuery = (overrideQuery ?: current.inputText).trim()
        val query = when {
            rawQuery.isNotEmpty() -> rawQuery
            attachmentToSend != null -> "Please analyze the attached file (${attachmentToSend.displayName})."
            else -> return
        }
        if (current.isSending) return

        viewModelScope.launch {
            val manualOffline = preferencesManager.manualOfflineMode.first()
            val isConnected = networkMonitor?.isCurrentlyConnected() ?: true
            if (manualOffline || !isConnected) {
                _uiState.update {
                    it.copy(
                        isOfflineMode = true,
                        errorMessage = if (manualOffline) {
                            "Offline Mode is turned on. Disable Offline Mode in App Settings to ask IsabiCare AI."
                        } else {
                            "You are offline. Saved chat history and the Offline First-Aid Guide below remain available."
                        }
                    )
                }
                return@launch
            }

            val activeUser = currentUserKey()
            _uiState.update {
                it.copy(
                    inputText = if (overrideQuery == null) "" else it.inputText,
                    attachment = null,
                    isSending = true,
                    streamingReply = "",
                    errorMessage = null
                )
            }

            try {
                val result = aiRepository.sendMessageStream(
                    userId = activeUser,
                    tool = current.selectedTool,
                    query = query,
                    history = messages.value,
                    attachment = attachmentToSend,
                    onStreamingChunk = { partial ->
                        _uiState.update { it.copy(streamingReply = partial) }
                    }
                )
                if (result.isFailure) {
                    _uiState.update {
                        it.copy(
                            errorMessage = result.exceptionOrNull()?.localizedMessage
                                ?: "Failed to reach IsabiCare AI."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _uiState.update { it.copy(isSending = false, streamingReply = null) }
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            aiRepository.clearHistory(currentUserKey())
            _uiState.update { it.copy(streamingReply = null, errorMessage = null) }
        }
    }
}
