package cat.oscar.plantyourday.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.AssignUsersRequest
import cat.oscar.plantyourday.data.CreateUserRequest
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.network.SessionManager
import cat.oscar.plantyourday.ui.screens.AlumnoAdmin
import cat.oscar.plantyourday.ui.screens.Tutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.net.SocketTimeoutException

class AdminViewModel(private val context: Context) : ViewModel() {

    private val sessionManager = SessionManager(context)

    val listaTutores = mutableStateListOf<Tutor>()
    val todosLosAlumnos = mutableStateListOf<AlumnoAdmin>()
    val asignaciones = mutableStateMapOf<String, MutableList<AlumnoAdmin>>()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isSavingAsignaciones = MutableStateFlow(false)
    val isSavingAsignaciones: StateFlow<Boolean> = _isSavingAsignaciones

    private val _isCreatingUser = MutableStateFlow(false)
    val isCreatingUser: StateFlow<Boolean> = _isCreatingUser

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    val nombreAdmin: String = sessionManager.getUserName().orEmpty().ifBlank { "Admin" }

    fun cargarDatos() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val response = RetrofitClient.instance.getUsers()
                if (!response.successful) {
                    _errorMessage.value = response.message ?: context.getString(R.string.api_error_users)
                    return@launch
                }

                val users = response.data.orEmpty()

                val tutoresApi = users.filter { it.role == 1 }.map { user ->
                    val nombre = listOf(user.name, user.surname.orEmpty()).joinToString(" ").trim()
                    Tutor(id = user.id, nombre = nombre, foto = user.photo)
                }

                val alumnosApi = users.filter { it.role == 2 }.map { user ->
                    val nombre = listOf(user.name, user.surname.orEmpty()).joinToString(" ").trim()
                    AlumnoAdmin(id = user.id, nombre = nombre, foto = user.photo)
                }

                val alumnosPorId = alumnosApi.associateBy { it.id }
                val nuevasAsignaciones = mutableMapOf<String, MutableList<AlumnoAdmin>>()
                users.filter { it.role == 1 }.forEach { tutorUser ->
                    nuevasAsignaciones[tutorUser.id] = tutorUser.assignedUsers
                        .orEmpty()
                        .mapNotNull { alumnoId -> alumnosPorId[alumnoId] }
                        .toMutableList()
                }

                listaTutores.clear()
                listaTutores.addAll(tutoresApi)
                todosLosAlumnos.clear()
                todosLosAlumnos.addAll(alumnosApi)
                asignaciones.clear()
                asignaciones.putAll(nuevasAsignaciones)
            } catch (e: HttpException) {
                _errorMessage.value = context.getString(R.string.http_error_users, e.code())
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: context.getString(R.string.unexpected_error_users)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun guardarAsignaciones(tutorId: String, alumnosIdsFinales: List<String>, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSavingAsignaciones.value = true
            try {
                val token = sessionManager.getToken().orEmpty()
                if (token.isBlank()) {
                    _errorMessage.value = context.getString(R.string.no_session_token)
                    return@launch
                }

                val idsActuales = asignaciones[tutorId].orEmpty().map { it.id }.toSet()
                val idsFinales = alumnosIdsFinales.toSet()
                val alumnosAAgregar = (idsFinales - idsActuales).toList()
                val alumnosAQuitar = (idsActuales - idsFinales).toList()

                if (alumnosAAgregar.isEmpty() && alumnosAQuitar.isEmpty()) {
                    onSuccess()
                    return@launch
                }

                if (alumnosAQuitar.isNotEmpty()) {
                    val error = guardarAsignacionesTutor(tutorId, alumnosAQuitar, token, esDesasignacion = true)
                    if (error != null) { _errorMessage.value = error; return@launch }
                }

                if (alumnosAAgregar.isNotEmpty()) {
                    val error = guardarAsignacionesTutor(tutorId, alumnosAAgregar, token)
                    if (error != null) { _errorMessage.value = error; return@launch }
                }

                asignaciones[tutorId] = todosLosAlumnos.filter { it.id in idsFinales }.toMutableList()
                onSuccess()
            } finally {
                _isSavingAsignaciones.value = false
            }
        }
    }

    fun crearUsuario(request: CreateUserRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isCreatingUser.value = true
            try {
                val token = sessionManager.getToken().orEmpty()
                if (token.isBlank()) {
                    _errorMessage.value = context.getString(R.string.no_session_token)
                    return@launch
                }
                val error = crearNuevoUsuario(request)
                if (error != null) {
                    _errorMessage.value = error
                } else {
                    onSuccess()
                    cargarDatos()
                }
            } finally {
                _isCreatingUser.value = false
            }
        }
    }

    // ── Funciones privadas de red ──

    private suspend fun guardarAsignacionesTutor(
        tutorId: String, alumnosIds: List<String>, token: String, esDesasignacion: Boolean = false
    ): String? {
        return try {
            val authHeader = if (token.startsWith("Bearer ")) token else "Bearer $token"
            val response = if (esDesasignacion) {
                RetrofitClient.instance.unassignUsersFromTutor(tutorId, authHeader, AssignUsersRequest(userIds = alumnosIds))
            } else {
                RetrofitClient.instance.assignUsersToTutor(tutorId, authHeader, AssignUsersRequest(userIds = alumnosIds))
            }
            if (response.isSuccessful) null
            else {
                val detalle = response.errorBody()?.string().orEmpty()
                val accion = if (esDesasignacion) "desasignar" else "asignar"
                if (detalle.isNotBlank()) "HTTP ${response.code()} al $accion: $detalle"
                else "HTTP ${response.code()} al $accion alumnos"
            }
        } catch (_: SocketTimeoutException) {
            val accion = if (esDesasignacion) "desasignar" else "asignar"
            "Timeout al $accion. El servidor tardo demasiado en responder."
        } catch (e: HttpException) {
            val accion = if (esDesasignacion) "desasignar" else "asignar"
            "HTTP ${e.code()} al $accion alumnos"
        } catch (e: Exception) {
            e.message ?: "Error inesperado al actualizar asignaciones"
        }
    }

    private suspend fun crearNuevoUsuario(request: CreateUserRequest): String? {
        return try {
            val response = RetrofitClient.instance.createUser(request = request)
            if (response.isSuccessful) null
            else {
                val detalle = response.errorBody()?.string().orEmpty()
                if (detalle.isNotBlank()) "HTTP ${response.code()}: $detalle"
                else "HTTP ${response.code()} al crear usuario"
            }
        } catch (_: SocketTimeoutException) {
            "Timeout al crear usuario. Revisa la conexion."
        } catch (e: HttpException) {
            "HTTP ${e.code()} al crear usuario"
        } catch (e: Exception) {
            e.message ?: "Error inesperado al crear usuario"
        }
    }
}

class AdminViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


