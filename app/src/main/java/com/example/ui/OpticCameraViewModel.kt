package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CameraSettingsRepository
import com.example.data.PhotoGalleryRepository
import com.example.model.AspectRatioOption
import com.example.model.CameraSettings
import com.example.model.FlashModeOption
import com.example.model.GalleryPhoto
import com.example.model.TimerOption
import com.example.model.ZoomPreset
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ViewfinderUiState(
    val isFrontCamera: Boolean = false,
    val zoomPreset: ZoomPreset = ZoomPreset.STANDARD_1X,
    val countdownRemaining: Int = 0,
    val isCountingDown: Boolean = false,
    val isCapturing: Boolean = false,
    val shutterFlashVisible: Boolean = false,
    val cameraError: String? = null,
)

class OpticCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = CameraSettingsRepository(application)
    private val galleryRepository = PhotoGalleryRepository(application, settingsRepository)

    val settings: StateFlow<CameraSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CameraSettings(),
    )

    val photos: StateFlow<List<GalleryPhoto>> = galleryRepository.allPhotosFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _viewfinderState = MutableStateFlow(ViewfinderUiState())
    val viewfinderState: StateFlow<ViewfinderUiState> = _viewfinderState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            galleryRepository.loadLocalPhotos()
        }
    }

    fun selectZoom(preset: ZoomPreset) {
        _viewfinderState.update { it.copy(zoomPreset = preset) }
    }

    fun flipCamera() {
        _viewfinderState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun cycleFlashMode() {
        val next = when (settings.value.flashMode) {
            FlashModeOption.AUTO -> FlashModeOption.ON
            FlashModeOption.ON -> FlashModeOption.OFF
            FlashModeOption.OFF -> FlashModeOption.AUTO
        }
        viewModelScope.launch { settingsRepository.setFlashMode(next) }
    }

    fun cycleTimerMode() {
        val next = when (settings.value.timerMode) {
            TimerOption.OFF -> TimerOption.THREE_SECONDS
            TimerOption.THREE_SECONDS -> TimerOption.TEN_SECONDS
            TimerOption.TEN_SECONDS -> TimerOption.OFF
        }
        viewModelScope.launch { settingsRepository.setTimerMode(next) }
    }

    fun toggleGridLines() {
        val next = !settings.value.gridLines
        viewModelScope.launch { settingsRepository.setGridLines(next) }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        viewModelScope.launch { settingsRepository.setAspectRatio(ratio) }
    }

    fun setGridLines(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setGridLines(enabled) }
    }

    fun setMirrorFrontPhoto(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMirrorFrontPhoto(enabled) }
    }

    fun setShutterSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShutterSound(enabled) }
    }

    fun setSaveLocation(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSaveLocation(enabled) }
    }

    fun resetSettingsToDefaults(toastText: String) {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            showToast(toastText)
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setCameraError(message: String?) {
        _viewfinderState.update { it.copy(cameraError = message) }
    }

    fun triggerShutter(onExecuteCapture: () -> Unit) {
        val currentState = _viewfinderState.value
        if (currentState.isCapturing) return

        if (currentState.isCountingDown) {
            cancelCountdown()
            return
        }

        val seconds = settings.value.timerMode.seconds
        if (seconds <= 0) {
            performCaptureSequence(onExecuteCapture)
        } else {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                _viewfinderState.update {
                    it.copy(isCountingDown = true, countdownRemaining = seconds)
                }
                for (remaining in seconds downTo 1) {
                    _viewfinderState.update { it.copy(countdownRemaining = remaining) }
                    delay(1_000L)
                }
                _viewfinderState.update {
                    it.copy(isCountingDown = false, countdownRemaining = 0)
                }
                performCaptureSequence(onExecuteCapture)
            }
        }
    }

    fun cancelCountdown() {
        timerJob?.cancel()
        timerJob = null
        _viewfinderState.update {
            it.copy(isCountingDown = false, countdownRemaining = 0)
        }
    }

    private fun performCaptureSequence(onExecuteCapture: () -> Unit) {
        viewModelScope.launch {
            _viewfinderState.update {
                it.copy(isCapturing = true, shutterFlashVisible = true)
            }
            onExecuteCapture()
            delay(110L)
            _viewfinderState.update { it.copy(shutterFlashVisible = false) }
        }
    }

    fun createCaptureOutputFile(): File = galleryRepository.createCaptureOutputFile()

    fun onPhotoSaved(file: File, savedMessage: String) {
        viewModelScope.launch {
            galleryRepository.finalizeCapturedPhoto(file, settings.value.aspectRatio)
            _viewfinderState.update { it.copy(isCapturing = false) }
            showToast(savedMessage)
        }
    }

    fun onCaptureFailed(errorMessage: String) {
        _viewfinderState.update { it.copy(isCapturing = false) }
        showToast(errorMessage)
    }

    fun deletePhoto(photo: GalleryPhoto) {
        viewModelScope.launch {
            galleryRepository.deletePhoto(photo)
        }
    }

    @SuppressLint("MissingPermission")
    fun resolveLastKnownLocation(): Location? {
        if (!settings.value.saveLocation) return null
        val app = getApplication<Application>()
        val hasCoarse = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val locationManager = app.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        return runCatching {
            locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }.getOrNull()
    }
}
