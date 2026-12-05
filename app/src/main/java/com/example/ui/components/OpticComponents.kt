package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun OpticCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.75f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "iconButtonScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .scale(scale)
            .size(buttonSize)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun FocusReticleCanvas(
    modifier: Modifier = Modifier,
    isFocusedPulse: Boolean = false,
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocusedPulse) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "reticleScale",
    )
    val reticleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)

    Canvas(
        modifier = modifier
            .size(96.dp)
            .scale(scale),
    ) {
        val strokeWidth = 1.25.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val unit = size.minDimension / 80f

        drawCircle(
            color = reticleColor,
            radius = 34f * unit,
            center = center,
            style = Stroke(width = strokeWidth),
        )
        drawCircle(
            color = reticleColor.copy(alpha = 0.45f),
            radius = 28f * unit,
            center = center,
            style = Stroke(width = strokeWidth),
        )
        drawLine(
            color = reticleColor.copy(alpha = 0.45f),
            start = Offset(center.x, 8f * unit),
            end = Offset(center.x, 72f * unit),
            strokeWidth = strokeWidth,
        )
        drawLine(
            color = reticleColor.copy(alpha = 0.45f),
            start = Offset(8f * unit, center.y),
            end = Offset(72f * unit, center.y),
            strokeWidth = strokeWidth,
        )
    }
}

@Composable
fun RuleOfThirdsGridOverlay(modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    Canvas(modifier = modifier) {
        val strokeWidth = 1.dp.toPx()
        val oneThirdX = size.width / 3f
        val twoThirdX = oneThirdX * 2f
        val oneThirdY = size.height / 3f
        val twoThirdY = oneThirdY * 2f

        drawLine(lineColor, Offset(oneThirdX, 0f), Offset(oneThirdX, size.height), strokeWidth)
        drawLine(lineColor, Offset(twoThirdX, 0f), Offset(twoThirdX, size.height), strokeWidth)
        drawLine(lineColor, Offset(0f, oneThirdY), Offset(size.width, oneThirdY), strokeWidth)
        drawLine(lineColor, Offset(0f, twoThirdY), Offset(size.width, twoThirdY), strokeWidth)
    }
}

@Composable
fun OpticToastBanner(
    message: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(180)),
        ) {
            if (message != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
