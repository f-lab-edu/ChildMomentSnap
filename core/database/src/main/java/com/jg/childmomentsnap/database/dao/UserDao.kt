package com.jg.childmomentsnap.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jg.childmomentsnap.database.entity.UserEntity
import com.jg.childmomentsnap.database.entity.UserProfileUpdate

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    /** @return 수정된 행 수. 해당 id가 없으면 0이며 새 행을 만들지 않는다. */
    @Update(entity = UserEntity::class)
    suspend fun updateUser(profile: UserProfileUpdate): Int

    @Delete
    suspend fun deleteUser(user: UserEntity)

    @Query("SELECT * FROM user_table ORDER BY id LIMIT 1")
    suspend fun getUser(): UserEntity?
}