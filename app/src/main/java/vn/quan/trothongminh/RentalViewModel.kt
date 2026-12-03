package vn.quan.trothongminh

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.quan.trothongminh.data.RentalRepository
import vn.quan.trothongminh.domain.RentalState

class RentalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RentalRepository(application)
    private val _state = MutableStateFlow(RentalState())
    val state = _state.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    init { action("Đã tải dữ liệu") {} }
    fun dismissMessage() { _message.value = null }
    fun action(success: String, onSuccess: () -> Unit = {}, work: RentalRepository.() -> Unit) {
        if(_busy.value) return
        _error.value = null
        _busy.value = true
        viewModelScope.launch {
            try {
                _state.value = withContext(Dispatchers.IO) { repository.work(); repository.load() }
                _message.value = success
                onSuccess()
            } catch(e: Exception) {
                val detail = when(e) {
                    is android.database.sqlite.SQLiteConstraintException -> "Dữ liệu bị trùng hoặc liên kết không hợp lệ."
                    else -> e.message ?: "Không thể lưu dữ liệu. Vui lòng thử lại."
                }
                _error.value = detail
                _message.value = detail
            } finally { _busy.value = false }
        }
    }
    // The application-scoped SQLite helper is left open while pending IO finishes.
}
