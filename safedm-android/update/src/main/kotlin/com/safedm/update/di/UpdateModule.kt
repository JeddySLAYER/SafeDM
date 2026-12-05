package com.safedm.update.di

import com.safedm.core.domain.DetectionUpdates
import com.safedm.core.domain.QuizRepository
import com.safedm.engine.api.IntelSource
import com.safedm.update.IntelRepository
import com.safedm.update.PackQuizRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface UpdateModule {
    @Binds fun intel(impl: IntelRepository): IntelSource

    @Binds fun updates(impl: IntelRepository): DetectionUpdates

    @Binds fun quiz(impl: PackQuizRepository): QuizRepository
}
