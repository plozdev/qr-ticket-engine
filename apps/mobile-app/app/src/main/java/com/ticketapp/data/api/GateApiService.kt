package com.ticketapp.data.api

import com.ticketapp.data.model.GateDto
import retrofit2.Response
import retrofit2.http.GET

interface GateApiService {
    @GET("/api/gates")
    suspend fun getActiveGates(): Response<List<GateDto>>
}
