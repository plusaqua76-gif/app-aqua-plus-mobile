package com.codemakers.aquaplus.domain.usecases

import com.codemakers.aquaplus.domain.common.Result
import com.codemakers.aquaplus.domain.repository.EmployeeRouteRepository

data class FailedRouteSyncInfo(
    val employeeRouteId: Int,
    val errorMessage: String?,
)

class UpdateReadingFormDataSyncFailedUseCase(
    private val employeeRouteRepository: EmployeeRouteRepository,
) {

    suspend operator fun invoke(
        failedRoutes: List<FailedRouteSyncInfo>,
    ): Result<Unit> = try {
        failedRoutes.forEach {
            employeeRouteRepository.updateReadingFormDataSyncFailed(
                employeeRouteId = it.employeeRouteId,
                errorMessage = it.errorMessage
            )
        }
        Result.Success(Unit)
    } catch (e: Exception) {
        e.printStackTrace()
        Result.Exception(e)
    }
}
