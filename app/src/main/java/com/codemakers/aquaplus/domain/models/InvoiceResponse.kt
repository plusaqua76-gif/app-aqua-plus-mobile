package com.codemakers.aquaplus.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class InvoiceError(
    val idEmpresaClienteContador: Int,
    val errorMessage: String,
)

@Serializable
data class InvoiceResponse(
    val updated: Int? = null,
    val inserted: Int? = null,
    val updatedIds: List<String>? = null,
    val insertedIds: List<String>? = null,
    val successfulRouteIds: List<Int>? = null,
    val errors: List<InvoiceError>? = null,
) {

    val allIds: List<Int>
        get() = successfulRouteIds.orEmpty()
}