package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGoldDark

/**
 * Reusable Clinical Luxury gradient header with subtle layered dermal-wave contours
 * and editorial serif title styling.
 */
@Composable
fun LuxuryGradientHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailingAction: @Composable (() -> Unit)? = null,
    bottomContent: @Composable (ColumnScope.() -> Unit)? = null
) {
    val gradientColors = listOf(
        Color(0xFF053832),
        Color(0xFF0B625A),
        Color(0xFF0F766E)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(colors = gradientColors))
            .drawBehind {
                // Subtle ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF5EEAD4).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.18f),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.88f, size.height * 0.18f)
                )
                // Delicate layered dermal contour lines
                val wave1 = Path().apply {
                    moveTo(0f, size.height * 0.78f)
                    cubicTo(
                        size.width * 0.28f, size.height * 0.52f,
                        size.width * 0.65f, size.height * 0.96f,
                        size.width, size.height * 0.64f
                    )
                }
                val wave2 = Path().apply {
                    moveTo(0f, size.height * 0.92f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.68f,
                        size.width * 0.72f, size.height * 1.05f,
                        size.width, size.height * 0.80f
                    )
                }
                drawPath(
                    path = wave1,
                    color = Color.White.copy(alpha = 0.08f),
                    style = Stroke(width = 1.6f)
                )
                drawPath(
                    path = wave2,
                    color = ChampagneGoldDark.copy(alpha = 0.14f),
                    style = Stroke(width = 1.2f)
                )
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val stackTrailingAction = trailingAction != null && maxWidth < 520.dp

            Column(modifier = Modifier.fillMaxWidth()) {
                if (stackTrailingAction) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = eyebrow.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCCFBF1).copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    trailingAction()
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGoldDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCCFBF1).copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (trailingAction != null) {
                            Spacer(modifier = Modifier.width(12.dp))
                            trailingAction()
                        }
                    }
                }
                if (bottomContent != null) {
                    bottomContent()
                }
            }
        }
    }
}
