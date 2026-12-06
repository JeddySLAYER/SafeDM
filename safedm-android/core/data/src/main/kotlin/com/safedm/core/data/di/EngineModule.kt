package com.safedm.core.data.di

import com.safedm.core.data.engine.AssetTextModel
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.ThreatAnalyzer
import com.safedm.engine.api.ThreatEngine
import com.safedm.engine.explain.FrenchExplainer
import com.safedm.engine.preprocessing.MessageFacts
import com.safedm.engine.preprocessing.Preprocessor
import com.safedm.engine.inference.ModelDetector
import com.safedm.engine.inference.TextModel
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
    fun threatEngine(intel: IntelSource, textModel: AssetTextModel): ThreatEngine = threatEngineWith(intel) { textModel.current() }

    /** Moteur de règles seules (tests). */
    fun threatEngine(intel: IntelSource): ThreatEngine = threatEngineWith(intel) { null }

    /** Moteur avec la source de modèle donnée. */
    fun threatEngineWith(intel: IntelSource, textModel: () -> TextModel?): ThreatEngine = ThreatAnalyzer(
        preparer = Preprocessor::prepare,
        detectors = listOf(ContextDetector(intel), UrlDetector(intel), ModelDetector(textModel)),
        scorer = WeightedRiskScorer(),
        explainer = FrenchExplainer(),
        facts = MessageFacts,
    )
}
