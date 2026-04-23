package cat.oscar.plantyourday.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.LoginRequest
import cat.oscar.plantyourday.data.TokenDataStore
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.utils.extractUserInfoFromJwt
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import retrofit2.HttpException

/**
 * Resultado tras un login exitoso. La Screen lo recibe y navega.
 */
data class LoginResult(
    val destinationScreen: Int,
    val token: String,
    val userId: String,
    val name: String,
    val calendarId: String,
    val roleId: Int
)

class LoginViewModel(private val context: Context) : ViewModel() {

    private val tokenDataStore = TokenDataStore(context)

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _loginResult = MutableStateFlow<LoginResult?>(null)
    val loginResult: StateFlow<LoginResult?> = _loginResult

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _loginResult.value = null
            try {
                val request = LoginRequest(username = username.trim(), password = password)
                val response = withTimeout(15_000) {
                    RetrofitClient.instance.login(request)
                }

                if (response.successful == false) {
                    _errorMessage.value = response.message ?: context.getString(R.string.invalid_credentials)
                    return@launch
                }

                val payload = response.data
                val token = payload?.accessToken ?: response.accessToken
                val refreshToken = payload?.refreshToken ?: response.refreshToken
                if (token.isNullOrBlank() || refreshToken.isNullOrBlank()) {
                    _errorMessage.value = context.getString(R.string.api_no_tokens)
                    return@launch
                }

                tokenDataStore.saveTokens(accessToken = token, refreshToken = refreshToken)

                val user = payload?.user ?: response.user
                val jwtInfo = extractUserInfoFromJwt(token)
                val roleId = jwtInfo?.roleId ?: user?.role ?: -1
                val userId = jwtInfo?.userId ?: user?._id ?: "unknown"
                if (userId == "unknown") {
                    _errorMessage.value = context.getString(R.string.cannot_extract_user_id)
                    return@launch
                }
                if (roleId !in 0..2) {
                    _errorMessage.value = context.getString(R.string.invalid_role_id)
                    return@launch
                }

                val destinationScreen = when (roleId) {
                    0 -> 3 // Administrador
                    1 -> 2 // Tutor
                    2 -> 1 // Usuario normal
                    else -> 1
                }

                val name = user?.name ?: context.getString(R.string.default_user)
                val calendarId = user?.calendar_id?.takeIf { it.isNotBlank() } ?: userId

                _loginResult.value = LoginResult(destinationScreen, token, userId, name, calendarId, roleId)

            } catch (e: HttpException) {
                _errorMessage.value = if (e.code() == 401) {
                    context.getString(R.string.wrong_credentials)
                } else {
                    context.getString(R.string.http_error_login, e.code())
                }
            } catch (_: TimeoutCancellationException) {
                _errorMessage.value = context.getString(R.string.timeout_error)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: context.getString(R.string.generic_login_error)
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Reseteamos el resultado para evitar re-navegaciones. */
    fun onLoginResultHandled() {
        _loginResult.value = null
    }
}

class LoginViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

