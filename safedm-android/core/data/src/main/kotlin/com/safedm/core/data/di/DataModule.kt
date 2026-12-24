package com.safedm.core.data.di

import com.safedm.core.data.engine.EngineContentChecker
import com.safedm.core.data.engine.EngineLinkInspector
import com.safedm.core.data.repository.DataStoreGuideProgressRepository
import com.safedm.core.data.repository.DataStoreUserPreferencesRepository
import com.safedm.core.data.repository.DefaultAuthRepository
import com.safedm.core.data.repository.DefaultLegalRepository
import com.safedm.core.data.repository.DefaultReportRepository
import com.safedm.core.data.repository.RoomAlertRepository
import com.safedm.core.data.repository.RoomNewsRepository
import com.safedm.core.data.repository.NetworkCommunityRepository
import com.safedm.core.data.repository.NetworkLinkReputationRepository
import com.safedm.core.data.repository.NetworkFileReputationRepository
import com.safedm.core.data.file.AndroidFileInspector
import com.safedm.core.data.repository.DataStoreMonitoringActivityRepository
import com.safedm.core.data.engine.EngineIncomingAnalyzer
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.ContentChecker
import com.safedm.core.domain.GuideProgressRepository
import com.safedm.core.domain.LegalRepository
import com.safedm.core.domain.LinkInspector
import com.safedm.core.domain.IncomingMessageAnalyzer
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.domain.NewsRepository
import com.safedm.core.domain.CommunityRepository
import com.safedm.core.domain.LinkReputationRepository
import com.safedm.core.domain.FileReputationRepository
import com.safedm.core.domain.FileInspector
import com.safedm.core.domain.ReportRepository
import com.safedm.core.domain.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Liaisons domaine → données. */
@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds fun alerts(impl: RoomAlertRepository): AlertRepository

    @Binds fun checker(impl: EngineContentChecker): ContentChecker

    @Binds fun links(impl: EngineLinkInspector): LinkInspector

    @Binds fun preferences(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository

    @Binds fun auth(impl: DefaultAuthRepository): AuthRepository

    @Binds fun reports(impl: DefaultReportRepository): ReportRepository

    @Binds fun legal(impl: DefaultLegalRepository): LegalRepository

    @Binds fun guide(impl: DataStoreGuideProgressRepository): GuideProgressRepository

    @Binds fun news(impl: RoomNewsRepository): NewsRepository

    @Binds fun community(impl: NetworkCommunityRepository): CommunityRepository
    @Binds fun linkReputation(impl: NetworkLinkReputationRepository): LinkReputationRepository
    @Binds fun fileReputation(impl: NetworkFileReputationRepository): FileReputationRepository
    @Binds fun fileInspector(impl: AndroidFileInspector): FileInspector

    @Binds fun incoming(impl: EngineIncomingAnalyzer): IncomingMessageAnalyzer

    @Binds fun monitoringActivity(impl: DataStoreMonitoringActivityRepository): MonitoringActivityRepository
}
