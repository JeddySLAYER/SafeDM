package com.safedm.core.data.engine

import android.content.Context
import android.content.pm.ApplicationInfo
import com.safedm.engine.inference.TextModel
import com.safedm.engine.inference.TextScorer
import com.safedm.engine.inference.TextTokenizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ModelCard(
    val fixture: Boolean = false,
    @SerialName("tokenizer_version") val tokenizerVersion: Int,
    val validation: Validation,
) {
    @Serializable
    data class Validation(val threshold: Float, @SerialName("alert_threshold") val alertThreshold: Float = Float.MAX_VALUE)
}

/**
 * Charge le petit modèle LiteRT livré dans `assets/text_model/` (modèle + fiche). Sans fichier, avec un
 * découpage d'une autre version ou avec un modèle de test dans une version publiée : aucun modèle, et
 * l'app fonctionne avec ses règles seules. Un modèle ne s'active jamais à moitié.
 */
@Singleton
internal class AssetTextModel @Inject constructor(@ApplicationContext private val context: Context) {
    private val loaded: TextModel? by lazy {
        runCatching(::load).onFailure { android.util.Log.w(TAG, "Modèle de texte non chargé", it) }.getOrNull()
            .also { android.util.Log.i(TAG, if (it == null) "Pas de modèle de texte : règles seules" else "Modèle de texte actif, seuil ${it.threshold}") }
    }

    fun current(): TextModel? = loaded

    private fun load(): TextModel? {
        val assets = context.assets
        if (assets.list(DIR)?.contains(MODEL_FILE) != true) return null
        val card = Json { ignoreUnknownKeys = true }.decodeFromString<ModelCard>(assets.open("$DIR/$CARD_FILE").bufferedReader().use { it.readText() })
        if (card.tokenizerVersion != TextTokenizer.VERSION) return null
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (card.fixture && !debuggable) return null
        val bytes = assets.open("$DIR/$MODEL_FILE").use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes).also { it.rewind() }
        return TextModel(LiteRtScorer(Interpreter(buffer, Interpreter.Options().setNumThreads(1))), card.validation.threshold, card.validation.alertThreshold)
    }

    private companion object {
        const val TAG = "SafeDmModel"
        const val DIR = "text_model"
        const val MODEL_FILE = "safedm_text.tflite"
        const val CARD_FILE = "model_card.json"
    }
}

/** Un interpréteur LiteRT n'est pas réentrant : les appels sont sérialisés (le modèle répond en moins d'une milliseconde). */
private class LiteRtScorer(private val interpreter: Interpreter) : TextScorer {
    private val input = Array(1) { IntArray(TextTokenizer.MAX_NGRAMS) }
    private val output = Array(1) { FloatArray(1) }

    @Synchronized
    override fun score(ids: IntArray): Float {
        System.arraycopy(ids, 0, input[0], 0, TextTokenizer.MAX_NGRAMS)
        interpreter.run(input, output)
        return output[0][0]
    }
}
