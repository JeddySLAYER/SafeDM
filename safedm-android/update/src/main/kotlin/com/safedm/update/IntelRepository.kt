package com.safedm.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import com.safedm.core.domain.DetectionRules
import com.safedm.core.domain.DetectionUpdates
import com.safedm.core.domain.QuizChoice
import com.safedm.core.domain.QuizQuestion
import com.safedm.core.domain.UpdateCheck
import com.safedm.core.model.ThreatCategory
import com.safedm.core.network.NetworkConfig
import com.safedm.core.network.api.SafeDmApi
import com.safedm.engine.api.IntelPack
import com.safedm.engine.api.IntelSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Source des connaissances du moteur et des mises à jour signées. Le paquet actif est chargé
 * (et revérifié) une fois, puis remplacé d'un coup quand un nouveau est installé : une analyse
 * voit toujours un paquet complet, jamais un mélange.
 */
@Singleton
internal class IntelRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val api: SafeDmApi,
) : IntelSource, DetectionUpdates {
    private val installer = IntelInstaller(
        dir = File(context.filesDir, "intel"),
        publicKeySpki = NetworkConfig.intelPublicKey,
        appVersion = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0)),
    )
    private val mutex = Mutex()

    @Volatile private var pack: IntelPack = IntelPack.Empty

    /** Questions du Défi apportées par le paquet actif. */
    @Volatile var quiz: List<QuizQuestion> = emptyList()
        private set
    private val state = MutableStateFlow(DetectionRules())
    override val rules: StateFlow<DetectionRules> = state.asStateFlow()

    @Volatile private var loaded = false

    /** Premier appel : lecture du disque (rapide, quelques Ko à 2 Mo). */
    override fun current(): IntelPack {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    installer.load()?.let(::activate)
                    loaded = true
                }
            }
        }
        return pack
    }

    override suspend fun checkNow(): UpdateCheck = withContext(Dispatchers.IO) {
        mutex.withLock {
            current()
            if (!installer.enabled) return@withLock UpdateCheck.Disabled
            try {
                val m = api.intelManifest()
                val manifest = IntelManifest(m.schema, m.version, m.size, m.sha256, m.signature, m.minAppVersion)
                if (!installer.isNewer(manifest)) return@withLock UpdateCheck.UpToDate
                if (manifest.size > IntelInstaller.MAX_BYTES) return@withLock UpdateCheck.Rejected("paquet trop gros")
                val bytes = api.intelBundle(manifest.version).use { it.bytes() }
                activate(installer.install(manifest, bytes))
                UpdateCheck.Installed(manifest.version)
            } catch (e: IntelRejected) {
                UpdateCheck.Rejected(e.message.orEmpty())
            } catch (e: retrofit2.HttpException) {
                // 404 : rien n'est encore publié.
                if (e.code() == 404) UpdateCheck.UpToDate else UpdateCheck.Offline
            } catch (_: IOException) {
                UpdateCheck.Offline
            }
        }
    }

    private fun activate(loaded: LoadedIntel) {
        pack = loaded.pack
        quiz = loaded.bundle.quiz.map { q ->
            QuizQuestion(
                id = q.id,
                category = ThreatCategory.entries.firstOrNull { it.name == q.category },
                prompt = q.prompt,
                choices = q.choices.map { QuizChoice(it.text, it.correct) },
                explanation = q.explanation.orEmpty(),
                message = q.message,
                sender = q.sender,
            )
        }
        state.value = DetectionRules(loaded.pack.version, loaded.installedAt, loaded.pack.blockedDomains.size, loaded.rolledBack)
    }
}
