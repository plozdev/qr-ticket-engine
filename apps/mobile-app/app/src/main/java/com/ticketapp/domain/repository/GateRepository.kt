package com.ticketapp.domain.repository

import com.ticketapp.data.model.GateDto
import com.ticketapp.domain.util.NetworkResult

interface GateRepository {
    suspend fun getActiveGates(): NetworkResult<List<GateDto>>
}
