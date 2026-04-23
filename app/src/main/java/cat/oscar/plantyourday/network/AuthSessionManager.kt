package cat.oscar.plantyourday.network

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object AuthSessionManager {

    private val _logoutEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val logoutEvent = _logoutEvent.asSharedFlow()

    suspend fun signOut() {
        _logoutEvent.emit(Unit)
    }
}

