package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AspectRatioOption
import com.example.ui.OpticCameraViewModel
import com.example.ui.components.OpticCircularIconButton
import com.example.ui.components.OpticToastBanner
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.delay

@Composable
fun CameraSettingsScreen(
    viewModel: OpticCameraViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val locationDeniedMsg = stringResource(R.string.location_permission_denied)
    val resetToastMsg = stringResource(R.string.settings_reset_toast)

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setSaveLocation(true)
        } else {
            viewModel.setSaveLocation(false)
            viewModel.showToast(locationDeniedMsg)
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(1800L)
            viewModel.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Top Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                    .statusBarsPadding(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    OpticCircularIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_camera),
                        onClick = onBack,
                        testTag = "settings_back_button",
                    )
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                )
            }

            // Grouped Settings Content (scrollable, centered with max width on tablets)
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                ) {
                    // Section 1: Capture
                    SettingsSection(
                        title = stringResource(R.string.settings_section_capture),
                        titleColor = MaterialTheme.colorScheme.primary,
                    ) {
                        // Aspect Ratio Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.setting_aspect_ratio),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.setting_aspect_ratio_sub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                    AspectRatioOption.entries.forEach { ratio ->
                                        val selected = settings.aspectRatio == ratio
                                        val bgColor by animateColorAsState(
                                            targetValue = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                            animationSpec = tween(100),
                                            label = "ratioPillBg",
                                        )
                                        val textColor = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .testTag("ratio_${ratio.label.replace(":", "_")}")
                                                .clip(RoundedCornerShape(50))
                                                .background(bgColor)
                                                .clickable(
                                                    role = Role.Button,
                                                    onClick = { viewModel.setAspectRatio(ratio) },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = ratio.label,
                                                style = MonoSmallStyle,
                                                color = textColor,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        // Grid Lines Toggle
                        SettingToggleRow(
                            title = stringResource(R.string.setting_grid_lines),
                            subtitle = stringResource(R.string.setting_grid_lines_sub),
                            checked = settings.gridLines,
                            onCheckedChange = { viewModel.setGridLines(it) },
                            testTag = "switch_grid_lines",
                        )

                        SettingsDivider()

                        // Mirror Front Photo Toggle
                        SettingToggleRow(
                            title = stringResource(R.string.setting_mirror_front),
                            subtitle = stringResource(R.string.setting_mirror_front_sub),
                            checked = settings.mirrorFrontPhoto,
                            onCheckedChange = { viewModel.setMirrorFrontPhoto(it) },
                            testTag = "switch_mirror_front",
                        )
                    }

                    // Section 2: Feedback & Storage
                    SettingsSection(
                        title = stringResource(R.string.settings_section_storage),
                        titleColor = MaterialTheme.colorScheme.primary,
                    ) {
                        // Shutter Sound Toggle
                        SettingToggleRow(
                            title = stringResource(R.string.setting_shutter_sound),
                            subtitle = stringResource(R.string.setting_shutter_sound_sub),
                            checked = settings.shutterSound,
                            onCheckedChange = { viewModel.setShutterSound(it) },
                            testTag = "switch_shutter_sound",
                        )

                        SettingsDivider()

                        // Save Location Toggle
                        SettingToggleRow(
                            title = stringResource(R.string.setting_save_location),
                            subtitle = stringResource(R.string.setting_save_location_sub),
                            checked = settings.saveLocation,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        viewModel.setSaveLocation(true)
                                    } else {
                                        locationPermissionLauncher.launch(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                        )
                                    }
                                } else {
                                    viewModel.setSaveLocation(false)
                                }
                            },
                            testTag = "switch_save_location",
                        )

                        SettingsDivider()

                        // Save Folder
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.setting_save_folder),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.setting_save_folder_sub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = stringResource(R.string.setting_save_folder_path),
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Section 3: System
                    SettingsSection(
                        title = stringResource(R.string.settings_section_system),
                        titleColor = MaterialTheme.colorScheme.outline,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .testTag("reset_defaults_button")
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    role = Role.Button,
                                    onClick = { viewModel.resetSettingsToDefaults(resetToastMsg) },
                                )
                                .padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.setting_reset_defaults),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = stringResource(R.string.setting_reset_defaults),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        SettingsDivider()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.settings_app_version),
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        }

        OpticToastBanner(
            message = toastMessage,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    titleColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = titleColor,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OpticSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
            testTag = testTag,
        )
    }
}

@Composable
private fun OpticSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    testTag: String,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(100),
        label = "switchTrack",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(100),
        label = "switchBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(100),
        label = "switchThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(100),
        label = "switchOffset",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(
                role = Role.Switch,
                onClickLabel = contentDescription,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}
