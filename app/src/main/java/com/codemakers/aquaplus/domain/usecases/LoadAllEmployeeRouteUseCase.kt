package com.codemakers.aquaplus.domain.usecases

import com.codemakers.aquaplus.domain.common.Result
import com.codemakers.aquaplus.domain.models.EmployeeRoute
import com.codemakers.aquaplus.domain.repository.EmployeeRouteRepository

class LoadAllEmployeeRouteUseCase(
    private val employeeRouteRepository: EmployeeRouteRepository,
) {

    suspend operator fun invoke(): Result<List<EmployeeRoute>> = try {
        employeeRouteRepository.loadAllEmployeeRouteFlow()
    } catch (e: Exception) {
        Result.Exception(e)
    }
}