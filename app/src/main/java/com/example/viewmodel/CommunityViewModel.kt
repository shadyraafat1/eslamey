package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.content.ContentModerationFilter
import com.example.data.model.DuaRequest
import com.example.data.model.SupportMessage
import com.example.data.model.SupportRoom
import com.example.data.repository.SakinaRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityViewModel(
    private val repository: SakinaRepository,
    val currentUserId: String
) : ViewModel() {

    private val activeRoom = MutableStateFlow(SupportRoom.UNIFIED)

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val supportMessagesState: StateFlow<UiState<List<SupportMessage>>> = activeRoom
        .flatMapLatest { room ->
            repository.observeSupportMessages(room)
                .map<List<SupportMessage>, UiState<List<SupportMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreOrRethrow(error)
                    Log.w(TAG, "Error observing support messages", root)
                    emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل رسائل الغرفة."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val duaRequestsState: StateFlow<UiState<List<DuaRequest>>> = repository.observeDuaRequests()
        .map<List<DuaRequest>, UiState<List<DuaRequest>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreOrRethrow(error)
            Log.w(TAG, "Error observing Dua wall", root)
            emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل حائط الدعوات."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun setRoom(room: SupportRoom) {
        if (activeRoom.value != room) {
            activeRoom.value = room
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun sendSupportMessage(room: SupportRoom, rawText: String, onSuccess: () -> Unit) {
        val validationError = ContentModerationFilter.validateMessage(rawText, maxLen = 500)
        if (validationError != null) {
            _feedbackMessage.value = validationError
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.postSupportMessage(room, rawText.trim())
            _isSubmitting.value = false
            if (result.isSuccess) {
                _feedbackMessage.value = "تم إرسال رسالتك بهوية مجهولة تماماً."
                onSuccess()
            } else {
                _feedbackMessage.value = "تعذر إرسال الرسالة، يرجى المحاولة مجدداً."
            }
        }
    }

    fun reportSupportMessage(message: SupportMessage) {
        viewModelScope.launch {
            val result = repository.reportSupportMessage(message)
            if (result.isSuccess) {
                _feedbackMessage.value = "شكراً لحرصك؛ تم تسجيل البلاغ ومراجعة الرسالة."
            }
        }
    }

    fun deleteOwnSupportMessage(messageId: String) {
        viewModelScope.launch {
            val result = repository.deleteSupportMessage(messageId)
            if (result.isSuccess) {
                _feedbackMessage.value = "تم حذف رسالتك."
            }
        }
    }

    fun postDuaRequest(rawText: String, onSuccess: () -> Unit) {
        val validationError = ContentModerationFilter.validateMessage(rawText, maxLen = 400)
        if (validationError != null) {
            _feedbackMessage.value = validationError
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.postDuaRequest(rawText.trim())
            _isSubmitting.value = false
            if (result.isSuccess) {
                _feedbackMessage.value = "تم نشر دعوتك سراً، نسأل الله أن يستجيب لك."
                onSuccess()
            } else {
                _feedbackMessage.value = "تعذر نشر الدعوة حالياً."
            }
        }
    }

    fun tapAmeen(dua: DuaRequest) {
        if (dua.ameenByUids.contains(currentUserId)) {
            _feedbackMessage.value = "لقد دعوت لهذا الأخ/الأخت بالفعل، جزاك الله خيراً."
            return
        }
        viewModelScope.launch {
            val result = repository.tapAmeen(dua)
            if (result.isSuccess) {
                _feedbackMessage.value = "آمين.. ولك بالمثل! (قال ﷺ: ولَكَ بمِثْلٍ — رواه مسلم)"
            }
        }
    }

    fun reportDua(dua: DuaRequest) {
        viewModelScope.launch {
            val result = repository.reportDua(dua)
            if (result.isSuccess) {
                _feedbackMessage.value = "تم تسجيل البلاغ، شكراً لحفظ سلامة المجتمع."
            }
        }
    }

    fun deleteOwnDua(duaId: String) {
        viewModelScope.launch {
            val result = repository.deleteDua(duaId)
            if (result.isSuccess) {
                _feedbackMessage.value = "تم حذف دعوتك."
            }
        }
    }

    private fun unwrapFirestoreOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "CommunityViewModel"
    }
}
