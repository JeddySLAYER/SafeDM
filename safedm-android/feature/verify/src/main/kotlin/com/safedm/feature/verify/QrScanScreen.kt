package com.safedm.feature.verify

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.feature.verify.qr.QrCameraPreview
import com.safedm.feature.verify.qr.QrPayload
import com.safedm.feature.verify.qr.decodeQrFromImage
import kotlinx.coroutines.launch

/** Ce que la zone caméra peut montrer. */
internal enum class CameraState { READY, NEEDS_PERMISSION, BLOCKED, NO_CAMERA }

@Composable
internal fun QrScanRoute(onClose: () -> Unit, onDecoded: (content: String) -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var imageError by rememberSaveable { mutableStateOf(false) }
    var decoding by remember { mutableStateOf(false) }

    val accept: (String) -> Unit = { raw ->
        QrPayload.classify(raw)?.let {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onDecoded(it.content)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        askedOnce = true
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                decoding = true
                val value = decodeQrFromImage(context, uri)
                decoding = false
                imageError = value == null
                value?.let(accept)
            }
        }
    }
    // Retour des réglages Android : relire la permission.
    LifecycleResumeEffect(Unit) {
        granted = context.hasCameraPermission()
        onPauseOrDispose { torchOn = false }
    }
    LaunchedEffect(Unit) { if (hasCamera && !granted && !askedOnce) permission.launch(Manifest.permission.CAMERA) }

    val state = when {
        !hasCamera -> CameraState.NO_CAMERA
        granted -> CameraState.READY
        // Refus définitif : Android n'affiche plus la demande, il faut passer par les réglages.
        askedOnce && context.findActivity()?.let { !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA) } == true -> CameraState.BLOCKED
        else -> CameraState.NEEDS_PERMISSION
    }
    QrScanScreen(
        state = state,
        torchAvailable = torchAvailable && state == CameraState.READY,
        torchOn = torchOn,
        imageError = imageError,
        decoding = decoding,
        onClose = onClose,
        onToggleTorch = { torchOn = !torchOn },
        onAllowCamera = {
            if (state == CameraState.BLOCKED) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            } else {
                permission.launch(Manifest.permission.CAMERA)
            }
        },
        onPickImage = {
            imageError = false
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        camera = { modifier ->
            QrCameraPreview(torchOn = torchOn, onTorchAvailable = { torchAvailable = it }, onDecoded = accept, modifier = modifier)
        },
    )
}

/**
 * Scanner un QR : la caméra en haut sur fond encre, la consigne sur blanc en bas.
 * Le contenu lu n'est jamais ouvert : il part directement à la vérification.
 */
@Composable
internal fun QrScanScreen(
    state: CameraState,
    torchAvailable: Boolean,
    torchOn: Boolean,
    imageError: Boolean,
    decoding: Boolean,
    onClose: () -> Unit,
    onToggleTorch: () -> Unit,
    onAllowCamera: () -> Unit,
    onPickImage: () -> Unit,
    camera: @Composable (Modifier) -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.actionInk)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state) {
                CameraState.READY -> {
                    camera(Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .size(240.dp)
                            .border(3.dp, c.onActionInk, RoundedCornerShape(28.dp)),
                    )
                }
                else -> CameraUnavailable(state, onAllowCamera, Modifier.align(Alignment.Center))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(SpacingTokens.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val buttonColors = IconButtonDefaults.iconButtonColors(containerColor = c.scrim, contentColor = c.onActionInk)
                IconButton(onClick = onClose, colors = buttonColors) { Icon(SafeDmIcons.Close, stringResource(R.string.qr_close)) }
                if (torchAvailable) {
                    IconButton(
                        onClick = onToggleTorch,
                        colors = if (torchOn) IconButtonDefaults.iconButtonColors(containerColor = c.onActionInk, contentColor = c.actionInk) else buttonColors,
                    ) { Icon(SafeDmIcons.Flash, stringResource(if (torchOn) R.string.qr_flash_off else R.string.qr_flash)) }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.surface, ShapeTokens.sheet)
                .navigationBarsPadding()
                .padding(SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            DisplayTitle(stringResource(if (state == CameraState.READY) R.string.qr_title else R.string.qr_title_image), style = SafeDmTheme.type.title)
            Text(stringResource(R.string.qr_body), style = SafeDmTheme.type.body, color = c.textBody)
            if (imageError) {
                Text(stringResource(R.string.qr_image_none), style = SafeDmTheme.type.bodySmall, color = c.severity.critical.badge)
            }
            SafeDmButton(
                stringResource(R.string.qr_gallery),
                onPickImage,
                variant = if (state == CameraState.READY) ButtonVariant.Text else ButtonVariant.Tonal,
                leadingIcon = SafeDmIcons.File,
                fullWidth = state != CameraState.READY,
                loading = decoding,
            )
        }
    }
}

@Composable
private fun CameraUnavailable(state: CameraState, onAllowCamera: () -> Unit, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Column(
        modifier.padding(horizontal = SpacingTokens.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
    ) {
        Icon(SafeDmIcons.QrCode, null, Modifier.size(DiscSize.Hero.icon), tint = c.onActionInk)
        Text(
            stringResource(
                when (state) {
                    CameraState.NO_CAMERA -> R.string.qr_no_camera
                    CameraState.BLOCKED -> R.string.qr_camera_blocked
                    else -> R.string.qr_camera_needed
                },
            ),
            style = SafeDmTheme.type.body.copy(textAlign = TextAlign.Center),
            color = c.onActionInk,
        )
        if (state != CameraState.NO_CAMERA) {
            SafeDmButton(
                stringResource(if (state == CameraState.BLOCKED) R.string.qr_open_settings else R.string.qr_allow_camera),
                onAllowCamera,
                variant = ButtonVariant.Outline,
                fullWidth = false,
                small = true,
            )
        }
    }
}

private fun Context.hasCameraPermission() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun QrScanBlockedPreview() = SafeDmTheme {
    QrScanScreen(CameraState.NEEDS_PERMISSION, false, false, false, false, {}, {}, {}, {}) {}
}
