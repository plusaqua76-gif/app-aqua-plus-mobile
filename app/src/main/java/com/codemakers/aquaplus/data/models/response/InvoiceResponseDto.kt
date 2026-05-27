package com.codemakers.aquaplus.data.models.response

import com.codemakers.aquaplus.domain.models.InvoiceResponse
import com.google.gson.annotations.SerializedName
import kotlinx.serialization.Serializable

@Serializable
data class InvoiceResponseDto(
    @SerializedName("updated") val updated: Int? = null,
    @SerializedName("inserted") val inserted: Int? = null,
    @SerializedName("updatedIds") val updatedIds: List<String>? = null,
    @SerializedName("insertedIds") val insertedIds: List<String>? = null,
    @SerializedName("exitosos") val exitosos: ExitososDto? = null,
    @SerializedName("errores") val errores: ErroresDto? = null,
)

@Serializable
data class ExitososDto(
    @SerializedName("total") val total: Int? = null,
    @SerializedName("registros") val registros: List<RegistroExitosoDto>? = null
)

@Serializable
data class RegistroExitosoDto(
    @SerializedName("index") val index: Int? = null,
    @SerializedName("idEmpresaClienteContador") val idEmpresaClienteContador: Int? = null
)

@Serializable
data class ErroresDto(
    @SerializedName("total") val total: Int? = null,
    @SerializedName("registros") val registros: List<RegistroErrorDto>? = null
)

@Serializable
data class RegistroErrorDto(
    @SerializedName("index") val index: Int? = null,
    @SerializedName("idEmpresaClienteContador") val idEmpresaClienteContador: Int? = null,
    @SerializedName("error") val error: String? = null
)

fun InvoiceResponseDto.toDomain(): InvoiceResponse = InvoiceResponse(
    updated = updated,
    inserted = inserted,
    updatedIds = updatedIds,
    insertedIds = insertedIds,
    successfulRouteIds = exitosos?.registros?.mapNotNull { it.idEmpresaClienteContador },
    errors = errores?.registros?.mapNotNull {
        val id = it.idEmpresaClienteContador
        val msg = it.error
        if (id != null && msg != null) {
            com.codemakers.aquaplus.domain.models.InvoiceError(idEmpresaClienteContador = id, errorMessage = msg)
        } else null
    }
)