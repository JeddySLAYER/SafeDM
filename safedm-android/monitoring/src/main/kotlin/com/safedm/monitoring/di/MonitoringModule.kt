package com.safedm.monitoring.di

import com.safedm.core.domain.CrashReports
import com.safedm.core.domain.InstalledAppsRepository
import com.safedm.monitoring.AndroidCrashReports
import com.safedm.monitoring.AndroidInstalledAppsRepository

import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.monitoring.AndroidProtectionStatusRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class MonitoringModule {
    @Binds abstract fun protectionStatus(impl: AndroidProtectionStatusRepository): ProtectionStatusRepository

    @Binds abstract fun installedApps(impl: AndroidInstalledAppsRepository): InstalledAppsRepository

    @Binds abstract fun crashReports(impl: AndroidCrashReports): CrashReports
}
