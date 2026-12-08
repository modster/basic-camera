package com.example.model

enum class AspectRatioOption(val label: String, val ratioValue: Float) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f),
}

enum class FlashModeOption {
    AUTO,
    ON,
    OFF,
    // TODO: Implement TORCH mode
}

enum class TimerOption(val seconds: Int, val badgeText: String?) {
    OFF(0, null),
    THREE_SECONDS(3, "3s"),
    TEN_SECONDS(10, "10s"),
}

enum class ZoomPreset(val multiplier: Float, val label: String) {
    WIDE_06X(0.6f, "0.6x"),
    STANDARD_1X(1.0f, "1x"),
    TELE_2X(2.0f, "2x"),
}

data class CameraSettings(
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val gridLines: Boolean = false,
    val mirrorFrontPhoto: Boolean = true,
    val shutterSound: Boolean = true,
    val saveLocation: Boolean = false,
    val flashMode: FlashModeOption = FlashModeOption.AUTO,
    val timerMode: TimerOption = TimerOption.OFF,
)

data class GalleryPhoto(
    val id: String,
    val imageModel: Any,
    val alt: String,
    val timestamp: String,
    val metadata: String,
    val isLocal: Boolean,
    val localFilePath: String? = null,
    val remoteUrl: String? = null,
)
