package com.jg.childmomentsnap.feature.my.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import com.jg.childmomentsnap.core.ui.component.MomentsPrimaryButton
import com.jg.childmomentsnap.core.ui.theme.MomentsShapes
import com.jg.childmomentsnap.core.ui.theme.MomentsTheme
import com.jg.childmomentsnap.core.ui.theme.PrimaryAmber
import com.jg.childmomentsnap.core.ui.theme.Stone300
import com.jg.childmomentsnap.core.ui.theme.Stone800
import com.jg.childmomentsnap.feature.my.R
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileEditError
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileEditUiState
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileEditViewModel
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileFieldError
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileLoadError

@Composable
internal fun ProfileEditScreenRoute(
    onClose: () -> Unit,
    viewModel: ProfileEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(state.isSaved) { if (state.isSaved) currentOnClose() }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val requestBack: () -> Unit = {
        if (!state.isSaving) {
            if (state.hasUnsavedChanges) confirmDiscard = true else onClose()
        }
    }
    BackHandler(enabled = state.isSaving || state.hasUnsavedChanges, onBack = requestBack)

    MomentsTheme {
        ProfileEditScreen(
            state = state,
            onBack = requestBack,
            onRetry = viewModel::load,
            onEdit = viewModel::edit,
            onPhotoFailed = viewModel::onPhotoFailed,
            onSave = viewModel::save
        )
        if (confirmDiscard) {
            AlertDialog(
                onDismissRequest = { confirmDiscard = false },
                title = { Text(stringResource(R.string.feature_my_discard_title)) },
                text = { Text(stringResource(R.string.feature_my_discard_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDiscard = false
                        onClose()
                    }) { Text(stringResource(R.string.feature_my_discard)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDiscard = false }) {
                        Text(stringResource(R.string.feature_my_continue))
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditScreen(
    state: ProfileEditUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: ((User) -> User) -> Unit,
    onPhotoFailed: () -> Unit,
    onSave: () -> Unit
) {
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_my_edit)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isSaving) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.feature_my_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val draft = state.draft
        if (state.user != null && draft != null) {
            ProfileForm(
                state = state,
                draft = draft,
                onEdit = onEdit,
                onPhotoFailed = onPhotoFailed,
                onSave = onSave,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                when (state.loadError) {
                    ProfileLoadError.NOT_FOUND -> RetryMessage(R.string.feature_my_empty, onRetry)
                    ProfileLoadError.LOAD_FAILED -> RetryMessage(R.string.feature_my_load_failed, onRetry)
                    null -> CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun ProfileForm(
    state: ProfileEditUiState,
    draft: User,
    onEdit: ((User) -> User) -> Unit,
    onPhotoFailed: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = !state.isSaving
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PhotoEditor(
            imageUrl = draft.profileImageUrl,
            enabled = enabled,
            onPhotoChange = { uri -> onEdit { it.copy(profileImageUrl = uri) } },
            onPhotoFailed = onPhotoFailed
        )
        ProfileTextField(
            value = draft.babyName,
            onValueChange = { value -> onEdit { it.copy(babyName = value) } },
            labelRes = R.string.feature_my_name_label,
            errorRes = R.string.feature_my_error_name
                .takeIf { ProfileFieldError.NAME_REQUIRED in state.fieldErrors },
            enabled = enabled,
            testTag = "profile_name"
        )
        RoleSelector(
            selected = draft.roleType,
            enabled = enabled,
            onSelect = { role -> onEdit { it.copy(roleType = role) } }
        )
        if (draft.roleType == RoleType.OTHER) {
            ProfileTextField(
                value = draft.customRoleName.orEmpty(),
                onValueChange = { value -> onEdit { it.copy(customRoleName = value.ifEmpty { null }) } },
                labelRes = R.string.feature_my_custom_role_label,
                placeholderRes = R.string.feature_my_custom_role_placeholder,
                errorRes = R.string.feature_my_error_custom_role
                    .takeIf { ProfileFieldError.CUSTOM_ROLE_REQUIRED in state.fieldErrors },
                enabled = enabled,
                testTag = "profile_custom_role"
            )
        }
        ProfileTextField(
            value = draft.birthDay,
            onValueChange = { value -> onEdit { it.copy(birthDay = value) } },
            labelRes = R.string.feature_my_birth_date,
            placeholderRes = R.string.feature_my_birth_date_placeholder,
            errorRes = when {
                ProfileFieldError.BIRTH_DATE_INVALID in state.fieldErrors -> R.string.feature_my_error_birth_date
                ProfileFieldError.BIRTH_DATE_FUTURE in state.fieldErrors -> R.string.feature_my_error_birth_date_future
                else -> null
            },
            enabled = enabled && !draft.isPregnant,
            testTag = "profile_birth_date"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = draft.isPregnant,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { checked -> onEdit { it.copy(isPregnant = checked) } }
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = draft.isPregnant, onCheckedChange = null, enabled = enabled)
            Text(
                text = stringResource(R.string.feature_my_pregnant),
                style = MaterialTheme.typography.bodyMedium,
                color = Stone800
            )
        }
        state.editError?.let { error ->
            Text(
                text = stringResource(error.messageRes()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        MomentsPrimaryButton(
            text = stringResource(if (state.isSaving) R.string.feature_my_saving else R.string.feature_my_save),
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 원본을 불러온 뒤에만 표시한다. 프로세스가 복원되면 선택 결과는 launcher가 등록될 때 전달되므로
 * 초안이 준비되기 전에 결과를 받아 잃어버리지 않는다.
 */
// ponytail: 바꾸거나 취소한 사진의 읽기 권한은 회수하지 않는다. 앱당 보관 한도(128/512개)에 닿으면 오래된 권한부터 정리된다.
@Composable
private fun PhotoEditor(
    imageUrl: String?,
    enabled: Boolean,
    onPhotoChange: (String?) -> Unit,
    onPhotoFailed: () -> Unit
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                // 앱을 다시 실행해도 사진을 읽을 수 있을 때만 초안에 넣는다.
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                onPhotoChange(uri.toString())
            } catch (_: SecurityException) {
                onPhotoFailed()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProfilePhoto(imageUrl, size = 112.dp)
        Row {
            TextButton(
                enabled = enabled,
                onClick = {
                    try {
                        picker.launch(arrayOf("image/*"))
                    } catch (_: ActivityNotFoundException) {
                        onPhotoFailed()
                    }
                }
            ) { Text(stringResource(R.string.feature_my_photo_change)) }
            if (imageUrl != null) {
                TextButton(enabled = enabled, onClick = { onPhotoChange(null) }) {
                    Text(stringResource(R.string.feature_my_photo_remove))
                }
            }
        }
    }
}

@Composable
private fun RoleSelector(selected: RoleType, enabled: Boolean, onSelect: (RoleType) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.feature_my_role_label),
            style = MaterialTheme.typography.labelMedium,
            color = Stone800
        )
        RoleType.entries.chunked(3).forEach { roles ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                roles.forEach { role ->
                    FilterChip(
                        selected = role == selected,
                        onClick = { onSelect(role) },
                        enabled = enabled,
                        label = { Text(stringResource(role.labelRes())) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    @StringRes errorRes: Int?,
    enabled: Boolean,
    testTag: String,
    @StringRes placeholderRes: Int? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        enabled = enabled,
        singleLine = true,
        isError = errorRes != null,
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholderRes?.let { { Text(stringResource(it)) } },
        supportingText = errorRes?.let { { Text(stringResource(it)) } },
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = MomentsShapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryAmber,
            unfocusedBorderColor = Stone300
        )
    )
}

@StringRes
private fun ProfileEditError.messageRes(): Int = when (this) {
    ProfileEditError.NOT_FOUND -> R.string.feature_my_error_not_found
    ProfileEditError.SAVE_FAILED -> R.string.feature_my_error_save
    ProfileEditError.PHOTO_FAILED -> R.string.feature_my_error_photo
}
