package cat.oscar.plantyourday.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.UserConfig
import cat.oscar.plantyourday.data.UserConfigPatchRequest
import cat.oscar.plantyourday.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class UserConfigViewModel(private val context: Context) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _config = MutableStateFlow<UserConfig?>(null)
    val config: StateFlow<UserConfig?> = _config

    private val _saveSuccess = MutableStateFlow<Boolean?>(null)
    val saveSuccess: StateFlow<Boolean?> = _saveSuccess

    fun cargarConfig(userId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val response = RetrofitClient.instance.getUserConfig(userId)
                if (response.successful == true && response.data != null) {
                    _config.value = response.data
                } else {
                    _errorMessage.value = response.message ?: context.getString(R.string.error_loading_config)
                }
            } catch (e: HttpException) {
                _errorMessage.value = "HTTP ${e.code()}: ${e.message()}"
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: context.getString(R.string.error_loading_config)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun guardarConfig(userId: String, patch: UserConfigPatchRequest, updatedConfig: UserConfig) {
        viewModelScope.launch {
            _isSaving.value = true
            _saveSuccess.value = null
            try {
                val hasChanges = patch.viewSchedule != null || patch.viewScheduleHourRange != null ||
                        patch.viewTimeRange != null || patch.backgroundColor != null ||
                        patch.skipCurrentActivity != null || patch.language != null ||
                        patch.enableColoredHours != null || patch.morningHours != null ||
                        patch.afternoonHours != null || patch.nightHours != null ||
                        patch.morningHourColors != null || patch.afternoonHourColors != null ||
                        patch.nightHourColors != null

                if (hasChanges) {
                    val resp = RetrofitClient.instance.patchUserConfig(userId, patch)
                    if (resp.isSuccessful) {
                        _config.value = updatedConfig
                        _saveSuccess.value = true
                    } else {
                        _saveSuccess.value = false
                    }
                } else {
                    _saveSuccess.value = true
                }
            } catch (e: Exception) {
                _errorMessage.value = "${context.getString(R.string.error_saving_config)}: ${e.message}"
                _saveSuccess.value = false
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun clearSaveState() {
        _saveSuccess.value = null
    }
}

class UserConfigViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(UserConfigViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return UserConfigViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

