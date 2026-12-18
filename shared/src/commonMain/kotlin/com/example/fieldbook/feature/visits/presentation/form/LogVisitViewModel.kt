package com.example.fieldbook.feature.visits.presentation.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fieldbook.core.ui.UiState
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.repository.VisitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LogVisitForm(
    val shopName: String = "",
    val outcome: Outcome? = null,
    val note: String = "",
    val shopNameTouched: Boolean = false,
) {
    val showShopNameError: Boolean get() = shopNameTouched && shopName.isBlank()
    val isValid: Boolean get() = shopName.isNotBlank() && outcome != null
}

class LogVisitViewModel(private val repository: VisitRepository) : ViewModel() {

    private val _form = MutableStateFlow(LogVisitForm())
    val form: StateFlow<LogVisitForm> = _form.asStateFlow()

    /** Idle → Loading → Success (screen navigates back) or Error. */
    private val _saveState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val saveState: StateFlow<UiState<Unit>> = _saveState.asStateFlow()

    fun onShopNameChange(value: String) = _form.update { it.copy(shopName = value, shopNameTouched = true) }

    fun onOutcomeSelect(outcome: Outcome) = _form.update { it.copy(outcome = outcome) }

    fun onNoteChange(value: String) = _form.update { it.copy(note = value) }

    fun save() {
        val form = _form.value
        val outcome = form.outcome
        if (!form.isValid || outcome == null || _saveState.value == UiState.Loading) return
        _saveState.value = UiState.Loading
        viewModelScope.launch {
            _saveState.value = try {
                repository.logVisit(form.shopName.trim(), outcome, form.note.trim())
                UiState.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiState.Error(e.message)
            }
        }
    }
}
