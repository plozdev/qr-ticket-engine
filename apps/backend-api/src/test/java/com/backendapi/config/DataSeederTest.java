package com.backendapi.config;

import com.backendapi.entity.Gate;
import com.backendapi.entity.Ticket;
import com.backendapi.repository.GateRepository;
import com.backendapi.repository.TicketRepository;
import com.backendapi.service.impl.TotpServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock
    private GateRepository gateRepository;

    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private DataSeeder dataSeeder;

    @Test
    @DisplayName("Seed 4 cổng và 5 vé mẫu với Base32 secretKey hợp lệ khi DB rỗng")
    void run_ShouldSeedGatesAndTickets_WhenRepositoriesAreEmpty() {
        when(gateRepository.count()).thenReturn(0L);
        when(ticketRepository.count()).thenReturn(0L);

        dataSeeder.run(new DefaultApplicationArguments());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Gate>> gateCaptor = ArgumentCaptor.forClass(List.class);
        verify(gateRepository).saveAll(gateCaptor.capture());
        List<Gate> savedGates = gateCaptor.getValue();
        assertEquals(4, savedGates.size());
        assertEquals(
                Set.of("GATE_A1", "GATE_A2", "GATE_B1", "GATE_VIP"),
                savedGates.stream().map(Gate::getCode).collect(Collectors.toSet())
        );
        assertTrue(savedGates.stream().allMatch(Gate::isActive));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Ticket>> ticketCaptor = ArgumentCaptor.forClass(List.class);
        verify(ticketRepository).saveAll(ticketCaptor.capture());
        List<Ticket> savedTickets = ticketCaptor.getValue();
        assertEquals(5, savedTickets.size());
        assertEquals(
                Set.of("user_01", "user_02", "user_03", "user_04"),
                savedTickets.stream().map(Ticket::getUserId).collect(Collectors.toSet())
        );

        TotpServiceImpl totpService = new TotpServiceImpl();
        ReflectionTestUtils.setField(totpService, "timeStepSeconds", 30);
        ReflectionTestUtils.setField(totpService, "hmacAlgorithm", "HmacSHA256");

        for (Ticket ticket : savedTickets) {
            String secret = ticket.getSecretKey();
            assertTrue(secret.matches("^[A-Z2-7]+$"), "Secret phải là Base32 hợp lệ: " + secret);
            assertEquals(0, secret.length() % 8, "Độ dài Base32 phải là bội số của 8: " + secret);
            String totp = totpService.generateCurrentTotp(secret);
            assertTrue(totp.matches("^\\d{6}$"));
        }
    }

    @Test
    @DisplayName("Bỏ qua seed khi DB đã có dữ liệu (Idempotent)")
    void run_ShouldSkipSeeding_WhenRepositoriesAlreadyHaveData() {
        when(gateRepository.count()).thenReturn(4L);
        when(ticketRepository.count()).thenReturn(5L);

        dataSeeder.run(new DefaultApplicationArguments());

        verify(gateRepository, never()).saveAll(anyList());
        verify(ticketRepository, never()).saveAll(anyList());
    }
}
