package cat.oscar.plantyourday.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.StatsData
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.network.SessionManager
import cat.oscar.plantyourday.ui.screens.Alumno
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class TutorViewModel(private val context: Context) : ViewModel() {

    private val sessionManager = SessionManager(context)

    val listaAlumnos = mutableStateListOf<Alumno>()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    val nombreTutor: String = sessionManager.getUserName().orEmpty().ifBlank { "Tutor" }

    private val _statsMap = MutableStateFlow<Map<String, StatsData>>(emptyMap())
    val statsMap: StateFlow<Map<String, StatsData>> = _statsMap

    fun cargarAlumnos() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val token = sessionManager.getToken().orEmpty()
                if (token.isBlank()) {
                    _errorMessage.value = context.getString(R.string.no_token_login_again)
                    return@launch
                }

                val response = RetrofitClient.instance.getUsers()

                if (!response.successful) {
                    _errorMessage.value = response.message ?: context.getString(R.string.api_error_loading_users)
                    return@launch
                }

                val alumnosApi = response.data
                    .orEmpty()
                    .filter { it.role == 2 }
                    .map { apiUser ->
                        val nombreCompleto = listOf(apiUser.name, apiUser.surname.orEmpty())
                            .joinToString(" ")
                            .trim()
                        Alumno(
                            id = apiUser.id,
                            nombre = nombreCompleto,
                            birthday = apiUser.birthday,
                            foto = apiUser.photo,
                            calendarId = apiUser.calendarId
                        )
                    }

                listaAlumnos.clear()
                listaAlumnos.addAll(alumnosApi)

                // Cargar stats para cada alumno
                alumnosApi.forEach { alumno ->
                    cargarStats(alumno.id)
                }
            } catch (e: HttpException) {
                _errorMessage.value = context.getString(R.string.http_error_users, e.code())
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: context.getString(R.string.unexpected_error_users)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun cargarStats(userId: String) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getStats(userId)
                if (response.successful && response.data != null) {
                    val currentMap = _statsMap.value.toMutableMap()
                    currentMap[userId] = response.data
                    _statsMap.value = currentMap
                }
            } catch (e: Exception) {
                // Silently fail for stats, or handle error
            }
        }
    }

    fun resetReward(userId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.resetReward(userId)
                onComplete(response.isSuccessful)
            } catch (e: Exception) {
                onComplete(false)
            }
        }
    }
}

class TutorViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TutorViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TutorViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

