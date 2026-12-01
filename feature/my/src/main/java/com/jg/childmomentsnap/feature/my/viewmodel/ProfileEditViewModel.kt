package com.jg.childmomentsnap.feature.my.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.usecase.GetUserUseCase
import com.jg.childmomentsnap.core.domain.usecase.UpdateUserUseCase
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

enum class ProfileLoadError { NOT_FOUND, LOAD_FAILED }
enum class ProfileFieldError { NAME_REQUIRED, CUSTOM_ROLE_REQUIRED, BIRTH_DATE_INVALID, BIRTH_DATE_FUTURE }
enum class ProfileEditError { NOT_FOUND, SAVE_FAILED, PHOTO_FAILED }

data class ProfileEditUiState(
    /** 저장소에 있는 원본 */
    val user: User? = null,
    /** 편집 중인 값. 저장 전까지 원본과 분리한다. */
    val draft: User? = null,
    val isLoading: Boolean = false,
    val loadError: ProfileLoadError? = null,
    val fieldErrors: Set<ProfileFieldError> = emptySet(),
    val editError: ProfileEditError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
) {
    val hasUnsavedChanges: Boolean get() = draft != user
}

@HiltViewModel
class ProfileEditViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val getUserUseCase: GetUserUseCase,
    private val updateUserUseCase: UpdateUserUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileEditUiState(draft = restoreDraft()))
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        val state = _uiState.value
        if (state.isLoading || state.user != null) return
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            val result = getUserUseCase()
            _uiState.update {
                when (result) {
                    is DomainResult.Success -> {
                        val user = result.data
                        if (user == null) {
                            it.copy(isLoading = false, loadError = ProfileLoadError.NOT_FOUND)
                        } else {
                            // 프로세스 종료 전 초안이 있으면 조회한 원본으로 덮지 않는다.
                            it.copy(isLoading = false, user = user, draft = it.draft?.copy(id = user.id) ?: user)
                        }
                    }
                    is DomainResult.Fail -> it.copy(isLoading = false, loadError = ProfileLoadError.LOAD_FAILED)
                }
            }
        }
    }

    fun edit(transform: (User) -> User) {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (state.user == null || state.isSaving || state.isSaved) return
        val edited = transform(draft)
        savedStateHandle[DRAFT] = Json.encodeToString(User.serializer(), edited)
        _uiState.update { it.copy(draft = edited, fieldErrors = emptySet(), editError = null) }
    }

    fun onPhotoFailed() {
        _uiState.update { it.copy(editError = ProfileEditError.PHOTO_FAILED) }
    }

    fun save() {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (state.user == null || state.isSaving || state.isSaved) return

        val profile = draft.normalized()
        val fieldErrors = profile.validate(LocalDate.now())
        if (fieldErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = fieldErrors, editError = null) }
            return
        }

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptySet(), editError = null) }
        viewModelScope.launch {
            val result = updateUserUseCase(profile)
            when {
                result is DomainResult.Success && result.data -> {
                    savedStateHandle.remove<String>(DRAFT)
                    _uiState.update {
                        it.copy(user = profile, draft = profile, isSaving = false, isSaved = true)
                    }
                }
                result is DomainResult.Success -> _uiState.update {
                    it.copy(isSaving = false, editError = ProfileEditError.NOT_FOUND)
                }
                else -> _uiState.update {
                    it.copy(isSaving = false, editError = ProfileEditError.SAVE_FAILED)
                }
            }
        }
    }

    private fun restoreDraft(): User? = savedStateHandle.get<String>(DRAFT)?.let { json ->
        runCatching { Json.decodeFromString(User.serializer(), json) }.getOrNull()
    }

    private companion object {
        const val DRAFT = "profile_edit_draft"
    }
}

/** 온보딩과 같이 임신 중이면 생일을 비우고, 기타가 아닌 역할에는 직접 입력한 이름을 남기지 않는다. */
private fun User.normalized(): User = copy(
    babyName = babyName.trim(),
    customRoleName = customRoleName?.trim().takeIf { roleType == RoleType.OTHER },
    birthDay = if (isPregnant) "" else birthDay.trim()
)

private fun User.validate(today: LocalDate): Set<ProfileFieldError> = buildSet {
    if (babyName.isBlank()) add(ProfileFieldError.NAME_REQUIRED)
    if (roleType == RoleType.OTHER && customRoleName.isNullOrBlank()) {
        add(ProfileFieldError.CUSTOM_ROLE_REQUIRED)
    }
    if (!isPregnant) {
        val date = parseBirthDate(birthDay)
        if (date == null) {
            add(ProfileFieldError.BIRTH_DATE_INVALID)
        } else if (date > today) {
            add(ProfileFieldError.BIRTH_DATE_FUTURE)
        }
    }
}

/** yyyy-MM-dd 형식의 실제 날짜가 아니면 null. 온보딩이 검증 없이 저장한 값에도 안전하다. */
internal fun parseBirthDate(value: String): LocalDate? =
    value.takeIf { it.length == 10 }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
