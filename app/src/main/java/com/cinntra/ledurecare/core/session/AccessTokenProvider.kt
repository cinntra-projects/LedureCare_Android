package com.cinntra.ledurecare.core.session

import com.cinntra.ledurecare.core.storage.SecureKeys
import com.cinntra.ledurecare.core.storage.SecureStorage
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/** The signed-in user's access token, for the few places that need it outside an API call. */
interface AccessTokenProvider {
    suspend fun token(): String?
}

class SecureAccessTokenProvider @Inject constructor(private val storage: SecureStorage) : AccessTokenProvider {
    override suspend fun token(): String? = storage.getString(SecureKeys.AUTH_TOKEN)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AccessTokenModule {
    @Binds
    abstract fun bindAccessTokenProvider(impl: SecureAccessTokenProvider): AccessTokenProvider
}
