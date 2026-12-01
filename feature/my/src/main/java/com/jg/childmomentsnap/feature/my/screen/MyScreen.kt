package com.jg.childmomentsnap.feature.my.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import com.jg.childmomentsnap.core.ui.component.MomentsPrimaryButton
import com.jg.childmomentsnap.core.ui.theme.Amber100
import com.jg.childmomentsnap.core.ui.theme.Amber800
import com.jg.childmomentsnap.core.ui.theme.MomentsShapes
import com.jg.childmomentsnap.core.ui.theme.MomentsTheme
import com.jg.childmomentsnap.core.ui.theme.Stone200
import com.jg.childmomentsnap.core.ui.theme.Stone800
import com.jg.childmomentsnap.core.ui.theme.Stone900
import com.jg.childmomentsnap.feature.my.R
import com.jg.childmomentsnap.feature.my.viewmodel.MyUiState
import com.jg.childmomentsnap.feature.my.viewmodel.MyViewModel
import com.jg.childmomentsnap.feature.my.viewmodel.parseBirthDate
import java.time.LocalDate

@Composable
internal fun MyRoute(
    onEditProfile: () -> Unit,
    viewModel: MyViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    MomentsTheme {
        MyScreen(state = state, onRetry = viewModel::refresh, onEditProfile = onEditProfile)
    }
}

@Composable
private fun MyScreen(
    state: MyUiState,
    onRetry: () -> Unit,
    onEditProfile: () -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 100.dp), // 하단 탭 높이
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.feature_my_title),
                style = MaterialTheme.typography.displayLarge,
                color = Stone900,
                modifier = Modifier.fillMaxWidth()
            )
            state.user?.let { ProfileCard(user = it, onEditProfile = onEditProfile) }
            when {
                state.loadFailed -> RetryMessage(R.string.feature_my_load_failed, onRetry)
                state.user != null -> Unit
                state.isLoading -> CircularProgressIndicator()
                else -> RetryMessage(R.string.feature_my_empty, onRetry)
            }
        }
    }
}

@Composable
private fun ProfileCard(user: User, onEditProfile: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MomentsShapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProfilePhoto(user.profileImageUrl, size = 96.dp)
            Text(
                text = user.babyName.ifBlank { stringResource(R.string.feature_my_name_empty) },
                style = MaterialTheme.typography.titleLarge,
                color = Stone900,
                textAlign = TextAlign.Center
            )
            Text(
                text = user.customRoleName?.takeIf { user.roleType == RoleType.OTHER && it.isNotBlank() }
                    ?: stringResource(user.roleType.labelRes()),
                style = MaterialTheme.typography.labelMedium,
                color = Amber800,
                modifier = Modifier
                    .background(Amber100, MomentsShapes.medium)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            Text(
                text = "${stringResource(R.string.feature_my_birth_date)} · ${birthDateText(user)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Stone800,
                textAlign = TextAlign.Center
            )
            MomentsPrimaryButton(
                text = stringResource(R.string.feature_my_edit),
                onClick = onEditProfile,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun birthDateText(user: User): String {
    val date = parseBirthDate(user.birthDay)
    return when {
        user.isPregnant -> stringResource(R.string.feature_my_birth_date_pregnant)
        user.birthDay.isBlank() -> stringResource(R.string.feature_my_birth_date_empty)
        date == null || date > LocalDate.now() ->
            stringResource(R.string.feature_my_birth_date_check, user.birthDay)
        else -> user.birthDay
    }
}

@StringRes
internal fun RoleType.labelRes(): Int = when (this) {
    RoleType.MOM -> R.string.feature_my_role_mom
    RoleType.DAD -> R.string.feature_my_role_dad
    RoleType.GRANDMA -> R.string.feature_my_role_grandma
    RoleType.GRANDPA -> R.string.feature_my_role_grandpa
    RoleType.OTHER -> R.string.feature_my_role_other
}

/** 사진이 없거나 원본이 지워져 읽지 못하면 뒤의 기본 아이콘이 보인다. */
@Composable
internal fun ProfilePhoto(imageUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Stone200),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = stringResource(R.string.feature_my_photo),
            tint = Color.White,
            modifier = Modifier.size(size / 2)
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun RetryMessage(@StringRes messageRes: Int, onRetry: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = Stone800,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.feature_my_retry)) }
    }
}
