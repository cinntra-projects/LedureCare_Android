package com.cinntra.ledurecare.feature.admin.data

import com.cinntra.ledurecare.feature.admin.domain.SlaRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SlaProvidesModule {
    @Provides
    @Singleton
    fun provideSlaApi(retrofit: Retrofit): SlaApi = retrofit.create(SlaApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SlaBindsModule {
    @Binds
    abstract fun bindSlaRepository(impl: SlaRepositoryImpl): SlaRepository
}
