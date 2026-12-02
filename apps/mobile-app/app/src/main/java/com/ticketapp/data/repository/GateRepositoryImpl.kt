package com.ticketapp.data.repository

import com.google.gson.Gson
import com.ticketapp.data.api.GateApiService
import com.ticketapp.data.model.GateDto
import com.ticketapp.domain.repository.GateRepository
import com.ticketapp.domain.util.NetworkResult

class GateRepositoryImpl (
    private val gateApi: GateApiService,
    private val gson: Gson
): BaseRepository(gson), GateRepository {
    override suspend fun getActiveGates(): NetworkResult<List<GateDto>> {
        return safeApiCall { gateApi.getActiveGates() }
    }
}
