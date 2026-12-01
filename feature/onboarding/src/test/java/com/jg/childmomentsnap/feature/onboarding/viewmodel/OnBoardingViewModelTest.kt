package com.jg.childmomentsnap.feature.onboarding.viewmodel

import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.usecase.SetUserUseCase
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class OnBoardingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(dispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    @Test fun `선택한_사진을_다른_정보와_함께_저장한다`() = runTest(dispatcher) {
        val saved = mutableListOf<User>()
        val model = OnBoardingViewModel(object : SetUserUseCase {
            override suspend fun invoke(user: User): DomainResult<Boolean, String> {
                saved += user
                return DomainResult.Success(true)
            }
        })
        model.onRoleSelect(RoleType.MOM.role)
        model.onNameChange("지우")
        model.onProfileImageChange("content://photos/1")
        model.onBirthDateChange("2025-01-02")
        model.onCompleteOnboarding()
        advanceUntilIdle()

        assertEquals(
            User(
                roleType = RoleType.MOM, babyName = "지우", birthDay = "2025-01-02",
                isPregnant = false, profileImageUrl = "content://photos/1"
            ),
            saved.single()
        )
    }
}
