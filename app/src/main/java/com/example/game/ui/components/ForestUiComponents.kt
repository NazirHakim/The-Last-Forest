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
    val accent = Color(cosmetic.scarfHex)
    val highlight = Color(cosmetic.lanternHex)
    val skinColor = when (cosmetic) {
        CharacterCosmetic.NIGHT_WANDERER -> Color(0xFFE0B294)
        CharacterCosmetic.FOREST_SURVIVOR -> Color(0xFFDAA88A)
        else -> Color(0xFFD2A384)
    }
    val hairColor = when (cosmetic) {
        CharacterCosmetic.NIGHT_WANDERER -> Color(0xFF422719)
        CharacterCosmetic.SHADOW_RUNNER -> Color(0xFF1B1D24)
        CharacterCosmetic.FOREST_SURVIVOR -> Color(0xFF5A251E)
        CharacterCosmetic.GUARDIAN_OF_THE_FOREST -> Color(0xFF231E18)
        CharacterCosmetic.FOREST_EXPLORER -> Color(0xFF28201B)
    }
    val isFemale = cosmetic == CharacterCosmetic.NIGHT_WANDERER || cosmetic == CharacterCosmetic.FOREST_SURVIVOR
    val isGuardian = cosmetic == CharacterCosmetic.GUARDIAN_OF_THE_FOREST
    val trouserColor = when (cosmetic) {
        CharacterCosmetic.SHADOW_RUNNER -> Color(0xFF1E2630)
        CharacterCosmetic.GUARDIAN_OF_THE_FOREST -> Color(0xFF162C22)
        else -> Color(0xFF262A30)
    }
    val bootColor = when (cosmetic) {
        CharacterCosmetic.GUARDIAN_OF_THE_FOREST -> Color(0xFF4A3422)
        CharacterCosmetic.NIGHT_WANDERER -> Color(0xFF5B4736)
        else -> Color(0xFF8C877E)
    }

    Canvas(modifier = modifier.size(56.dp)) {
        val w = size.width
        val h = size.height

        // Subtle flowing scarf behind shoulders
        if (cosmetic.hasScarfAttachment) {
            val scarf = Path().apply {
                moveTo(w * 0.52f, h * 0.34f)
                quadraticTo(w * 0.74f, h * 0.38f, w * 0.87f, h * 0.46f)
                quadraticTo(w * 0.74f, h * 0.54f, w * 0.48f, h * 0.43f)
                close()
            }
            drawPath(scarf, color = accent)
        }

        // Athletic legs with balanced thigh-to-calf shape & trail boots
        val hipHalf = when {
            isGuardian -> 0.145f
            isFemale -> 0.132f
            else -> 0.125f
        }
        val ankleHalf = if (isGuardian) 0.125f else 0.112f
        val leftLeg = Path().apply {
            moveTo(w * (0.50f - hipHalf), h * 0.58f)
            lineTo(w * 0.492f, h * 0.58f)
            lineTo(w * 0.468f, h * 0.84f)
            lineTo(w * (0.50f - ankleHalf - 0.048f), h * 0.84f)
            close()
        }
        val rightLeg = Path().apply {
            moveTo(w * 0.508f, h * 0.58f)
            lineTo(w * (0.50f + hipHalf), h * 0.58f)
            lineTo(w * (0.50f + ankleHalf + 0.048f), h * 0.84f)
            lineTo(w * 0.532f, h * 0.84f)
            close()
        }
        drawPath(leftLeg, color = trouserColor)
        drawPath(rightLeg, color = trouserColor)

        // Sturdy trail boots
        drawRoundRect(
            color = bootColor,
            topLeft = Offset(w * (0.50f - ankleHalf - 0.068f), h * 0.825f),
            size = Size(w * 0.142f, h * 0.085f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = bootColor,
            topLeft = Offset(w * 0.526f, h * 0.825f),
            size = Size(w * 0.142f, h * 0.085f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Balanced athletic torso & arms (no stick-thin silhouettes)
        val shoulderHalf = when {
            isGuardian -> 0.22f
            isFemale -> 0.19f
            else -> 0.205f
        }
        val waistHalf = when {
            isGuardian -> 0.142f
            isFemale -> 0.122f
            else -> 0.132f
        }
        val torso = Path().apply {
            moveTo(w * 0.42f, h * 0.305f)
            lineTo(w * 0.58f, h * 0.305f)
            quadraticTo(w * (0.50f + shoulderHalf), h * 0.315f, w * (0.50f + shoulderHalf + 0.04f), h * 0.44f)
            lineTo(w * 0.725f, h * 0.575f)
            lineTo(w * 0.65f, h * 0.58f)
            lineTo(w * (0.50f + waistHalf + 0.02f), h * 0.44f)
            lineTo(w * (0.50f + waistHalf), h * 0.605f)
            lineTo(w * (0.50f - waistHalf), h * 0.605f)
            lineTo(w * (0.50f - waistHalf - 0.02f), h * 0.44f)
            lineTo(w * 0.35f, h * 0.58f)
            lineTo(w * 0.275f, h * 0.575f)
            lineTo(w * (0.50f - shoulderHalf - 0.04f), h * 0.44f)
            quadraticTo(w * (0.50f - shoulderHalf), h * 0.315f, w * 0.42f, h * 0.305f)
            close()
        }
        drawPath(torso, color = jacket)
        drawPath(torso, color = highlight.copy(alpha = 0.44f), style = Stroke(width = 1.2f))

        // Belt & waist definition for realistic proportions
        drawRoundRect(
            color = if (isGuardian) accent.copy(alpha = 0.90f) else Color(0xFF1A1D21),
            topLeft = Offset(w * (0.50f - waistHalf), h * 0.555f),
            size = Size(w * (waistHalf * 2f), h * 0.036f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Cohesive ranger mantle & diagonal strap for Forest Guardian (Level 5)
        if (isGuardian) {
            val mantle = Path().apply {
                moveTo(w * 0.26f, h * 0.335f)
                quadraticTo(w * 0.50f, h * 0.285f, w * 0.74f, h * 0.335f)
                lineTo(w * 0.68f, h * 0.42f)
                quadraticTo(w * 0.50f, h * 0.37f, w * 0.32f, h * 0.42f)
                close()
            }
            drawPath(mantle, color = Color(0xFF112C20))
            drawLine(
                color = accent,
                start = Offset(w * 0.36f, h * 0.32f),
                end = Offset(w * 0.62f, h * 0.56f),
                strokeWidth = 2.6f
            )
        } else {
            // Subtle center seam / zipper trim
            drawLine(
                color = accent.copy(alpha = 0.78f),
                start = Offset(w * 0.50f, h * 0.315f),
                end = Offset(w * 0.50f, h * 0.56f),
                strokeWidth = 1.8f
            )
        }

        // Hands
        drawCircle(color = skinColor, radius = w * 0.038f, center = Offset(w * 0.315f, h * 0.588f))
        drawCircle(color = skinColor, radius = w * 0.038f, center = Offset(w * 0.685f, h * 0.588f))

        // Neck, ears & head (scaled to harmonious proportions)
        drawRoundRect(
            color = skinColor.copy(alpha = 0.92f),
            topLeft = Offset(w * 0.455f, h * 0.255f),
            size = Size(w * 0.09f, h * 0.06f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawCircle(color = skinColor.copy(alpha = 0.92f), radius = w * 0.023f, center = Offset(w * 0.402f, h * 0.20f))
        drawCircle(color = skinColor.copy(alpha = 0.92f), radius = w * 0.023f, center = Offset(w * 0.598f, h * 0.20f))
        drawCircle(color = skinColor, radius = w * 0.094f, center = Offset(w * 0.50f, h * 0.194f))

        // Hair behind shoulders for female runners ONLY (Forest Guardian uses crisp short male ranger hair)
        if (isFemale) {
            val backHair = Path().apply {
                moveTo(w * 0.39f, h * 0.17f)
                quadraticTo(w * 0.36f, h * 0.29f, w * 0.40f, h * 0.34f)
                lineTo(w * 0.60f, h * 0.34f)
                quadraticTo(w * 0.64f, h * 0.29f, w * 0.61f, h * 0.17f)
                close()
            }
            drawPath(backHair, color = hairColor)
        }

        // Top sculpted hair per character
        val hair = Path().apply {
            if (isFemale) {
                moveTo(w * 0.404f, h * 0.21f)
                quadraticTo(w * 0.395f, h * 0.085f, w * 0.50f, h * 0.08f)
                quadraticTo(w * 0.605f, h * 0.085f, w * 0.596f, h * 0.21f)
                quadraticTo(w * 0.555f, h * 0.15f, w * 0.50f, h * 0.145f)
                quadraticTo(w * 0.445f, h * 0.15f, w * 0.404f, h * 0.21f)
                close()
            } else {
                // Short athletic/ranger haircut for Forest Explorer, Leo, and Forest Guardian
                moveTo(w * 0.405f, h * 0.198f)
                quadraticTo(w * 0.402f, h * 0.085f, w * 0.50f, h * 0.08f)
                quadraticTo(w * 0.598f, h * 0.085f, w * 0.595f, h * 0.198f)
                quadraticTo(w * 0.548f, h * 0.142f, w * 0.50f, h * 0.138f)
                quadraticTo(w * 0.452f, h * 0.142f, w * 0.405f, h * 0.198f)
                close()
            }
        }
        drawPath(hair, color = hairColor)

        // Subtle crisp eyes so faces look alive & expressive
        val eyeColor = Color(0xFF1F1B18)
        drawCircle(color = eyeColor, radius = w * 0.013f, center = Offset(w * 0.466f, h * 0.194f))
        drawCircle(color = eyeColor, radius = w * 0.013f, center = Offset(w * 0.534f, h * 0.194f))

        if (cosmetic.hasShoulderCrest) {
            drawCircle(color = highlight, radius = w * 0.044f, center = Offset(w * 0.305f, h * 0.34f))
            drawCircle(color = highlight, radius = w * 0.044f, center = Offset(w * 0.695f, h * 0.34f))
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
