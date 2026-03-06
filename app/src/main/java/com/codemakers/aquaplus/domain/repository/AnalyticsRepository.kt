package com.codemakers.aquaplus.domain.repository

import com.codemakers.aquaplus.domain.models.Profile

interface AnalyticsRepository {

    fun registerEvent(keyEvent: String, params: Map<String, String>? = null)

    fun registerProfileUser(profile: Profile)

    fun clearUserInfo()

    fun logException(e: Throwable)

    fun log(message: String)
}
