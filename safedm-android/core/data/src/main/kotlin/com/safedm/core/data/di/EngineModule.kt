package com.safedm.core.data.di

import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.ThreatAnalyzer
import com.safedm.engine.api.ThreatEngine
import com.safedm.engine.explain.FrenchExplainer
import com.safedm.engine.preprocessing.MessageFacts
import com.safedm.engine.preprocessing.Preprocessor
import com.safedm.engine.rules.ContextDetector
import com.safedm.engine.scoring.WeightedRiskScorer
import com.safedm.engine.url.UrlDetector
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Assemblage du moteur. Ajouter un détecteur (usurpation, modèle entraîné…) = une entrée
 * de plus dans la liste ; les autres briques ne changent pas.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object EngineModule {
    @Provides
    @Singleton
    fun threatEngine(intel: IntelSource): ThreatEngine = ThreatAnalyzer(
        preparer = Preprocessor::prepare,
        detectors = listOf(ContextDetector(intel), UrlDetector(intel)),
        scorer = WeightedRiskScorer(),
        explainer = FrenchExplainer(),
        facts = MessageFacts,
    )
}
