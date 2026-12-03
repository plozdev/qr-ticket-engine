package com.ticketapp.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ticketapp.data.model.CheckInResponseDto
import com.ticketapp.data.model.GateDto
import com.ticketapp.domain.repository.GateRepository
import com.ticketapp.domain.repository.TicketRepository
import com.ticketapp.domain.util.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ScanUiState {
    object ReadyToScan : ScanUiState
    object CheckingIn : ScanUiState
    data class ScanSuccess(val result: CheckInResponseDto) : ScanUiState
    data class ScanFailed(val message: String, val errorCode: String?) : ScanUiState
}

sealed interface GateListUiState {
    object Loading : GateListUiState
    data class Success(val gates: List<GateDto>) : GateListUiState
    data class Error(val message: String) : GateListUiState
}

class GateScannerViewModel(
    private val gateRepository: GateRepository,
    private val ticketRepository: TicketRepository
) : ViewModel() {

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.ReadyToScan)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _gateListState = MutableStateFlow<GateListUiState>(GateListUiState.Loading)
    val gateListState: StateFlow<GateListUiState> = _gateListState.asStateFlow()

    private val _selectedGate = MutableStateFlow<GateDto?>(null)
    val selectedGate: StateFlow<GateDto?> = _selectedGate.asStateFlow()

    private var lastScannedCode: String? = null
    private var lastScanTimestamp: Long = 0L
    private val postSuccessCooldownMs = 3000L

    init {
        loadActiveGates()
    }

    fun loadActiveGates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _gateListState.value = GateListUiState.Loading
            }
            when (val result = gateRepository.getActiveGates()) {
                is NetworkResult.Success -> {
                    val gates = result.data
                    _gateListState.value = GateListUiState.Success(gates)
                    val currentCode = _selectedGate.value?.code
                    _selectedGate.value = when {
                        gates.isEmpty() -> null
                        currentCode != null -> gates.find { it.code == currentCode } ?: gates.first()
                        else -> gates.first()
                    }
                }
                is NetworkResult.Error -> {
                    if (!silent || _gateListState.value !is GateListUiState.Success) {
                        _gateListState.value = GateListUiState.Error(result.message)
                    }
                }
                is NetworkResult.Exception -> {
                    if (!silent || _gateListState.value !is GateListUiState.Success) {
                        _gateListState.value = GateListUiState.Error("Không thể kết nối đến máy chủ lấy danh sách cổng.")
                    }
                }
            }
        }
    }

    fun selectGate(gate: GateDto) {
        _selectedGate.value = gate
    }

    fun onQrScanned(rawPayload: String) {
        // Khóa quét khi đang xử lý hoặc đang hiển thị kết quả soát vé
        if (_scanState.value !is ScanUiState.ReadyToScan) {
            return
        }

        val currentGateId = _selectedGate.value?.id
        if (currentGateId == null) {
            _scanState.value = ScanUiState.ScanFailed("Chưa chọn cổng soát vé!", "NO_GATE_SELECTED")
            return
        }

        val now = System.currentTimeMillis()
        if (rawPayload == lastScannedCode && (now - lastScanTimestamp) < postSuccessCooldownMs) {
            return
        }

        lastScannedCode = rawPayload
        lastScanTimestamp = now

        val parts = rawPayload.split(":")
        if (parts.size != 2) {
            _scanState.value = ScanUiState.ScanFailed("Mã QR không đúng định dạng sự kiện", "INVALID_FORMAT")
            return
        }

        val ticketUuid = try { UUID.fromString(parts[0]) } catch (_: Exception) { null }
        val totpCode = parts[1]

        if (ticketUuid == null || totpCode.length != 6) {
            _scanState.value = ScanUiState.ScanFailed("Dữ liệu vé bị biến dạng hoặc mã TOTP sai độ dài", "MALFORMED_DATA")
            return
        }

        processCheckIn(ticketUuid, totpCode, currentGateId)
    }

    private fun processCheckIn(ticketCode: UUID, totpCode: String, gateId: Long) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.CheckingIn
            when (val result = ticketRepository.checkIn(ticketCode, totpCode, gateId)) {
                is NetworkResult.Success -> {
                    val body = result.data
                    if (body.status.equals("SUCCESS", ignoreCase = true)) {
                        _scanState.value = ScanUiState.ScanSuccess(body)
                    } else {
                        _scanState.value = ScanUiState.ScanFailed(
                            message = body.msg.ifBlank { "Check-in thất bại" },
                            errorCode = body.status
                        )
                    }
                }
                is NetworkResult.Error -> {
                    if (result.errorCode == "GATE_NOT_FOUND" || result.errorCode == "GATE_INACTIVE") {
                        loadActiveGates(silent = true)
                    }
                    _scanState.value = ScanUiState.ScanFailed(result.message, result.errorCode)
                }
                is NetworkResult.Exception -> {
                    _scanState.value = ScanUiState.ScanFailed("Mất kết nối mạng tới Server cổng", "NETWORK_ERROR")
                }
            }
        }
    }

    fun resetScanner() {
        val previousState = _scanState.value
        _scanState.value = ScanUiState.ReadyToScan
        if (previousState is ScanUiState.ScanSuccess) {
            // Tránh vừa bấm "Tiếp tục" thì quét nhầm lại chính vé vừa check-in xong
            lastScanTimestamp = System.currentTimeMillis()
        } else {
            // Nếu quét lỗi, cho phép bấm "Thử lại" để quét lại ngay lập tức
            lastScannedCode = null
        }
    }
}
