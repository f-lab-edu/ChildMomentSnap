package com.jg.childmomentsnap.core.domain.usecase

import com.jg.childmomentsnap.core.common.result.DataResult
import com.jg.childmomentsnap.core.common.result.DomainResult
import com.jg.childmomentsnap.core.domain.repository.UserRepository
import com.jg.childmomentsnap.core.model.User
import javax.inject.Inject

interface GetUserUseCase {
    /** 저장된 사용자가 없으면 Success(null)을 반환한다. */
    suspend operator fun invoke(): DomainResult<User?, String>
}

class GetUserUseCaseImpl @Inject constructor(
    private val userRepository: UserRepository
) : GetUserUseCase {
    override suspend fun invoke(): DomainResult<User?, String> {
        return when (val result = userRepository.getUser()) {
            is DataResult.Success -> DomainResult.Success(result.data)
            is DataResult.Fail -> DomainResult.Fail(result.message.orEmpty())
        }
    }
}
