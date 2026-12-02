package com.backendapi.config;

import com.backendapi.entity.Gate;
import com.backendapi.entity.Ticket;
import com.backendapi.repository.GateRepository;
import com.backendapi.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final GateRepository gateRepository;
    private final TicketRepository ticketRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedGates();
        seedTickets();
    }

    private void seedGates() {
        if (gateRepository.count() > 0) {
            log.info("[DataSeeder] Bảng gates đã có dữ liệu, bỏ qua seed cổng.");
            return;
        }

        List<Gate> gates = List.of(
                new Gate("GATE_A1", "Cổng A1 - Khu vực chính", true),
                new Gate("GATE_A2", "Cổng A2 - Khu vực phụ", true),
                new Gate("GATE_B1", "Cổng B1 - Khán đài B", true),
                new Gate("GATE_VIP", "Cổng VIP - Khách mời", true)
        );

        gateRepository.saveAll(gates);
        log.info("[DataSeeder] Đã seed {} cổng mẫu: GATE_A1, GATE_A2, GATE_B1, GATE_VIP.", gates.size());
    }

    private void seedTickets() {
        if (ticketRepository.count() > 0) {
            log.info("[DataSeeder] Bảng tickets đã có dữ liệu, bỏ qua seed vé.");
            return;
        }

        List<Ticket> tickets = List.of(
                new Ticket(
                        UUID.fromString("11111111-1111-4111-8111-000000000001"),
                        "user_01",
                        "Nguyễn Văn An (Vé Standard)",
                        "JBSWY3DPEHPK3PXP"
                ),
                new Ticket(
                        UUID.fromString("11111111-1111-4111-8111-000000000002"),
                        "user_01",
                        "Nguyễn Văn An (Vé VIP)",
                        "KRSXG5CTMVRXEZLU"
                ),
                new Ticket(
                        UUID.fromString("11111111-1111-4111-8111-000000000003"),
                        "user_02",
                        "Trần Thị Bình",
                        "MFRGGZDFMZTWQ2LK"
                ),
                new Ticket(
                        UUID.fromString("11111111-1111-4111-8111-000000000004"),
                        "user_03",
                        "Lê Hoàng Cường",
                        "NBSWY3DPFQQHO33S"
                ),
                new Ticket(
                        UUID.fromString("11111111-1111-4111-8111-000000000005"),
                        "user_04",
                        "Phạm Minh Dung",
                        "ONXW4ZDFM5UXI3DJ"
                )
        );

        ticketRepository.saveAll(tickets);
        log.info("[DataSeeder] Đã seed {} vé mẫu cho user_01, user_02, user_03, user_04.", tickets.size());
    }
}
