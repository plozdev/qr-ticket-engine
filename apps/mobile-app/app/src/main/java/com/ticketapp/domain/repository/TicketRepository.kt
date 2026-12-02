package com.ticketapp.domain.repository

import com.ticketapp.data.model.CheckInResponseDto
import com.ticketapp.data.model.QrPayloadDto
import com.ticketapp.data.model.TicketCheckedInEventDto
import com.ticketapp.data.model.TicketDto
import com.ticketapp.domain.util.NetworkResult
import kotlinx.coroutines.flow.Flow
import java.util.UUID

interface TicketRepository {
    suspend fun getUserTickets(userId : String) : NetworkResult<List<TicketDto>>
    suspend fun getDynamicQr(ticketId: Long, userId: String): NetworkResult<QrPayloadDto>

    suspend fun checkIn(ticketCode: UUID, totpCode: String, gateId: Long): NetworkResult<CheckInResponseDto>

    suspend fun getTicketById(ticketId: Long): NetworkResult<TicketDto>

    fun observeTicketEvents(userId: String): Flow<TicketCheckedInEventDto>
}
