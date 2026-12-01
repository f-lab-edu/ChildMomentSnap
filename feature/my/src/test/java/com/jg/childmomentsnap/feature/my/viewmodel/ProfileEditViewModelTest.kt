package com.jg.childmomentsnap.feature.my.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.usecase.GetUserUseCase
import com.jg.childmomentsnap.core.domain.usecase.UpdateUserUseCase
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProfileEditViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val user = User(
        id = 7, roleType = RoleType.MOM, babyName = "지우", birthDay = "2025-01-02", isPregnant = false
    )
    private var lookup: DomainResult<User?, String> = DomainResult.Success(user)
    private var update: suspend (User) -> DomainResult<Boolean, String> = { DomainResult.Success(true) }
    private val writes = mutableListOf<User>()

    @Before fun setup() { Dispatchers.setMain(dispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private fun model(handle: SavedStateHandle = SavedStateHandle()) = ProfileEditViewModel(
        handle,
        object : GetUserUseCase {
            override suspend fun invoke(): DomainResult<User?, String> = lookup
        },
        object : UpdateUserUseCase {
            override suspend fun invoke(user: User): DomainResult<Boolean, String> {
                writes += user
                return update(user)
            }
        }
    )

    @Test fun `조회_실패와_빈_정보를_구분하고_재시도한다`() = runTest(dispatcher) {
        lookup = DomainResult.Fail("DB 오류")
        val model = model()
        advanceUntilIdle()
        assertEquals(ProfileLoadError.LOAD_FAILED, model.uiState.value.loadError)
        assertFalse(model.uiState.value.hasUnsavedChanges)

        lookup = DomainResult.Success(null)
        model.load()
        advanceUntilIdle()
        assertEquals(ProfileLoadError.NOT_FOUND, model.uiState.value.loadError)

        lookup = DomainResult.Success(user)
        model.load()
        advanceUntilIdle()
        assertNull(model.uiState.value.loadError)
        assertEquals(user, model.uiState.value.draft)
    }

    @Test fun `빈_이름과_빈_기타_역할은_저장하지_않는다`() = runTest(dispatcher) {
        val model = model()
        advanceUntilIdle()
        model.edit { it.copy(babyName = "  ", roleType = RoleType.OTHER, customRoleName = " ") }
        model.save()
        advanceUntilIdle()
        assertEquals(
            setOf(ProfileFieldError.NAME_REQUIRED, ProfileFieldError.CUSTOM_ROLE_REQUIRED),
            model.uiState.value.fieldErrors
        )
        assertTrue(writes.isEmpty())
    }

    @Test fun `출산_후에는_실제로_있는_오늘까지의_날짜만_저장한다`() = runTest(dispatcher) {
        val model = model()
        advanceUntilIdle()
        listOf("", "2025.01.02", "2025-02-30", "25-01-02", "-0001-01-01").forEach { value ->
            model.edit { it.copy(birthDay = value) }
            model.save()
            assertEquals(value, setOf(ProfileFieldError.BIRTH_DATE_INVALID), model.uiState.value.fieldErrors)
        }
        model.edit { it.copy(birthDay = LocalDate.now().plusDays(2).toString()) }
        model.save()
        assertEquals(setOf(ProfileFieldError.BIRTH_DATE_FUTURE), model.uiState.value.fieldErrors)
        advanceUntilIdle()
        assertTrue(writes.isEmpty())

        model.edit { it.copy(birthDay = LocalDate.now().toString()) }
        model.save()
        advanceUntilIdle()
        assertTrue(model.uiState.value.isSaved)
    }

    @Test fun `임신중이면_날짜를_검사하지_않고_비우며_해제하면_입력값이_남아있다`() = runTest(dispatcher) {
        val model = model()
        advanceUntilIdle()
        model.edit { it.copy(birthDay = "잘못된 날짜", isPregnant = true) }
        model.edit { it.copy(isPregnant = false) }
        assertEquals("잘못된 날짜", model.uiState.value.draft?.birthDay)

        model.edit { it.copy(isPregnant = true) }
        model.save()
        advanceUntilIdle()
        assertEquals(user.copy(birthDay = "", isPregnant = true), writes.single())
    }

    @Test fun `저장할_때_공백과_쓰지_않는_기타_역할을_정리하고_id를_유지한다`() = runTest(dispatcher) {
        val model = model()
        advanceUntilIdle()
        model.edit {
            it.copy(
                babyName = " 로아 ", roleType = RoleType.DAD, customRoleName = "삼촌",
                birthDay = " 2025-03-04 ", profileImageUrl = "content://photos/2"
            )
        }
        model.save()
        advanceUntilIdle()
        val saved = User(
            id = 7, roleType = RoleType.DAD, babyName = "로아", birthDay = "2025-03-04",
            isPregnant = false, profileImageUrl = "content://photos/2"
        )
        assertEquals(saved, writes.single())
        assertEquals(saved, model.uiState.value.user)
        assertFalse(model.uiState.value.hasUnsavedChanges)
    }

    @Test fun `저장_실패와_없는_행은_초안과_원본을_유지하고_다시_저장할_수_있다`() = runTest(dispatcher) {
        val model = model()
        advanceUntilIdle()
        model.edit { it.copy(babyName = "로아") }

        update = { DomainResult.Success(false) }
        model.save()
        advanceUntilIdle()
        assertEquals(ProfileEditError.NOT_FOUND, model.uiState.value.editError)

        update = { DomainResult.Fail("실패") }
        model.save()
        advanceUntilIdle()
        assertEquals(ProfileEditError.SAVE_FAILED, model.uiState.value.editError)
        assertEquals("로아", model.uiState.value.draft?.babyName)
        assertEquals(user, model.uiState.value.user)
        assertTrue(model.uiState.value.hasUnsavedChanges)
        assertFalse(model.uiState.value.isSaved)

        update = { DomainResult.Success(true) }
        model.save()
        advanceUntilIdle()
        assertTrue(model.uiState.value.isSaved)
    }

    @Test fun `저장중에는_중복저장과_편집을_막는다`() = runTest(dispatcher) {
        val pending = CompletableDeferred<DomainResult<Boolean, String>>()
        update = { pending.await() }
        val model = model()
        advanceUntilIdle()
        model.edit { it.copy(babyName = "로아") }
        model.save()
        model.save()
        runCurrent()
        model.save()
        model.edit { it.copy(babyName = "다른 이름") }
        assertTrue(model.uiState.value.isSaving)

        pending.complete(DomainResult.Success(true))
        advanceUntilIdle()
        model.save()
        advanceUntilIdle()
        assertEquals(listOf("로아"), writes.map { it.babyName })
        assertEquals("로아", model.uiState.value.user?.babyName)
    }

    @Test fun `복원한_초안은_조회_실패와_재시도_뒤에도_유지하고_저장하면_지운다`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val first = model(handle)
        advanceUntilIdle()
        first.edit { it.copy(babyName = "로아", profileImageUrl = "content://photos/2") }

        val restoredHandle = copyOf(handle)
        lookup = DomainResult.Fail("DB 오류")
        val restored = model(restoredHandle)
        advanceUntilIdle()
        assertTrue(restored.uiState.value.hasUnsavedChanges)

        lookup = DomainResult.Success(user)
        restored.load()
        advanceUntilIdle()
        assertEquals(user, restored.uiState.value.user)
        assertEquals(
            user.copy(babyName = "로아", profileImageUrl = "content://photos/2"),
            restored.uiState.value.draft
        )

        restored.save()
        advanceUntilIdle()
        val afterSave = model(copyOf(restoredHandle))
        advanceUntilIdle()
        assertFalse(afterSave.uiState.value.hasUnsavedChanges)
    }

    @Test fun `읽을_수_없는_복원값은_버리고_저장된_정보를_연다`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val first = model(handle)
        advanceUntilIdle()
        first.edit { it.copy(babyName = "로아") }

        val broken = model(SavedStateHandle(mapOf(handle.keys().single() to "{broken")))
        advanceUntilIdle()
        assertEquals(user, broken.uiState.value.draft)
    }

    private fun copyOf(handle: SavedStateHandle) = SavedStateHandle(
        handle.keys().associateWith { handle.get<Any?>(it) }
    )
}
