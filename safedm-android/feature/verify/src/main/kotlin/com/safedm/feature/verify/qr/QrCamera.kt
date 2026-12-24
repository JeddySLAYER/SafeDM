package com.safedm.feature.verify.qr

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

internal fun qrScanner(): BarcodeScanner =
    BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())

/**
 * Aperçu caméra arrière + décodage continu. [onDecoded] n'est appelé qu'une fois.
 * La caméra est libérée dès que l'écran quitte la composition ou passe en arrière-plan.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
internal fun QrCameraPreview(
    torchOn: Boolean,
    onTorchAvailable: (Boolean) -> Unit,
    onDecoded: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnDecoded by rememberUpdatedState(onDecoded)
    val latestOnTorch by rememberUpdatedState(onTorchAvailable)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val preview = Preview.Builder().build().apply { setSurfaceProvider { surfaceRequest = it } }
        val scanner = qrScanner()
        val executor = Executors.newSingleThreadExecutor()
        val done = AtomicBoolean(false)
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply {
                setAnalyzer(executor) { frame ->
                    val image = frame.image
                    if (image == null || done.get()) {
                        frame.close()
                        return@setAnalyzer
                    }
                    scanner.process(InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees))
                        .addOnSuccessListener { codes ->
                            val value = codes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }
                            if (value != null && done.compareAndSet(false, true)) latestOnDecoded(value)
                        }
                        .addOnCompleteListener { frame.close() }
                }
            }
        try {
            provider.unbindAll()
            camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis).also {
                latestOnTorch(it.cameraInfo.hasFlashUnit())
            }
            awaitCancellation()
        } finally {
            provider.unbind(preview, analysis)
            camera = null
            scanner.close()
            executor.shutdown()
        }
    }
    LaunchedEffect(camera, torchOn) { camera?.cameraControl?.enableTorch(torchOn) }

    surfaceRequest?.let { CameraXViewfinder(surfaceRequest = it, modifier = modifier, contentScale = ContentScale.Crop) }
}

/** Décode un QR dans une image (capture d'écran reçue sur WhatsApp, par exemple). Null si aucun. */
internal suspend fun decodeQrFromImage(context: Context, uri: Uri): String? {
    val scanner = qrScanner()
    return try {
        val image = InputImage.fromFilePath(context, uri)
        suspendCancellableCoroutine { cont ->
            scanner.process(image)
                .addOnSuccessListener { codes -> cont.resume(codes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }) }
                .addOnFailureListener { cont.resume(null) }
        }
    } catch (_: Exception) {
        null
    } finally {
        scanner.close()
    }
}
