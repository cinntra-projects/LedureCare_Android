package com.cinntra.ledurecare.core.session

import com.cinntra.ledurecare.feature.audit.data.AuditRepositoryImpl
import com.cinntra.ledurecare.feature.plan.data.RemotePlanRepository
import com.cinntra.ledurecare.feature.reports.data.DliRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

/**
 * Something that remembers data of the signed-in user in memory. Everything that does is told to forget it when a
 * session ends and when a new one starts, so the next person to sign in never sees the previous person's data.
 */
interface SessionScoped {
    fun clearSessionData()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionScopedModule {
    /** The set exists even if nothing is registered. */
    @Multibinds
    abstract fun sessionScoped(): Set<SessionScoped>

    @Binds @IntoSet
    abstract fun plan(impl: RemotePlanRepository): SessionScoped

    @Binds @IntoSet
    abstract fun audit(impl: AuditRepositoryImpl): SessionScoped

    @Binds @IntoSet
    abstract fun dlis(impl: DliRepositoryImpl): SessionScoped
}
