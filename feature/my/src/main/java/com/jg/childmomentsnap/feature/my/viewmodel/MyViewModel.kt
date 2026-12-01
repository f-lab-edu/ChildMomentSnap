package com.jg.childmomentsnap.feature.my.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.usecase.GetUserUseCase
import com.jg.childmomentsnap.core.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyUiState(
    val user: User? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false
)

@HiltViewModel
class MyViewModel @Inject constructor(
    private val getUserUseCase: GetUserUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(MyUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** 화면에 돌아올 때마다 호출한다. 이미 표시 중인 프로필은 조회가 실패해도 유지한다. */
    fun refresh() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        loadJob = viewModelScope.launch {
            val result = getUserUseCase()
            ensureActive()
            _uiState.update {
                when (result) {
                    is DomainResult.Success -> it.copy(user = result.data, isLoading = false)
                    is DomainResult.Fail -> it.copy(isLoading = false, loadFailed = true)
                }
            }
        }
    }
}
