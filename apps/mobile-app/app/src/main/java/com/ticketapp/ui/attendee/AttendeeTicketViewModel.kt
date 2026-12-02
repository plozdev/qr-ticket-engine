package com.ticketapp.ui.attendee

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ticketapp.core.qrcode.QrCodeGenerator
import com.ticketapp.data.model.TicketDto
import com.ticketapp.domain.repository.TicketRepository
import com.ticketapp.domain.util.NetworkResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

sealed interface QrUiState {
    object Idle : QrUiState
    object Loading : QrUiState
    data class Success(
        val qrBitmap: Bitmap,
        val totpCode: String,
        val remainingSeconds: Int,
        val totalSeconds: Int = 30
    ) : QrUiState
    data class Error(val message: String) : QrUiState
}

sealed interface TicketListUiState {
    object Loading : TicketListUiState
    data class Success(val tickets: List<TicketDto>) : TicketListUiState
    data class Error(val message: String) : TicketListUiState
}

class AttendeeTicketViewModel(
    private val repository: TicketRepository,
    private val qrCodeGenerator: QrCodeGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow<QrUiState>(QrUiState.Idle)
    val uiState: StateFlow<QrUiState> = _uiState.asStateFlow()

    private val _ticketListState = MutableStateFlow<TicketListUiState>(TicketListUiState.Loading)
    val ticketListState: StateFlow<TicketListUiState> = _ticketListState.asStateFlow()

    private val _selectedTicket = MutableStateFlow<TicketDto?>(null)
    val selectedTicket: StateFlow<TicketDto?> = _selectedTicket.asStateFlow()

    val availableDemoUsers: List<String> = listOf("user_01", "user_02", "user_03", "user_04")

    private val _currentUserId = MutableStateFlow(availableDemoUsers.first())
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private var countdownJob: Job? = null
    private var sseJob: Job? = null

    init {
        loadUserTickets(_currentUserId.value)
        observeSseEvents(_currentUserId.value)
    }

    fun switchUser(userId: String) {
        if (_currentUserId.value == userId) return
        countdownJob?.cancel()
        sseJob?.cancel()
        _selectedTicket.value = null
        _uiState.value = QrUiState.Idle
        _currentUserId.value = userId
        loadUserTickets(userId)
        observeSseEvents(userId)
    }

    fun loadUserTickets(userId: String = _currentUserId.value) {
        _currentUserId.value = userId
        viewModelScope.launch {
            _ticketListState.value = TicketListUiState.Loading
            when (val result = repository.getUserTickets(userId)) {
                is NetworkResult.Success -> {
                    if (_currentUserId.value != userId) return@launch
                    val tickets = result.data
                    _ticketListState.value = TicketListUiState.Success(tickets)
                    // Cập nhật lại thông tin vé đang chọn nếu đã có, không tự động chọn vé đầu tiên
                    _selectedTicket.value?.let { current ->
                        _selectedTicket.value = tickets.find { it.id == current.id }
                    }
                }
                is NetworkResult.Error -> {
                    if (_currentUserId.value != userId) return@launch
                    _ticketListState.value = TicketListUiState.Error(result.message)
                }
                is NetworkResult.Exception -> {
                    if (_currentUserId.value != userId) return@launch
                    _ticketListState.value = TicketListUiState.Error("Không thể kết nối máy chủ lấy danh sách vé.")
                }
            }
        }
    }

    fun selectTicket(ticket: TicketDto) {
        countdownJob?.cancel()
        _selectedTicket.value = ticket
        _uiState.value = if (ticket.status == "ISSUED") QrUiState.Loading else QrUiState.Idle

        viewModelScope.launch {
            val latestTicket = syncTicketFromServer(ticket.id) ?: ticket
            // Tránh race condition nếu người dùng đã quay lại danh sách hoặc chuyển vé khác
            if (_selectedTicket.value?.id != ticket.id) return@launch

            if (latestTicket.status == "ISSUED") {
                fetchQrCode(latestTicket.id, latestTicket.userId)
            } else {
                countdownJob?.cancel()
                _uiState.value = QrUiState.Idle
            }
        }
    }

    fun clearSelectedTicket() {
        countdownJob?.cancel()
        _selectedTicket.value = null
        _uiState.value = QrUiState.Idle
    }

    private suspend fun syncTicketFromServer(ticketId: Long): TicketDto? {
        return when (val result = repository.getTicketById(ticketId)) {
            is NetworkResult.Success -> {
                val freshTicket = result.data
                updateTicketInList(freshTicket)
                if (_selectedTicket.value?.id == ticketId) {
                    _selectedTicket.value = freshTicket
                }
                freshTicket
            }
            else -> null
        }
    }

    private fun updateTicketInList(updatedTicket: TicketDto) {
        val currentListState = _ticketListState.value
        if (currentListState is TicketListUiState.Success) {
            val updatedList = currentListState.tickets.map { item ->
                if (item.id == updatedTicket.id) updatedTicket else item
            }
            _ticketListState.value = TicketListUiState.Success(updatedList)
        }
    }

    private fun fetchQrCode(ticketId: Long, userId: String) {
        viewModelScope.launch {
            _uiState.value = QrUiState.Loading
            when (val result = repository.getDynamicQr(ticketId, userId)) {
                is NetworkResult.Success -> {
                    if (_selectedTicket.value?.id != ticketId) return@launch
                    val payload = result.data
                    val bitmap = qrCodeGenerator.generateQrBitmap(payload.payloadString, 512)

                    if (bitmap != null) {
                        startCountdownTimer(payload.remainingSeconds, bitmap, payload.totpCode)
                    } else {
                        _uiState.value = QrUiState.Error("Không thể tạo mã QR. Vui lòng thử lại!")
                    }
                }
                is NetworkResult.Error -> {
                    if (_selectedTicket.value?.id != ticketId) return@launch
                    if (result.errorCode == "INVALID_TICKET_STATUS") {
                        // Vé vừa được soát qua cổng ở thiết bị khác -> đồng bộ lại chi tiết vé
                        val freshTicket = syncTicketFromServer(ticketId)
                        if (freshTicket != null && freshTicket.status != "ISSUED") {
                            countdownJob?.cancel()
                            _uiState.value = QrUiState.Idle
                            return@launch
                        }
                    }
                    _uiState.value = QrUiState.Error(result.message)
                }
                is NetworkResult.Exception -> {
                    if (_selectedTicket.value?.id != ticketId) return@launch
                    _uiState.value = QrUiState.Error("Mất kết nối tới máy chủ. Vui lòng kiểm tra mạng.")
                }
            }
        }
    }

    private fun startCountdownTimer(initialSeconds: Int, bitmap: Bitmap, totpCode: String) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            var secondsLeft = initialSeconds
            while (secondsLeft > 0) {
                _uiState.value = QrUiState.Success(
                    qrBitmap = bitmap,
                    totpCode = totpCode,
                    remainingSeconds = secondsLeft
                )
                delay(1000L.milliseconds)
                secondsLeft--
            }
            _selectedTicket.value?.let { ticket ->
                fetchQrCode(ticket.id, ticket.userId)
            }
        }
    }

    private fun observeSseEvents(userId: String) {
        sseJob?.cancel()
        sseJob = viewModelScope.launch {
            repository.observeTicketEvents(userId).collect { event ->
                if (_currentUserId.value != userId) return@collect

                val currentListState = _ticketListState.value
                if (currentListState is TicketListUiState.Success) {
                    val updatedTickets = currentListState.tickets.map { ticket ->
                        if (ticket.id == event.ticketId) {
                            ticket.copy(
                                status = event.status,
                                checkedInGateId = event.checkedInGateId,
                                checkedInAt = event.checkedInAt
                            )
                        } else {
                            ticket
                        }
                    }
                    _ticketListState.value = TicketListUiState.Success(updatedTickets)
                }

                val currentSelected = _selectedTicket.value
                if (currentSelected != null && currentSelected.id == event.ticketId) {
                    _selectedTicket.value = currentSelected.copy(
                        status = event.status,
                        checkedInGateId = event.checkedInGateId,
                        checkedInAt = event.checkedInAt
                    )
                    countdownJob?.cancel()
                    _uiState.value = QrUiState.Idle
                }
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        sseJob?.cancel()
    }
}
