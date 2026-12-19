package com.example.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.CharacterCosmetic
import com.example.game.model.GameTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatRunDate(millis: Long): String {
    val fmt = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
    return fmt.format(Date(millis))
}

@Composable
fun LastForestEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val frame = Path().apply {
            moveTo(w * 0.5f, h * 0.04f)
            lineTo(w * 0.94f, h * 0.5f)
            lineTo(w * 0.5f, h * 0.96f)
            lineTo(w * 0.06f, h * 0.5f)
            close()
        }
        drawPath(frame, color = Color(0xFF0A1912))
        drawPath(frame, color = accentColor.copy(alpha = 0.65f), style = Stroke(width = w * 0.045f))

        drawCircle(
            color = Color(0xFFE3EFE8),
            radius = w * 0.13f,
            center = Offset(w * 0.5f, h * 0.31f)
        )
        drawCircle(
            color = Color(0xFF0A1912),
            radius = w * 0.11f,
            center = Offset(w * 0.55f, h * 0.29f)
        )

        val leftPine = Path().apply {
            moveTo(w * 0.29f, h * 0.34f)
            lineTo(w * 0.17f, h * 0.68f)
            lineTo(w * 0.41f, h * 0.68f)
            close()
        }
        val rightPine = Path().apply {
            moveTo(w * 0.71f, h * 0.34f)
            lineTo(w * 0.59f, h * 0.68f)
            lineTo(w * 0.83f, h * 0.68f)
            close()
        }
        drawPath(leftPine, color = accentColor.copy(alpha = 0.85f))
        drawPath(rightPine, color = accentColor.copy(alpha = 0.85f))

        val trail = Path().apply {
            moveTo(w * 0.48f, h * 0.50f)
            lineTo(w * 0.52f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.82f)
            lineTo(w * 0.38f, h * 0.82f)
            close()
        }
        drawPath(trail, color = accentColor)
    }
}

@Composable
fun MetallicGoldCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val r = d * 0.5f
        val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)

        // Outer beveled milled gold rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE57F), Color(0xFFD99E1F), Color(0xFF8C5B0C)),
                start = Offset(center.x - r, center.y - r),
                end = Offset(center.x + r, center.y + r)
            ),
            radius = r,
            center = center
        )
        // Recessed antique-gold inner face
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF5C84A), Color(0xFFB87F18)),
                center = Offset(center.x - r * 0.18f, center.y - r * 0.20f),
                radius = r * 0.85f
            ),
            radius = r * 0.78f,
            center = center
        )
        // Crisp inner collar highlight ring
        drawCircle(
            color = Color(0xFFFFF3B0).copy(alpha = 0.72f),
            radius = r * 0.72f,
            center = center,
            style = Stroke(width = (d * 0.06f).coerceAtLeast(1f))
        )
        // Embossed stylized pine emblem
        val pine = Path().apply {
            moveTo(center.x, center.y - r * 0.44f)
            lineTo(center.x - r * 0.28f, center.y + r * 0.02f)
            lineTo(center.x - r * 0.12f, center.y + r * 0.02f)
            lineTo(center.x - r * 0.34f, center.y + r * 0.34f)
            lineTo(center.x + r * 0.34f, center.y + r * 0.34f)
            lineTo(center.x + r * 0.12f, center.y + r * 0.02f)
            lineTo(center.x + r * 0.28f, center.y + r * 0.02f)
            close()
        }
        drawPath(pine, color = Color(0xFFFFE082))
        // Subtle specular sheen
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = r * 0.14f,
            center = Offset(center.x - r * 0.30f, center.y - r * 0.30f)
        )
    }
}

@Composable
fun ControlIllustration(
    isGyro: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 64.dp, height = 38.dp)) {
        val w = size.width
        val h = size.height
        val phoneW = w * 0.66f
        val phoneH = h * 0.68f
        val left = (w - phoneW) * 0.5f
        val top = (h - phoneH) * 0.5f

        if (isGyro) {
            rotate(degrees = -11f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.22f),
                    topLeft = Offset(left, top),
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left, top),
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.4f)
                )
                drawCircle(
                    color = accent,
                    radius = 3.2f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }
            // Left & right tilt indicators
            drawCircle(color = accent.copy(alpha = 0.85f), radius = 3f, center = Offset(w * 0.08f, h * 0.72f))
            drawCircle(color = accent.copy(alpha = 0.85f), radius = 3f, center = Offset(w * 0.92f, h * 0.28f))
        } else {
            drawRoundRect(
                color = accent.copy(alpha = 0.16f),
                topLeft = Offset(left, top),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(left, top),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.2f)
            )
            // Left & Right touch thumb pads
            drawCircle(
                color = accent,
                radius = 5.5f,
                center = Offset(left + phoneW * 0.20f, top + phoneH * 0.65f)
            )
            drawCircle(
                color = accent,
                radius = 5.5f,
                center = Offset(left + phoneW * 0.80f, top + phoneH * 0.65f)
            )
        }
    }
}

