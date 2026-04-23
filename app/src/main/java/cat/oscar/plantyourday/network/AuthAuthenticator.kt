package cat.oscar.plantyourday.network

import cat.oscar.plantyourday.data.TokenDataStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class AuthAuthenticator(
    private val tokenDataStore: TokenDataStore,
    private val apiServiceProvider: () -> MyApiService
) : Authenticator {

    private val tokenRefreshMutex = Mutex()
    private var isRefreshing = false

    override fun authenticate(route: Route?, response: Response): Request? {
        val requestPath = response.request.url.encodedPath

        // Nunca intentar refrescar si el propio refresh ha fallado.
        if (requestPath.contains("/auth/refresh")) {
            return null
        }

        // Evitar bucles infinitos de reintento/autenticación.
        if (responseCount(response) >= 2) {
            return null
        }

        return runBlocking {
            tokenRefreshMutex.withLock {
                if (isRefreshing) {
                    return@withLock null
                }

                isRefreshing = true
                try {
                    val refreshToken = tokenDataStore.getRefreshToken()
                    if (refreshToken.isNullOrBlank()) {
                        tokenDataStore.clearTokens()
                        AuthSessionManager.signOut()
                        return@withLock null
                    }

                    val apiService = apiServiceProvider()
                    val refreshResponse = try {
                        apiService.refreshToken("Bearer $refreshToken")
                    } catch (e: Exception) {
                        e.printStackTrace()
                        tokenDataStore.clearTokens()
                        AuthSessionManager.signOut()
                        return@withLock null
                    }

                    val newAccessToken = refreshResponse.accessToken?.trim()
                    if (newAccessToken.isNullOrBlank()) {
                        tokenDataStore.clearTokens()
                        AuthSessionManager.signOut()
                        return@withLock null
                    }

                    tokenDataStore.saveTokens(
                        accessToken = newAccessToken,
                        refreshToken = refreshResponse.refreshToken ?: refreshToken
                    )

                    return@withLock response.request.newBuilder()
                        .header("Authorization", "Bearer $newAccessToken")
                        .build()
                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}


