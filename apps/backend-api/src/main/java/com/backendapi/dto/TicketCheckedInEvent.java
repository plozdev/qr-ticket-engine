package com.backendapi.dto;

import java.time.Instant;
import java.util.UUID;

public record TicketCheckedInEvent (
    Long ticketId,
    UUID ticketCode,
    String userId,
    String status,
    Long checkedInGateId,
    Instant checkedInAt
) {}
