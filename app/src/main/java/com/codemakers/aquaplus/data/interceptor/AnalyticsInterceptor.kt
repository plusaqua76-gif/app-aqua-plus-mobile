package com.codemakers.aquaplus.data.interceptor

import com.codemakers.aquaplus.domain.common.AnalyticsEvents
import com.codemakers.aquaplus.domain.repository.AnalyticsRepository
import com.codemakers.aquaplus.domain.repository.PreferencesRepository
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer
import java.net.HttpURLConnection

class AnalyticsInterceptor(
    private val analyticsRepository: AnalyticsRepository,
    private val preferencesRepository: PreferencesRepository,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response: Response
        
        try {
            response = chain.proceed(request)
        } catch (e: Exception) {
            analyticsRepository.logException(e)
            analyticsRepository.registerEvent(
                AnalyticsEvents.EVENT_EXCEPTION,
                mapOf(
                    AnalyticsEvents.Keys.METHOD to request.method,
                    AnalyticsEvents.Keys.URL to request.url.toString(),
                    AnalyticsEvents.Keys.ERROR_MESSAGE to (e.message ?: "Unknown exception")
                )
            )
            throw e
        }

        val code = response.code
        val headerRequest = request.headers.toString()
        val bodyRequest = request.body?.let {
            try {
                val buffer = Buffer()
                it.writeTo(buffer)
                buffer.readUtf8().take(1000)
            } catch (e: Exception) {
                "Error reading request body"
            }
        }
        
        val bodyResponse = try {
            response.peekBody(1000).string()
        } catch (e: Exception) {
            "Error reading response body"
        }

        val data = mutableMapOf(
            AnalyticsEvents.Keys.METHOD to request.method,
            AnalyticsEvents.Keys.URL to request.url.toString(),
            AnalyticsEvents.Keys.STATUS_CODE to code.toString(),
            AnalyticsEvents.Keys.HEADERS to headerRequest.take(500),
        )

        bodyRequest?.let { data[AnalyticsEvents.Keys.REQUEST_BODY] = it }
        data[AnalyticsEvents.Keys.RESPONSE_BODY] = bodyResponse

        val isSuccess = code in arrayOf(
            HttpURLConnection.HTTP_OK,
            HttpURLConnection.HTTP_CREATED,
            HttpURLConnection.HTTP_ACCEPTED,
            HttpURLConnection.HTTP_NO_CONTENT
        )

        val eventKey = if (isSuccess) {
            AnalyticsEvents.EVENT_API_SUCCESS
        } else {
            AnalyticsEvents.EVENT_API_ERROR
        }

        analyticsRepository.registerEvent(eventKey, data)

        if (!isSuccess) {
            analyticsRepository.log(
                "API Error: ${request.method} ${request.url} - Status: $code - Response: $bodyResponse"
            )
        }

        return response
    }
}
