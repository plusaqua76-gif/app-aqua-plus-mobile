package com.codemakers.aquaplus.domain.usecases

import com.codemakers.aquaplus.domain.common.Result
import com.codemakers.aquaplus.domain.models.ReadingFormData
import com.codemakers.aquaplus.domain.repository.EmployeeRouteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

class UpdateReadingFormData(
    private val employeeRouteRepository: EmployeeRouteRepository,
) {

    operator fun invoke(
        employeeRouteId: Int,
        readingFormDataId: Long,
        meterReading: String,
        abnormalConsumption: Boolean?,
        observations: String,
        date: LocalDate,
        serial: String,
        meterStateId: Int?
    ): Flow<Result<ReadingFormData?>> = flow {
        employeeRouteRepository.updateReadingFormData(
            readingFormDataId = readingFormDataId,
            meterReading = meterReading,
            abnormalConsumption = abnormalConsumption,
            observations = observations,
            date = date,
            serial = serial,
            meterStateId = meterStateId
        )
        val result = employeeRouteRepository.getReadingFormDataByEmployeeRouteIdFlow(employeeRouteId)
        emit(Result.Success(result))
    }
}
