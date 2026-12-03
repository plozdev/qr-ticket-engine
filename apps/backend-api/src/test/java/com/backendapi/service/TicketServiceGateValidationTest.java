package com.backendapi.service;

import com.backendapi.dto.CheckInRequest;
import com.backendapi.exception.GateInactiveException;
import com.backendapi.exception.GateNotFoundException;
import com.backendapi.repository.TicketRepository;
import com.backendapi.service.impl.TicketServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TicketServiceGateValidationTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private GateService gateService;

    @Mock
    private TotpService totpService;

    @Mock
    private CheckInLogService checkInLogService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TicketServiceImpl ticketService;

    @Test
    @DisplayName("Ném GateNotFoundException (404) khi gateId không tồn tại trước khi ghi log")
    void checkIn_ShouldThrowGateNotFound_WhenGateDoesNotExist() {
        doThrow(new GateNotFoundException("Không tìm thấy cổng soát vé với ID: 999"))
                .when(gateService).validateActiveGate(999L);

        CheckInRequest request = new CheckInRequest(UUID.randomUUID(), "123456", 999L);

        GateNotFoundException ex = assertThrows(
                GateNotFoundException.class,
                () -> ticketService.checkIn(request)
        );

        assertEquals("GATE_NOT_FOUND", ex.getErrorCode());
        verify(checkInLogService, never()).recordLog(any(), any(), any(), any());
        verify(ticketRepository, never()).findByTicketCode(any());
    }

    @Test
    @DisplayName("Ném GateInactiveException (400) khi cổng đang tạm ngừng hoạt động")
    void checkIn_ShouldThrowGateInactive_WhenGateIsInactive() {
        doThrow(new GateInactiveException("Cổng soát vé hiện đang tạm ngừng hoạt động: Cổng Tạm Đóng"))
                .when(gateService).validateActiveGate(2L);

        CheckInRequest request = new CheckInRequest(UUID.randomUUID(), "123456", 2L);

        GateInactiveException ex = assertThrows(
                GateInactiveException.class,
                () -> ticketService.checkIn(request)
        );

        assertEquals("GATE_INACTIVE", ex.getErrorCode());
        verify(checkInLogService, never()).recordLog(any(), any(), any(), any());
        verify(ticketRepository, never()).findByTicketCode(any());
    }
}
