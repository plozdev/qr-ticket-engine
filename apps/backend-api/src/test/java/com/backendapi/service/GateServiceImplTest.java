package com.backendapi.service;

import com.backendapi.entity.Gate;
import com.backendapi.exception.GateInactiveException;
import com.backendapi.exception.GateNotFoundException;
import com.backendapi.repository.GateRepository;
import com.backendapi.service.impl.GateServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GateServiceImplTest {

    @Mock
    private GateRepository gateRepository;

    @InjectMocks
    private GateServiceImpl gateService;

    @Test
    @DisplayName("Không ném ngoại lệ khi cổng tồn tại và đang hoạt động")
    void validateActiveGate_ShouldSucceed_WhenGateExistsAndIsActive() {
        Gate activeGate = new Gate("GATE_A", "Cổng A", true);
        when(gateRepository.findById(1L)).thenReturn(Optional.of(activeGate));

        assertDoesNotThrow(() -> gateService.validateActiveGate(1L));
    }

    @Test
    @DisplayName("Ném GateNotFoundException khi gateId không tồn tại")
    void validateActiveGate_ShouldThrowGateNotFound_WhenGateDoesNotExist() {
        when(gateRepository.findById(999L)).thenReturn(Optional.empty());

        GateNotFoundException ex = assertThrows(
                GateNotFoundException.class,
                () -> gateService.validateActiveGate(999L)
        );

        assertEquals("GATE_NOT_FOUND", ex.getErrorCode());
    }

    @Test
    @DisplayName("Ném GateInactiveException khi cổng đang tạm ngừng hoạt động")
    void validateActiveGate_ShouldThrowGateInactive_WhenGateIsInactive() {
        Gate inactiveGate = new Gate("GATE_OFF", "Cổng Tạm Đóng", false);
        when(gateRepository.findById(2L)).thenReturn(Optional.of(inactiveGate));

        GateInactiveException ex = assertThrows(
                GateInactiveException.class,
                () -> gateService.validateActiveGate(2L)
        );

        assertEquals("GATE_INACTIVE", ex.getErrorCode());
    }
}
