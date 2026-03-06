package com.codemakers.aquaplus.data.di

import com.codemakers.aquaplus.data.provider.NetworkProviderImpl
import com.codemakers.aquaplus.domain.provider.NetworkProvider
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import org.koin.dsl.module

val providerModule = module {
    single<NetworkProvider> { NetworkProviderImpl(get()) }
    single<FirebaseAnalytics> { FirebaseAnalytics.getInstance(get()) }
    single<FirebaseCrashlytics> { FirebaseCrashlytics.getInstance() }
}

