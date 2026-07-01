package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

@Composable
fun PremiumBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Sci-Fi Mesh Gradient & Grid Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Background fill (#0F0F0F)
            drawRect(color = PremiumBG)

            // Top-right premium coral radial glow (opacity 0.1)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PremiumCoral.copy(alpha = 0.1f), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.1f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.8f, size.height * 0.1f),
                radius = size.width * 0.7f
            )

            // Bottom-left coral radial glow (opacity 0.05)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PremiumCoral.copy(alpha = 0.05f), Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.8f),
                    radius = size.width * 0.5f
                ),
                center = Offset(size.width * 0.1f, size.height * 0.8f),
                radius = size.width * 0.5f
            )

            // Subtle Grid Overlay: 28dp spacing, opacity 0.02 as requested
            val gridSpacing = 28.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.02f)

            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += gridSpacing
            }

            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += gridSpacing
            }
        }

        content()
    }
}

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PremiumCardBg, // #1A1A1A or #222222
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp)) // border-radius 20px as requested
            .border(1.dp, PremiumBorder, RoundedCornerShape(20.dp)), // border 1px #2C2C2C
        color = backgroundColor,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}