@Composable
fun WandererLevelPreview(
    cosmetic: CharacterCosmetic,
    modifier: Modifier = Modifier
) {
    val jacket = Color(cosmetic.cloakHex)
    val pack = Color(cosmetic.scarfHex)
    val aura = Color(cosmetic.lanternHex)

    Canvas(modifier = modifier.size(56.dp)) {
        val w = size.width
        val h = size.height

        if (cosmetic.hasGuardianHalo) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(aura.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.50f),
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = Offset(w * 0.5f, h * 0.50f)
            )
            drawCircle(
                color = aura.copy(alpha = 0.65f),
                radius = w * 0.40f,
                center = Offset(w * 0.5f, h * 0.50f),
                style = Stroke(width = 1.8f)
            )
        }

        if (cosmetic.hasScarfAttachment) {
            val scarf = Path().apply {
                moveTo(w * 0.50f, h * 0.34f)
                quadraticTo(w * 0.72f, h * 0.38f, w * 0.86f, h * 0.47f)
                quadraticTo(w * 0.74f, h * 0.54f, w * 0.48f, h * 0.42f)
                close()
            }
            drawPath(scarf, color = pack)
        }

        // Legs & lofted trail running shoes
        val trousers = Path().apply {
            moveTo(w * 0.40f, h * 0.58f)
            lineTo(w * 0.60f, h * 0.58f)
            lineTo(w * 0.63f, h * 0.84f)
            lineTo(w * 0.54f, h * 0.84f)
            lineTo(w * 0.50f, h * 0.65f)
            lineTo(w * 0.46f, h * 0.65f)
            lineTo(w * 0.42f, h * 0.84f)
            lineTo(w * 0.35f, h * 0.84f)
            close()
        }
        drawPath(trousers, color = Color(0xFF262A30))
        drawRoundRect(
            color = Color(0xFF9C988E),
            topLeft = Offset(w * 0.33f, h * 0.83f),
            size = Size(w * 0.11f, h * 0.07f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = Color(0xFF9C988E),
            topLeft = Offset(w * 0.53f, h * 0.83f),
            size = Size(w * 0.12f, h * 0.07f),
            cornerRadius = CornerRadius(5f, 5f)
        )

        // Tailored jacket torso & contoured sleeves
        val torso = Path().apply {
            moveTo(w * 0.43f, h * 0.30f)
            lineTo(w * 0.57f, h * 0.30f)
            quadraticTo(w * 0.69f, h * 0.32f, w * 0.71f, h * 0.44f)
            lineTo(w * 0.68f, h * 0.57f)
            lineTo(w * 0.62f, h * 0.56f)
            lineTo(w * 0.62f, h * 0.42f)
            lineTo(w * 0.60f, h * 0.61f)
            lineTo(w * 0.40f, h * 0.61f)
            lineTo(w * 0.38f, h * 0.42f)
            lineTo(w * 0.37f, h * 0.56f)
            lineTo(w * 0.31f, h * 0.57f)
            lineTo(w * 0.29f, h * 0.44f)
            quadraticTo(w * 0.31f, h * 0.32f, w * 0.43f, h * 0.30f)
            close()
        }
        drawPath(torso, color = jacket)
        drawPath(torso, color = aura.copy(alpha = 0.42f), style = Stroke(width = 1.2f))

        // Visible hands & wrists
        drawCircle(color = Color(0xFFD2A384), radius = w * 0.032f, center = Offset(w * 0.335f, h * 0.585f))
        drawCircle(color = Color(0xFFD2A384), radius = w * 0.032f, center = Offset(w * 0.655f, h * 0.585f))

        // Visible neck, ears, head & sculpted layered hair
        drawRoundRect(
            color = Color(0xFFC8997B),
            topLeft = Offset(w * 0.46f, h * 0.255f),
            size = Size(w * 0.08f, h * 0.055f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawCircle(color = Color(0xFFC8997B), radius = w * 0.022f, center = Offset(w * 0.405f, h * 0.20f))
        drawCircle(color = Color(0xFFC8997B), radius = w * 0.022f, center = Offset(w * 0.595f, h * 0.20f))
        drawCircle(color = Color(0xFFD2A384), radius = w * 0.088f, center = Offset(w * 0.50f, h * 0.195f))

        val hair = Path().apply {
            moveTo(w * 0.412f, h * 0.21f)
            quadraticTo(w * 0.405f, h * 0.09f, w * 0.50f, h * 0.085f)
            quadraticTo(w * 0.595f, h * 0.09f, w * 0.588f, h * 0.21f)
            quadraticTo(w * 0.55f, h * 0.245f, w * 0.50f, h * 0.252f)
            quadraticTo(w * 0.45f, h * 0.245f, w * 0.412f, h * 0.21f)
            close()
        }
        drawPath(hair, color = Color(0xFF28201B))

        // Draped folded-back trail hood at collar
        val hoodCollar = Path().apply {
            moveTo(w * 0.41f, h * 0.305f)
            quadraticTo(w * 0.50f, h * 0.27f, w * 0.59f, h * 0.305f)
            quadraticTo(w * 0.56f, h * 0.355f, w * 0.50f, h * 0.358f)
            quadraticTo(w * 0.44f, h * 0.355f, w * 0.41f, h * 0.305f)
            close()
        }
        drawPath(hoodCollar, color = jacket.copy(alpha = 0.92f))
        drawPath(hoodCollar, color = Color.White.copy(alpha = 0.22f), style = Stroke(width = 1.0f))

        // Ergonomic trail backpack with storm flap, twin straps & brass buckles
        drawRoundRect(
            color = pack,
            topLeft = Offset(w * 0.385f, h * 0.365f),
            size = Size(w * 0.23f, h * 0.22f),
            cornerRadius = CornerRadius(7f, 7f)
        )
        drawRoundRect(
            color = pack.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.39f, h * 0.345f),
            size = Size(w * 0.22f, h * 0.085f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawLine(
            color = Color(0xFF3E2D20),
            start = Offset(w * 0.44f, h * 0.365f),
            end = Offset(w * 0.44f, h * 0.55f),
            strokeWidth = 1.8f
        )
        drawLine(
            color = Color(0xFF3E2D20),
            start = Offset(w * 0.56f, h * 0.365f),
            end = Offset(w * 0.56f, h * 0.55f),
            strokeWidth = 1.8f
        )
        drawCircle(color = Color(0xFFEBC358), radius = w * 0.017f, center = Offset(w * 0.44f, h * 0.465f))
        drawCircle(color = Color(0xFFEBC358), radius = w * 0.017f, center = Offset(w * 0.56f, h * 0.465f))

        if (cosmetic.hasShoulderCrest) {
            drawCircle(color = aura, radius = w * 0.042f, center = Offset(w * 0.33f, h * 0.345f))
            drawCircle(color = aura, radius = w * 0.042f, center = Offset(w * 0.67f, h * 0.345f))
        }
    }
}

@Composable
fun ThemeForestPreview(
    theme: GameTheme,
    modifier: Modifier = Modifier
) {
    val skyTop = Color(theme.skyTopColor)
    val skyBot = Color(theme.skyBottomColor)
    val groundPrimary = Color(theme.groundPrimaryColor)
    val pathCol = Color(theme.pathColor)
    val foliage = Color(theme.foliagePrimaryColor)
    val foliageSec = Color(theme.foliageSecondaryColor)
    val trunk = Color(theme.trunkColor)
    val accent = Color(theme.accentGlowColor)
    val celestial = Color(theme.celestialColor)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .background(skyTop)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(listOf(skyTop, skyBot)),
                size = Size(w, h * 0.58f)
            )
            // Mie atmospheric sun/moon glow + disc
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(celestial.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.24f),
                    radius = h * 0.28f
                ),
                radius = h * 0.28f,
                center = Offset(w * 0.72f, h * 0.24f)
            )
            drawCircle(
                color = celestial.copy(alpha = 0.92f),
                radius = h * 0.08f,
                center = Offset(w * 0.72f, h * 0.24f)
            )

            // Contoured woodland horizon mist
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(theme.fogColor).copy(alpha = 0.85f), groundPrimary)
                ),
                topLeft = Offset(0f, h * 0.40f),
                size = Size(w, h * 0.60f)
            )

            val trail = Path().apply {
                moveTo(w * 0.45f, h * 0.54f)
                lineTo(w * 0.55f, h * 0.54f)
                quadraticTo(w * 0.66f, h * 0.76f, w * 0.76f, h)
                lineTo(w * 0.24f, h)
                quadraticTo(w * 0.34f, h * 0.76f, w * 0.45f, h * 0.54f)
                close()
            }
            drawPath(trail, color = pathCol)

            // Realistic curved woodland trunks & layered irregular organic canopies
            val treeXs = floatArrayOf(0.13f, 0.28f, 0.74f, 0.88f)
            val treeHeights = floatArrayOf(0.52f, 0.38f, 0.40f, 0.54f)
            for (i in treeXs.indices) {
                val tx = w * treeXs[i]
                val base = h * (if (i == 1 || i == 2) 0.72f else 0.86f)
                val th = h * treeHeights[i]
                drawLine(
                    color = trunk,
                    start = Offset(tx, base),
                    end = Offset(tx + (if (i % 2 == 0) 2f else -2f), base - th * 0.75f),
                    strokeWidth = w * 0.024f
                )
                drawCircle(color = foliage, radius = th * 0.34f, center = Offset(tx, base - th * 0.72f))
                drawCircle(color = foliageSec.copy(alpha = 0.85f), radius = th * 0.24f, center = Offset(tx - th * 0.14f, base - th * 0.62f))
                drawCircle(color = foliage.copy(alpha = 0.90f), radius = th * 0.22f, center = Offset(tx + th * 0.15f, base - th * 0.66f))
            }

            // Atmospheric spores/light motes
            drawCircle(color = accent.copy(alpha = 0.85f), radius = 2.6f, center = Offset(w * 0.36f, h * 0.45f))
            drawCircle(color = accent.copy(alpha = 0.75f), radius = 2.0f, center = Offset(w * 0.60f, h * 0.38f))
        }
    }
}
