package com.codemakers.aquaplus.ui.modules.signin.features.login

import com.codemakers.aquaplus.BuildConfig

data class LoginUiState(
    val isLoading: Boolean = false,
    val username: String = if (BuildConfig.DEBUG) "mariapaula" else "",
    val password: String = if (BuildConfig.DEBUG) "ADMIN1.#" else "",
    val showPass: Boolean = false,
    val usernameRequired: Boolean = false,
    val passwordRequired: Boolean = false,
    val errorLogin: String? = null,
    val navigateToHome: Boolean = false,
    val navigateToLogin: Boolean = false,
)
