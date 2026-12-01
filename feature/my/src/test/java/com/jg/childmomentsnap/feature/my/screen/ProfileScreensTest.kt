package com.jg.childmomentsnap.feature.my.screen

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.SavedStateHandle
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.usecase.GetUserUseCase
import com.jg.childmomentsnap.core.domain.usecase.UpdateUserUseCase
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import com.jg.childmomentsnap.feature.my.viewmodel.MyViewModel
import com.jg.childmomentsnap.feature.my.viewmodel.ProfileEditViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileScreensTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val user = User(
        id = 7, roleType = RoleType.OTHER, babyName = "지우", birthDay = "2025-01-02",
        isPregnant = false, customRoleName = "이모"
    )
    private var lookup: DomainResult<User?, String> = DomainResult.Success(user)
    private var update: DomainResult<Boolean, String> = DomainResult.Success(true)
    private val writes = mutableListOf<User>()
    private var editCalls = 0
    private var closeCalls = 0
    private val photoUri = Uri.parse("content://photos/1")

    private val getUser = object : GetUserUseCase {
        override suspend fun invoke(): DomainResult<User?, String> = lookup
    }

    @Test fun myShowsTheStoredProfileAndOpensEditing() {
        showMy()
        compose.onNodeWithText("지우").assertIsDisplayed()
        compose.onNodeWithText("이모").assertIsDisplayed()
        compose.onNodeWithText("생일 · 2025-01-02").assertIsDisplayed()
        compose.onNodeWithText("프로필 수정").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, editCalls) }
    }

    @Test fun myShowsALegacyInvalidDateWithoutCrashing() {
        lookup = DomainResult.Success(user.copy(birthDay = "2025-02-30"))
        showMy()
        compose.onNodeWithText("생일 · 2025-02-30 (날짜를 확인해 주세요)").assertIsDisplayed()
    }

    @Test fun myCanRetryAfterAFailureAndExplainsAnEmptyProfile() {
        lookup = DomainResult.Fail("database unavailable")
        showMy()
        compose.onNodeWithText("프로필을 불러오지 못했어요. 다시 시도해 주세요.").assertIsDisplayed()
        lookup = DomainResult.Success(null)
        compose.onNodeWithText("다시 불러오기").performClick()
        compose.onNodeWithText("저장된 프로필이 없어요.", substring = true).assertIsDisplayed()
        lookup = DomainResult.Success(user)
        compose.onNodeWithText("다시 불러오기").performClick()
        compose.onNodeWithText("지우").assertIsDisplayed()
    }

    @Test fun savingWritesTheEditedProfileAndCloses() {
        showEdit()
        compose.onNodeWithTag("profile_name").performScrollTo().performTextReplacement("로아")
        compose.onNodeWithText("할머니").performScrollTo().performClick()
        compose.onNodeWithTag("profile_custom_role").assertDoesNotExist()
        compose.onNodeWithText("저장하기").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(
                listOf(user.copy(babyName = "로아", roleType = RoleType.GRANDMA, customRoleName = null)),
                writes
            )
            assertEquals(1, closeCalls)
        }
    }

    @Test fun aFailedSaveKeepsTheDraftOnScreen() {
        update = DomainResult.Fail("database unavailable")
        showEdit()
        compose.onNodeWithTag("profile_name").performScrollTo().performTextReplacement("로아")
        compose.onNodeWithText("저장하기").performScrollTo().performClick()
        compose.onNodeWithText("저장하지 못했어요.", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("profile_name").performScrollTo().assertTextContains("로아")
        compose.runOnIdle { assertEquals(0, closeCalls) }
    }

    @Test fun systemBackAsksBeforeDiscardingChanges() {
        showEdit()
        compose.onNodeWithTag("profile_name").performScrollTo().performTextReplacement("로아")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("계속 수정").performClick()
        compose.onNodeWithTag("profile_name").assertTextContains("로아")
        compose.runOnIdle { assertEquals(0, closeCalls) }

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("내용 버리기").performClick()
        compose.runOnIdle {
            assertEquals(1, closeCalls)
            assertTrue(writes.isEmpty())
        }
    }

    @Test fun aPickedPhotoKeepsReadAccessAndIsSaved() {
        showEdit()
        compose.onNodeWithText("사진 변경").performScrollTo().performClick()
        compose.onNodeWithText("저장하기").performScrollTo().performClick()
        compose.runOnIdle {
            val permission = compose.activity.contentResolver.persistedUriPermissions.single()
            assertEquals(photoUri, permission.uri)
            assertTrue(permission.isReadPermission)
            assertEquals(photoUri.toString(), writes.single().profileImageUrl)
        }
    }

    private fun showMy() {
        compose.setContent {
            val viewModel = remember { MyViewModel(getUser) }
            MyRoute(onEditProfile = { editCalls++ }, viewModel = viewModel)
        }
    }

    private fun showEdit() {
        val registryOwner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?
                ) {
                    dispatchResult(requestCode, photoUri)
                }
            }
        }
        compose.setContent {
            val viewModel = remember {
                ProfileEditViewModel(
                    SavedStateHandle(),
                    getUser,
                    object : UpdateUserUseCase {
                        override suspend fun invoke(user: User): DomainResult<Boolean, String> {
                            writes += user
                            return update
                        }
                    }
                )
            }
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                ProfileEditScreenRoute(onClose = { closeCalls++ }, viewModel = viewModel)
            }
        }
    }
}
