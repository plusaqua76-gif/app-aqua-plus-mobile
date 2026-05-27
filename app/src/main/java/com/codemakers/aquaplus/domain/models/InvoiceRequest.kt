package com.codemakers.aquaplus.domain.models

import com.codemakers.aquaplus.data.models.request.InvoiceRequestDto
import com.codemakers.aquaplus.data.models.request.ReadRequestDto

data class InvoiceRequest(
    val code: String,
    val idContador: Int,
    val precio: Double,
    val meterStateId: Int,
    val serial: String,
    val consumo: Double,
    val fechaEmision: String,
    val usuarioCreacion: String,
    val lectura: ReadRequest,
    val codEstado: String,
    val cuotaSaldoCliente: Double,
)

data class ReadRequest(
    val meterReading: String,
    val description: String,
    val abnormalConsumption: Boolean,
)

fun InvoiceRequest.toData() = InvoiceRequestDto(
    code = code,
    idContador = idContador,
    precio = precio,
    meterStateId = meterStateId,
    serial = serial,
    consumo = consumo,
    fechaEmision = fechaEmision,
    usuarioCreacion = usuarioCreacion,
    lectura = lectura.toData(),
    codEstado = codEstado,
    cuotaSaldoCliente = cuotaSaldoCliente
)

fun ReadRequest.toData() = ReadRequestDto(
    meterReading = meterReading,
    description = description,
    abnormalConsumption = abnormalConsumption,
)