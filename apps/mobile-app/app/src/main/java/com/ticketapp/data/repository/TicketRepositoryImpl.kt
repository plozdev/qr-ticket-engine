package com.ticketapp.data.repository

import com.google.gson.Gson
import com.ticketapp.data.api.TicketApiService
import com.ticketapp.data.api.TicketSseDataSource
import com.ticketapp.data.model.CheckInRequestDto
import com.ticketapp.data.model.CheckInResponseDto
import com.ticketapp.data.model.QrPayloadDto
import com.ticketapp.data.model.TicketCheckedInEventDto
import com.ticketapp.data.model.TicketDto
import com.ticketapp.domain.repository.TicketRepository
import com.ticketapp.domain.util.NetworkResult
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TicketRepositoryImpl(
    private val ticketApi: TicketApiService,
    private val ticketSseDataSource: TicketSseDataSource,
    private val gson: Gson
) : BaseRepository(gson), TicketRepository {

    override suspend fun getUserTickets(userId: String): NetworkResult<List<TicketDto>> {
        return safeApiCall { ticketApi.getUserTickets(userId) }
    }

    override suspend fun getDynamicQr(
        ticketId: Long,
        userId: String
    ): NetworkResult<QrPayloadDto> {
        return safeApiCall { ticketApi.getDynamicQr(ticketId, userId) }
    }

    override suspend fun checkIn(
        ticketCode: UUID,
        totpCode: String,
        gateId: Long
    ): NetworkResult<CheckInResponseDto> {
        val request = CheckInRequestDto(ticketCode, totpCode, gateId)
        return safeApiCall { ticketApi.checkInTicket(request) }
    }

    override suspend fun getTicketById(ticketId: Long): NetworkResult<TicketDto> {
        return safeApiCall { ticketApi.getTicketById(ticketId) }
    }

    override fun observeTicketEvents(userId: String): Flow<TicketCheckedInEventDto> {
        return ticketSseDataSource.observeUserTicketEvents(userId)
    }
}
