package com.mayo.browser

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*

data class GlassStyle(val opacity: Float = 0.65f, val corner: Dp = 24.dp, val border: Float = 0.45f)

/** Permukaan kaca tanpa blur: ringan dan aman di semua perangkat. */
@Composable
fun Modifier.glass(style: GlassStyle = GlassStyle()): Modifier {
    val shape = RoundedCornerShape(style.corner)
    return clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = style.opacity))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = style.border), Color.Transparent)), shape)
}
