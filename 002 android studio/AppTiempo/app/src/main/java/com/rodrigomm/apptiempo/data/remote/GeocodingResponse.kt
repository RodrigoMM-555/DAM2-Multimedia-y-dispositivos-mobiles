package com.rodrigomm.apptiempo.data.remote

// Si no hay coincidencias, la API no manda "results": por eso admite null.
data class GeocodingResponse(
    val results: List<GeocodingResultDto>?
)

data class GeocodingResultDto(
    val name: String?,
    val latitude: Double?,
    val longitude: Double?
)