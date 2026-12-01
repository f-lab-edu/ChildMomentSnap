package com.jg.childmomentsnap.core.domain.usecase

import com.jg.childmomentsnap.core.common.result.DataResult
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.repository.UserRepository
import com.jg.childmomentsnap.core.model.User
import javax.inject.Inject

interface UpdateUserUseCase {
    /** 수정할 사용자가 없으면 Success(false)를 반환하고 새로 만들지 않는다. */
    suspend operator fun invoke(user: User): DomainResult<Boolean, String>
}

class UpdateUserUseCaseImpl @Inject constructor(
    private val userRepository: UserRepository
) : UpdateUserUseCase {
    override suspend fun invoke(user: User): DomainResult<Boolean, String> {
        return when (val result = userRepository.updateUser(user)) {
            is DataResult.Success -> DomainResult.Success(result.data)
            is DataResult.Fail -> DomainResult.Fail(result.message.orEmpty())
        }
    }
}
