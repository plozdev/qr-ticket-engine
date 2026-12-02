package com.backendapi.service.impl;

import com.backendapi.dto.TicketCheckedInEvent;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface TicketSseService {
    SseEmitter subscribe(String userId);
    void onTicketCheckedIn(TicketCheckedInEvent event);
    void sendToUser(String userId, String eventName, Object payload);
    void sendHeartbeat();
}
