package com.oneui9.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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

    val bitmap = remember(app.packageName) { app.iconBitmap.asImageBitmap() }
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width((sizeDp + 18).dp)
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .shadow(elevation = if (style == IconStyle.GLASS_3D) 8.dp else 4.dp, shape = clipShape)
                .clip(clipShape)
                .then(
                    when (style) {
                        IconStyle.THEME_MONET -> Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        primaryContainer.copy(alpha = 0.92f),
                                        primary.copy(alpha = 0.35f)
                                    )
                                )
                            )
                            .border(1.dp, primary.copy(alpha = 0.45f), clipShape)
                        IconStyle.DARK -> Modifier
                            .background(Brush.linearGradient(listOf(Color(0xFF272E3F), Color(0xFF141824))))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), clipShape)
                        IconStyle.GLASS_3D -> Modifier
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), clipShape)
                        IconStyle.CLASSIC -> Modifier
                    }
                )
        ) {
            val tintFilter = when (style) {
                IconStyle.THEME_MONET -> ColorFilter.tint(primary)
                IconStyle.DARK -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })
                else -> null
            }

            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                colorFilter = tintFilter,
                modifier = Modifier
                    .size(if (style == IconStyle.THEME_MONET || style == IconStyle.DARK) (sizeDp * 0.68f).dp else sizeDp.dp)
                    .clip(clipShape)
            )

            if (style == IconStyle.GLASS_3D || style == IconStyle.THEME_MONET) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.28f),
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
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}
