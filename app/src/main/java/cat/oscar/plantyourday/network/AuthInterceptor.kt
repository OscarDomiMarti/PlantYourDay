package cat.oscar.plantyourday.network

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val tokenDataStore: cat.oscar.plantyourday.data.TokenDataStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Si la request ya trae Authorization (por @Header), no duplicar cabecera.
        if (!originalRequest.header("Authorization").isNullOrBlank()) {
            return chain.proceed(originalRequest)
        }

        val accessToken = runBlocking {
            tokenDataStore.getAccessToken()
        }

        val requestWithAuth = if (accessToken != null) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $accessToken")
                .build()
        } else {
            originalRequest
        }

        return chain.proceed(requestWithAuth)
    }
}

