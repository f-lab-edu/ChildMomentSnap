package com.jg.database.user

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jg.childmomentsnap.database.dao.UserDao
import com.jg.childmomentsnap.database.entity.UserEntity
import com.jg.childmomentsnap.database.entity.UserProfileUpdate
import com.jg.childmomentsnap.database.room.UserDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UserDaoTest {
    private lateinit var database: UserDatabase
    private lateinit var userDao: UserDao

    private val original = UserEntity(
        id = 7, roleType = "other", customRoleName = "이모", profileImageUrl = "content://photos/1",
        babyName = "지우", birthDay = "2025.01.02", isPregnant = false, createdAt = "2025-02-03 04:05:06"
    )
    private val update = UserProfileUpdate(
        id = 7, roleType = "mom", customRoleName = null, profileImageUrl = "content://photos/2",
        babyName = "로아", birthDay = "", isPregnant = true
    )

    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userDao = database.userDao()
    }

    @After fun tearDown() { database.close() }

    @Test fun `프로필_수정은_모든_항목을_바꾸고_id와_생성시각과_행수를_보존한다`() = runTest {
        userDao.insertUser(original)

        assertEquals(1, userDao.updateUser(update))

        assertEquals(
            original.copy(
                roleType = "mom", customRoleName = null, profileImageUrl = "content://photos/2",
                babyName = "로아", birthDay = "", isPregnant = true
            ),
            userDao.getUser()
        )
        assertEquals(1, rowCount())
    }

    @Test fun `없는_id의_수정은_기존_행을_바꾸거나_새_행을_만들지_않는다`() = runTest {
        assertEquals(0, userDao.updateUser(update))
        assertNull(userDao.getUser())

        userDao.insertUser(original)
        listOf(8L, 0L, -1L).forEach { id ->
            assertEquals(0, userDao.updateUser(update.copy(id = id)))
        }
        assertEquals(original, userDao.getUser())
        assertEquals(1, rowCount())
    }

    private fun rowCount(): Int = database.query("SELECT COUNT(*) FROM user_table", null).use {
        it.moveToFirst()
        it.getInt(0)
    }
}
