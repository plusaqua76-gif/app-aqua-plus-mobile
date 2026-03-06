package com.codemakers.aquaplus.domain.common

object AnalyticsEvents {
    const val EVENT_LOGIN_SUCCESS = "login_success"
    const val EVENT_LOGIN_ERROR = "login_error"
    const val EVENT_LOGOUT = "logout"
    const val EVENT_API_ERROR = "api_error"
    const val EVENT_API_SUCCESS = "api_success"
    const val EVENT_EXCEPTION = "exception"
    
    object Keys {
        const val USER_ID = "user_id"
        const val USERNAME = "username"
        const val METHOD = "method"
        const val URL = "url"
        const val STATUS_CODE = "status_code"
        const val ERROR_MESSAGE = "error_message"
        const val RESPONSE_BODY = "response_body"
        const val REQUEST_BODY = "request_body"
        const val HEADERS = "headers"
    }
}
