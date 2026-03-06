package com.codemakers.aquaplus.data.repository

import android.os.Bundle
import com.codemakers.aquaplus.domain.models.Profile
import com.codemakers.aquaplus.domain.repository.AnalyticsRepository
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

class AnalyticsRepositoryImpl(
    private val firebaseCrashlytics: FirebaseCrashlytics,
    private val firebaseAnalytics: FirebaseAnalytics,
) : AnalyticsRepository {

    override fun registerEvent(keyEvent: String, params: Map<String, String>?) {
        val bundle = if (!params.isNullOrEmpty()) Bundle().apply {
            params.forEach { putString(it.key, it.value) }
        } else null
        firebaseAnalytics.logEvent(keyEvent, bundle)
        
        if (keyEvent.contains("error", ignoreCase = true) || 
            keyEvent.contains("exception", ignoreCase = true)) {
            firebaseCrashlytics.log("$keyEvent $params")
        }
    }

    override fun registerProfileUser(profile: Profile) {
        val userName = profile.username
        val userId = profile.person.id.toString()
        
        firebaseCrashlytics.setUserId(userId)
        firebaseAnalytics.setUserId(userId)
        
        firebaseCrashlytics.setCustomKey("user_name", userName)
        firebaseAnalytics.setUserProperty("user_name", userName)
        
        profile.email?.let { email ->
            firebaseCrashlytics.setCustomKey("user_email", email)
            firebaseAnalytics.setUserProperty("user_email", email)
        }
        
        firebaseCrashlytics.setCustomKey("user_id", profile.id)
        firebaseAnalytics.setUserProperty("user_id", profile.id.toString())

        firebaseCrashlytics.setCustomKey("person_id", profile.person.id)
        firebaseAnalytics.setUserProperty("person_id", profile.person.id.toString())
    }

    override fun clearUserInfo() {
        firebaseCrashlytics.setUserId("")
        firebaseAnalytics.setUserId(null)
        
        firebaseCrashlytics.setCustomKey("user_name", "")
        firebaseCrashlytics.setCustomKey("user_email", "")
        firebaseCrashlytics.setCustomKey("user_id", "")
        firebaseCrashlytics.setCustomKey("person_id", "")
    }

    override fun logException(e: Throwable) {
        firebaseCrashlytics.recordException(e)
    }

    override fun log(message: String) {
        firebaseCrashlytics.log(message)
    }
}
