package com.ticketapp.data.api

import com.ticketapp.data.model.CheckInRequestDto
import com.ticketapp.data.model.CheckInResponseDto
import com.ticketapp.data.model.QrPayloadDto
import com.ticketapp.data.model.TicketDto
import retrofit2.Response
import retrofit2.http.*

interface TicketApiService {

    @POST("/api/tickets/check-in")
    suspend fun checkInTicket(
        @Body request: CheckInRequestDto
    ): Response<CheckInResponseDto>

    @GET("/api/tickets/{ticketId}")
    suspend fun getTicketById(@Path("ticketId") ticketId: Long): Response<TicketDto>

    @GET("/api/tickets/{ticketId}/qr")
    suspend fun getDynamicQr(
        @Path("ticketId") ticketId: Long,
        @Header("X-User-Id") reqUserId: String
    ): Response<QrPayloadDto>

    @GET("/api/tickets/users/{userId}")
    suspend fun getUserTickets( @Path("userId") userId: String) : Response<List<TicketDto>>


}