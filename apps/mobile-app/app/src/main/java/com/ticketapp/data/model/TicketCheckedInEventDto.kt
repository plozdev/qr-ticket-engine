package com.ticketapp.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

data class TicketCheckedInEventDto(
    @SerializedName("ticketId") val ticketId: Long,
    @SerializedName("ticketCode") val ticketCode: UUID,
    @SerializedName("userId") val userId: String,
    @SerializedName("status") val status: String, // ISSUED | CHECKED_IN | REVOKED
    @SerializedName("checkedInGateId") val checkedInGateId: Long?,
    @SerializedName("checkedInAt") val checkedInAt: String?
)