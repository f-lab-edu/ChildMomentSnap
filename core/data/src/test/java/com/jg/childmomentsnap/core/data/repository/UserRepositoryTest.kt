package com.jg.childmomentsnap.core.data.repository

import com.jg.childmomentsnap.core.common.result.DataResult
import com.jg.childmomentsnap.core.data.datasource.local.UserLocalDataSource
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import com.jg.childmomentsnap.database.entity.UserEntity
import com.jg.childmomentsnap.database.entity.UserProfileUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class UserRepositoryTest {
    private val local = FakeLocal()
    private val repository = UserRepositoryImpl(local)
    private val user = User(
        id = 7, roleType = RoleType.OTHER, babyName = "지우", birthDay = "2025-01-02",
        isPregnant = false, customRoleName = "이모", profileImageUrl = "content://photos/1"
    )

    @Test fun `수정은_모든_항목을_전달하고_바뀐_행수로_성공을_판단한다`() = runTest {
        assertEquals(DataResult.Success(true), repository.updateUser(user))
        assertEquals(
            UserProfileUpdate(7, "other", "이모", "content://photos/1", "지우", "2025-01-02", false),
            local.updates.single()
        )
        local.affectedRows = 0
        assertEquals(DataResult.Success(false), repository.updateUser(user))
    }

    @Test fun `유효하지_않은_id는_저장소에_전달하지_않는다`() = runTest {
        assertEquals(DataResult.Success(false), repository.updateUser(user.copy(id = 0)))
        assertEquals(DataResult.Success(false), repository.updateUser(user.copy(id = -1)))
        assertTrue(local.updates.isEmpty())
    }

    @Test fun `수정_예외는_실패로_전달하고_취소는_전파한다`() = runTest {
        val failure = IllegalStateException("database unavailable")
        local.failure = failure
        assertSame(failure, (repository.updateUser(user) as DataResult.Fail).throwable)

        local.failure = CancellationException("cancel")
        try {
            repository.updateUser(user)
            fail("취소를 전달해야 합니다")
        } catch (_: CancellationException) { }
    }

    @Test fun `저장된_이상한_날짜와_알_수_없는_역할도_조회한다`() = runTest {
        local.user = UserEntity(
            id = 7, roleType = "future-role", babyName = "지우",
            birthDay = "2025-02-30", createdAt = "2025-02-03 04:05:06"
        )
        val result = repository.getUser() as DataResult.Success<User?>
        assertEquals("2025-02-30", result.data?.birthDay)
        assertEquals(RoleType.OTHER, result.data?.roleType)
    }

    private class FakeLocal : UserLocalDataSource {
        var user: UserEntity? = null
        var affectedRows = 1
        var failure: Exception? = null
        val updates = mutableListOf<UserProfileUpdate>()
        override suspend fun updateUser(profile: UserProfileUpdate): Int {
            failure?.let { throw it }
            updates += profile
            return affectedRows
        }
        override suspend fun getUser(): UserEntity? = user
        override suspend fun insertUser(user: UserEntity): Unit = error("Insert must not be called")
        override suspend fun deleteUser(user: UserEntity): Unit = error("Unexpected delete")
    }
}
