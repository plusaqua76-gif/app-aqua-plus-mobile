package com.codemakers.aquaplus.domain.usecases

import com.codemakers.aquaplus.domain.common.AnalyticsEvents
import com.codemakers.aquaplus.domain.common.Result
import com.codemakers.aquaplus.domain.repository.AnalyticsRepository
import com.codemakers.aquaplus.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class CleanProfileUseCase(
    private val userRepository: UserRepository,
    private val analyticsRepository: AnalyticsRepository,
) {

    operator fun invoke(): Flow<Result<Unit>> = flow {
        val profile = userRepository.getProfile()
        
        analyticsRepository.registerEvent(
            AnalyticsEvents.EVENT_LOGOUT,
            profile?.let {
                mapOf(
                    AnalyticsEvents.Keys.USER_ID to it.person.id.toString(),
                    AnalyticsEvents.Keys.USERNAME to it.username
                )
            }
        )
        
        analyticsRepository.clearUserInfo()
        userRepository.cleanProfile()
        emit(Result.Success(Unit))
    }
}