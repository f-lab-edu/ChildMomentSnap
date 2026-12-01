package com.jg.childmomentsnap.core.data.datasource.local

import com.jg.childmomentsnap.database.entity.UserEntity
import com.jg.childmomentsnap.database.entity.UserProfileUpdate

interface UserLocalDataSource {
    suspend fun insertUser(user: UserEntity)
    suspend fun updateUser(profile: UserProfileUpdate): Int
    suspend fun deleteUser(user: UserEntity)
    suspend fun getUser(): UserEntity?
}