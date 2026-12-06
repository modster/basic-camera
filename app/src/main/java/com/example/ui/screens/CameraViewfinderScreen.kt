package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer10
import androidx.compose.material.icons.outlined.Timer3
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.FlashModeOption
import com.example.model.TimerOption
import com.example.model.ZoomPreset
import com.example.ui.OpticCameraViewModel
import com.example.ui.components.FocusReticleCanvas
import com.example.ui.components.OpticCircularIconButton
import com.example.ui.components.OpticToastBanner
import com.example.ui.components.RuleOfThirdsGridOverlay
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OpticShutterAccent
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun CameraViewfinderScreen(
    viewModel: OpticCameraViewModel,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val viewfinderState by viewModel.viewfinderState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(1800L)
            viewModel.clearToast()
        }
    }

    val mediaActionSound = remember {
        runCatching { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { mediaActionSound?.release() }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
    var tapFocusOffset by remember { mutableStateOf<Offset?>(null) }
    var focusPulse by remember { mutableStateOf(false) }

    LaunchedEffect(tapFocusOffset) {
        if (tapFocusOffset != null) {
            delay(1500L)
            tapFocusOffset = null
            focusPulse = false
        }
    }

    // Bind CameraX whenever permission, lens facing, or aspect ratio changes
    LaunchedEffect(
        hasCameraPermission,
        viewfinderState.isFrontCamera,
        settings.aspectRatio,
    ) {
        if (!hasCameraPermission) return@LaunchedEffect

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val lensFacing = if (viewfinderState.isFrontCamera) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }

                    val requestedSelector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()

                    val selector = when {
                        cameraProvider.hasCamera(requestedSelector) -> requestedSelector
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }

                    if (selector == null) {
                        viewModel.setCameraError("No camera hardware available")
                        return@addListener
                    }

                    val ratioStrategy = when (settings.aspectRatio) {
                        AspectRatioOption.RATIO_16_9 ->
                            AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                        AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1 ->
                            AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                    }
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(ratioStrategy)
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }

                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setResolutionSelector(resolutionSelector)
                        .setFlashMode(
                            when (settings.flashMode) {
                                FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
                                FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
                                FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
                            },
                        )
                        .build()

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        capture,
                    )
                    imageCapture = capture
                    boundCamera = camera
                    viewModel.setCameraError(null)
                }.onFailure { err ->
                    Log.e("OpticCamera", "CameraX binding failed", err)
                    viewModel.setCameraError(err.localizedMessage ?: "Camera initialization error")
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    // Apply flash mode changes dynamically without rebinding
    LaunchedEffect(settings.flashMode, imageCapture) {
        imageCapture?.flashMode = when (settings.flashMode) {
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    // Apply zoom ratio safely within camera hardware bounds
    LaunchedEffect(viewfinderState.zoomPreset, boundCamera) {
        val camera = boundCamera ?: return@LaunchedEffect
        val zoomState = camera.cameraInfo.zoomState.value ?: return@LaunchedEffect
        val targetRatio = viewfinderState.zoomPreset.multiplier
            .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        camera.cameraControl.setZoomRatio(targetRatio)
    }

    val captureSavedMsg = stringResource(R.string.capture_saved_msg)
    val captureFailedMsg = stringResource(R.string.capture_failed_msg)

    val executePhotoCapture: () -> Unit = {
        val capture = imageCapture
        if (capture != null && hasCameraPermission) {
            if (settings.shutterSound) {
                runCatching { mediaActionSound?.play(MediaActionSound.SHUTTER_CLICK) }
                    .onFailure { Log.w("OpticCamera", "Could not play shutter sound", it) }
            }
            val outputFile = viewModel.createCaptureOutputFile()
            val metadata = ImageCapture.Metadata().apply {
                isReversedHorizontal = viewfinderState.isFrontCamera && settings.mirrorFrontPhoto
                location = viewModel.resolveLastKnownLocation()
            }
            val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile)
                .setMetadata(metadata)
                .build()

            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        viewModel.onPhotoSaved(outputFile, captureSavedMsg)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e("OpticCamera", "Photo capture failed", exception)
                        viewModel.onCaptureFailed(captureFailedMsg)
                    }
                },
            )
        } else {
            viewModel.onCaptureFailed(captureFailedMsg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        // 1. Live CameraX Viewfinder Feed (or fallback card when permission denied / hardware absent)
        if (hasCameraPermission && viewfinderState.cameraError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { viewfinderSize = it }
                    .pointerInput(boundCamera) {
                        detectTapGestures { offset ->
                            tapFocusOffset = offset
                            focusPulse = true
                            val camera = boundCamera ?: return@detectTapGestures
                            val point = previewView.meteringPointFactory.createPoint(
                                offset.x,
                                offset.y,
                            )
                            val action = FocusMeteringAction.Builder(point)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            camera.cameraControl.startFocusAndMetering(action)
                        }
                    },
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                // Subtle 1:1 sensor framing indicator when 1:1 ratio is selected
                if (settings.aspectRatio == AspectRatioOption.RATIO_1_1 && viewfinderSize.width > 0) {
                    val squarePx = minOf(viewfinderSize.width, viewfinderSize.height)
                    val barHeightDp = with(LocalDensity.current) {
                        ((viewfinderSize.height - squarePx) / 2f).coerceAtLeast(0f).toDp()
                    }
                    if (barHeightDp > 0.dp) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeightDp)
                                .align(Alignment.TopCenter)
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeightDp)
                                .align(Alignment.BottomCenter)
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        } else {
            CameraUnavailableOrPermissionPrompt(
                hasPermission = hasCameraPermission,
                cameraError = viewfinderState.cameraError,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenAppSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // 2. Top & Bottom Gradient Scrims for control legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0.70f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )

        // 3. Optional 3x3 Rule of Thirds Grid Overlay
        if (settings.gridLines) {
            RuleOfThirdsGridOverlay(modifier = Modifier.fillMaxSize())
        }

        // 4. Center Focus Reticle (or tap-to-focus position)
        if (hasCameraPermission && viewfinderState.cameraError == null) {
            val density = LocalDensity.current
            val reticleOffset = tapFocusOffset
            if (reticleOffset != null) {
                val halfPx = with(density) { 48.dp.toPx() }
                FocusReticleCanvas(
                    isFocusedPulse = focusPulse,
                    modifier = Modifier.offset {
                        IntOffset(
                            (reticleOffset.x - halfPx).roundToInt(),
                            (reticleOffset.y - halfPx).roundToInt(),
                        )
                    },
                )
            } else {
                FocusReticleCanvas(
                    isFocusedPulse = false,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        // 5. Timer Countdown Display
        AnimatedVisibility(
            visible = viewfinderState.isCountingDown,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(
                text = viewfinderState.countdownRemaining.toString(),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = MaterialTheme.typography.headlineLarge.fontSize * 1.8f,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // 6. Shutter Capture Flash Overlay
        val flashAlpha by animateFloatAsState(
            targetValue = if (viewfinderState.shutterFlashVisible) 0.70f else 0f,
            animationSpec = tween(durationMillis = 100),
            label = "shutterFlashAlpha",
        )
        if (flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = flashAlpha)),
            )
        }

        // 7. Top Control Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top-Left: Last Captured Photo / Gallery Preview
            val recentPhoto = photos.firstOrNull()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("gallery_button")
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.cd_open_gallery),
                        onClick = onOpenGallery,
                    ),
            ) {
                if (recentPhoto != null) {
                    AsyncImage(
                        model = recentPhoto.imageModel,
                        contentDescription = stringResource(R.string.cd_open_gallery),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_open_gallery),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Top-Right: Timer Badge, Settings, Flash, Timer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val timerBadge = settings.timerMode.badgeText
                if (timerBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.testTag("timer_badge"),
                    ) {
                        Text(
                            text = timerBadge,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                OpticCircularIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_camera_settings),
                    onClick = onOpenSettings,
                    testTag = "settings_button",
                )

                val flashIcon = when (settings.flashMode) {
                    FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                    FlashModeOption.ON -> Icons.Outlined.FlashOn
                    FlashModeOption.OFF -> Icons.Outlined.FlashOff
                }
                val flashCd = when (settings.flashMode) {
                    FlashModeOption.AUTO -> stringResource(R.string.cd_flash_auto)
                    FlashModeOption.ON -> stringResource(R.string.cd_flash_on)
                    FlashModeOption.OFF -> stringResource(R.string.cd_flash_off)
                }
                val flashTint = if (settings.flashMode == FlashModeOption.OFF) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.tertiary
                }
                OpticCircularIconButton(
                    icon = flashIcon,
                    contentDescription = flashCd,
                    tint = flashTint,
                    onClick = { viewModel.cycleFlashMode() },
                    testTag = "flash_button",
                )

                val timerIcon = when (settings.timerMode) {
                    TimerOption.OFF -> Icons.Outlined.TimerOff
                    TimerOption.THREE_SECONDS -> Icons.Outlined.Timer3
                    TimerOption.TEN_SECONDS -> Icons.Outlined.Timer10
                }
                val timerCd = when (settings.timerMode) {
                    TimerOption.OFF -> stringResource(R.string.cd_timer_off)
                    TimerOption.THREE_SECONDS -> stringResource(R.string.cd_timer_3s)
                    TimerOption.TEN_SECONDS -> stringResource(R.string.cd_timer_10s)
                }
                val timerTint = if (settings.timerMode == TimerOption.OFF) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.tertiary
                }
                OpticCircularIconButton(
                    icon = timerIcon,
                    contentDescription = timerCd,
                    tint = timerTint,
                    onClick = { viewModel.cycleTimerMode() },
                    testTag = "timer_button",
                )
            }
        }

        // 8. Bottom Controls: Zoom Presets + Shutter Dock
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
                .align(Alignment.BottomCenter),
        ) {
            // Optical Zoom Preset Pills
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(4.dp),
                ) {
                    ZoomPreset.entries.forEach { preset ->
                        val selected = viewfinderState.zoomPreset == preset
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(100),
                            label = "zoomPillBg",
                        )
                        val textColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("zoom_${preset.label.replace(".", "")}")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(bgColor)
                                .clickable(
                                    role = Role.Button,
                                    onClick = { viewModel.selectZoom(preset) },
                                )
                                .padding(
                                    horizontal = if (selected) 14.dp else 12.dp,
                                    vertical = 6.dp,
                                ),
                        ) {
                            Text(
                                text = preset.label,
                                style = MonoMediumStyle,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            // Primary Shutter Dock
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(),
            ) {
                // Left: Grid Toggle
                OpticCircularIconButton(
                    icon = if (settings.gridLines) Icons.Outlined.GridOn else Icons.Outlined.GridOff,
                    contentDescription = stringResource(R.string.cd_toggle_grid),
                    tint = if (settings.gridLines) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    buttonSize = 56.dp,
                    iconSize = 24.dp,
                    onClick = { viewModel.toggleGridLines() },
                    testTag = "grid_button",
                )

                // Center: Tactile Shutter Button
                val shutterInteraction = remember { MutableInteractionSource() }
                val shutterPressed by shutterInteraction.collectIsPressedAsState()
                val outerScale by animateFloatAsState(
                    targetValue = if (shutterPressed) 0.95f else 1f,
                    animationSpec = tween(100),
                    label = "shutterOuterScale",
                )
                val innerScale by animateFloatAsState(
                    targetValue = if (shutterPressed) 0.90f else 1f,
                    animationSpec = tween(100),
                    label = "shutterInnerScale",
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("shutter_button")
                        .scale(outerScale)
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f),
                        )
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.60f),
                            shape = CircleShape,
                        )
                        .clickable(
                            interactionSource = shutterInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cd_take_photo),
                            onClick = { viewModel.triggerShutter(executePhotoCapture) },
                        )
                        .padding(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .scale(innerScale)
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                if (viewfinderState.isCountingDown) {
                                    OpticShutterAccent.copy(alpha = 0.9f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                                },
                            )
                            .border(
                                width = 2.dp,
                                color = OpticShutterAccent,
                                shape = CircleShape,
                            ),
                    )
                }

                // Right: Flip Camera
                OpticCircularIconButton(
                    icon = Icons.Outlined.Cameraswitch,
                    contentDescription = stringResource(R.string.cd_flip_camera),
                    tint = MaterialTheme.colorScheme.onSurface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    buttonSize = 56.dp,
                    iconSize = 24.dp,
                    onClick = { viewModel.flipCamera() },
                    testTag = "flip_button",
                )
            }
        }

        // 9. Capture Toast Banner
        OpticToastBanner(
            message = toastMessage,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CameraUnavailableOrPermissionPrompt(
    hasPermission: Boolean,
    cameraError: String?,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 360.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = if (!hasPermission) {
                    stringResource(R.string.camera_permission_title)
                } else {
                    stringResource(R.string.camera_unavailable_title)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (!hasPermission) {
                    stringResource(R.string.camera_permission_body)
                } else {
                    cameraError ?: stringResource(R.string.camera_unavailable_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!hasPermission) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("enable_camera_button"),
                ) {
                    Text(
                        text = stringResource(R.string.camera_permission_grant),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text(
                    text = stringResource(R.string.camera_permission_settings),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAppSettings)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
