package com.oneui9.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneui9.launcher.data.IconShape
import com.oneui9.launcher.data.IconStyle
import com.oneui9.launcher.data.InstalledApp

@Composable
fun OneUiAppIcon(
    app: InstalledApp,
    style: IconStyle,
    shape: IconShape,
    sizeDp: Int,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val clipShape = when (shape) {
        IconShape.SQUIRCLE -> RoundedCornerShape(percent = 34)
        IconShape.CIRCLE -> CircleShape
        IconShape.ROUNDED -> RoundedCornerShape(percent = 22)
        IconShape.TEARDROP -> RoundedCornerShape(topStartPercent = 44, topEndPercent = 44, bottomStartPercent = 44, bottomEndPercent = 16)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "iconScale"
    )

    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    // Luminance-preserving duotone ColorMatrix for non-monochrome icons in THEME_MONET mode
    val monetDuotoneFilter = remember(primary) {
        val r = primary.red
        val g = primary.green
        val b = primary.blue
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.35f + 0.55f * r, 0.30f * r, 0.15f * r, 0f, 18f * r,
                    0.30f * g, 0.35f + 0.55f * g, 0.15f * g, 0f, 18f * g,
                    0.30f * b, 0.30f * b, 0.35f + 0.55f * b, 0f, 18f * b,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val darkFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0.35f) }
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width((sizeDp + 18).dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .shadow(elevation = if (style == IconStyle.GLASS_3D) 8.dp else 4.dp, shape = clipShape)
                .clip(clipShape)
                .then(
                    when {
                        style == IconStyle.THEME_MONET && app.monochromeBitmap != null -> Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(primaryContainer, primary.copy(alpha = 0.32f))
                                )
                            )
                            .border(1.dp, primary.copy(alpha = 0.45f), clipShape)
                        style == IconStyle.GLASS_3D -> Modifier
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), clipShape)
                        style == IconStyle.DARK -> Modifier
                            .background(Color(0xFF1A1F2C))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), clipShape)
                        else -> Modifier
                    }
                )
        ) {
            if (style == IconStyle.THEME_MONET && app.monochromeBitmap != null) {
                // True Android 13+ Monet monochrome vector layer
                Image(
                    bitmap = app.monochromeBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(primary),
                    modifier = Modifier.size((sizeDp * 0.68f).dp)
                )
            } else {
                // Crisp full-detail icon (never a solid grey square!)
                val cf = when (style) {
                    IconStyle.THEME_MONET -> monetDuotoneFilter
                    IconStyle.DARK -> darkFilter
                    else -> null
                }
                Image(
                    bitmap = app.iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = cf,
                    modifier = Modifier
                        .size(sizeDp.dp)
                        .clip(clipShape)
                )
            }

            // One UI 8.5 3D Glass subtle sheen
            if (style == IconStyle.GLASS_3D || style == IconStyle.THEME_MONET) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.14f)
                                )
                            )
                        )
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}
