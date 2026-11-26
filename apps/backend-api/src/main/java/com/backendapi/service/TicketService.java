package com.backendapi.service;

import com.backendapi.dto.CheckInRequest;
import com.backendapi.dto.CheckInResultResponse;
import com.backendapi.dto.QrPayloadResponse;
import com.backendapi.entity.Ticket;

import java.util.List;
import java.util.Optional;

public interface TicketService {
    QrPayloadResponse getDynamicQrPayload(Long ticketId, String reqUserId);
    Optional<Ticket> findByTicketId(Long ticketId);
    List<Ticket> findAllByUserId(String userId);
    CheckInResultResponse checkIn(CheckInRequest req);
}
