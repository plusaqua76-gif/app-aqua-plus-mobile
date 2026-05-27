package com.codemakers.aquaplus.ui.modules.home.features.form

import com.codemakers.aquaplus.domain.models.EmployeeRoute
import com.codemakers.aquaplus.domain.models.EmployeeRouteConfig
import com.codemakers.aquaplus.domain.models.ReadingFormData
import kotlin.math.pow

data class ReadingFormUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCreatedOrUpdatedSuccess: Boolean = false,

    val serial: String = "",
    val meterReading: String = "",
    val abnormalConsumption: Boolean? = null,
    val observations: String = "",
    val meterStateId: Int? = null,

    val employeeRouteId: Int = -1,
    val route: EmployeeRoute? = null,
    val config: EmployeeRouteConfig? = null,
    val readingFormData: ReadingFormData? = null,
    
    val isEditMode: Boolean = false,
) {
    val readingFormDataId: Long?
        get() = readingFormData?.id

    val hasExistingReading: Boolean
        get() = readingFormData?.meterReading?.isNotBlank() == true

    val prevReading: Double
        get() = route?.ultimaFactura?.lectura ?: 0.0

    private val digitos: Int
        get() = route?.contador?.digitos?.takeIf { it > 0 } ?: 4

    val meterReadingDouble: Double?
        get() = meterReading.replace(',', '.').toDoubleOrNull()

    val isRollover: Boolean
        get() {
            if (meterReading.isBlank()) return false
            val current = meterReadingDouble ?: return false
            val prev = prevReading
            if (current < prev) {
                val maxVal = 10.0.pow(digitos.toDouble())
                return current < maxVal
            }
            return false
        }

    val readingWarningMessage: String?
        get() {
            if (!isRollover) return null
            val current = meterReadingDouble ?: return null
            val prev = prevReading
            val maxVal = 10.0.pow(digitos.toDouble())
            val consumption = (maxVal - prev) + current
            return "Reinicio de medidor detectado (rollover). Consumo calculado: ${consumption.toInt()} m³."
        }

    val readingErrorMessage: String?
        get() {
            if (meterReading.isBlank()) return null
            val current = meterReadingDouble ?: return "Ingrese un número válido"
            val prev = prevReading
            if (current < prev) {
                val maxVal = 10.0.pow(digitos.toDouble())
                if (current >= maxVal) {
                    return "La lectura supera el límite de dígitos del medidor (${maxVal.toInt() - 1})"
                }
            }
            return null
        }

    val isReadingInvalid: Boolean
        get() = readingErrorMessage != null

    val enableSave: Boolean
        get() = serial.isNotBlank() &&
                meterReading.isNotBlank() &&
                meterStateId != null && meterStateId != 0 &&
                !isReadingInvalid &&
                (readingFormData?.abnormalConsumption != abnormalConsumption ||
                        readingFormData?.meterReading != meterReading ||
                        readingFormData.observations != observations ||
                        readingFormData.serial != serial ||
                        readingFormData.meterStateId != meterStateId)

    val isMeterReadingDisabled: Boolean
        get() = (!isEditMode && hasExistingReading) || (meterStateId == 25 || meterStateId == 26)

    val isFormEnabled: Boolean
        get() = !hasExistingReading || isEditMode
}