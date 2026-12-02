package com.ticketapp.data.model

import com.google.gson.annotations.SerializedName

data class GateDto(
    @SerializedName("id") val id: Long,
    @SerializedName("code") val code: String,
    @SerializedName("name") val name: String
)
