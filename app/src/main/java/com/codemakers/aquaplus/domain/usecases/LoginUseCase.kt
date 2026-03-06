package com.codemakers.aquaplus.domain.usecases

import com.codemakers.aquaplus.domain.common.AnalyticsEvents
import com.codemakers.aquaplus.domain.common.Result
import com.codemakers.aquaplus.domain.repository.AnalyticsRepository
import com.codemakers.aquaplus.domain.repository.AuthRepository
import com.codemakers.aquaplus.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

class LoginUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val analyticsRepository: AnalyticsRepository,
) {

    operator fun invoke(
        username: String,
        password: String
    ): Flow<Result<Unit>> = flow {
        try {
            val loginResult = authRepository.login(username, password)
            when (loginResult) {
                is Result.Success -> {
                    val userId = loginResult.data.id
                    loadProfile(userId = userId, username = username)
                }
                is Result.Error -> {
                    analyticsRepository.registerEvent(
                        AnalyticsEvents.EVENT_LOGIN_ERROR,
                        mapOf(
                            AnalyticsEvents.Keys.USERNAME to username,
                            AnalyticsEvents.Keys.ERROR_MESSAGE to (loginResult.error.message ?: "Unknown error")
                        )
                    )
                    emit(Result.Error(loginResult.error))
                }
                is Result.Exception -> {
                    analyticsRepository.logException(loginResult.error)
                    analyticsRepository.registerEvent(
                        AnalyticsEvents.EVENT_LOGIN_ERROR,
                        mapOf(
                            AnalyticsEvents.Keys.USERNAME to username,
                            AnalyticsEvents.Keys.ERROR_MESSAGE to (loginResult.error.message ?: "Unknown exception")
                        )
                    )
                    emit(Result.Exception(loginResult.error))
                }
            }
        } catch (e: Exception) {
            analyticsRepository.logException(e)
            emit(Result.Exception(e))
        }
    }

    private suspend fun FlowCollector<Result<Unit>>.loadProfile(userId: Int, username: String) {
        val userResult = userRepository.loadProfile(userId = userId)
        when (userResult) {
            is Result.Success -> {
                analyticsRepository.registerProfileUser(userResult.data)
                analyticsRepository.registerEvent(
                    AnalyticsEvents.EVENT_LOGIN_SUCCESS,
                    mapOf(
                        AnalyticsEvents.Keys.USER_ID to userId.toString(),
                        AnalyticsEvents.Keys.USERNAME to username
                    )
                )
                emit(Result.Success(Unit))
            }
            is Result.Error -> emit(Result.Error(userResult.error))
            is Result.Exception -> emit(Result.Exception(userResult.error))
        }
    }
}