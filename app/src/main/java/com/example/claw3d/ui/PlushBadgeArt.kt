package com.example.claw3d.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.claw3d.data.PlushKind
import com.example.claw3d.data.PlushSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-crafted cute 2D vector illustration matching each 3D plushie silhouette,
 * used in the Arcade Hub previews, Collection grid, Shop details, and Prize Celebration popup.
 */
@Composable
fun PlushBadgeArt(
    spec: PlushSpec,
    modifier: Modifier = Modifier,
    isLocked: Boolean = false,
) {
    val primary = if (isLocked) Color(0xFF392E5C) else Color(spec.primaryColor)
    val secondary = if (isLocked) Color(0xFF4B3F72) else Color(spec.secondaryColor)
    val accent = if (isLocked) Color(0xFF5D5088) else Color(spec.accentColor)
    val eyeColor = if (isLocked) Color(0xFF21183A) else Color(0xFF1F162A)
    val cheekColor = if (isLocked) Color.Transparent else Color(0xFFFF7DA4).copy(alpha = 0.72f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val r = minOf(w, h) * 0.30f

        when (spec.kind) {
            PlushKind.BEAR, PlushKind.PANDA, PlushKind.CROWN_BEAR -> {
                val earC = if (spec.kind == PlushKind.PANDA) secondary else primary
                drawCircle(earC, r * 0.38f, Offset(cx - r * 0.74f, cy - r * 0.74f))
                drawCircle(earC, r * 0.38f, Offset(cx + r * 0.74f, cy - r * 0.74f))
                if (spec.kind != PlushKind.PANDA) {
                    drawCircle(secondary, r * 0.21f, Offset(cx - r * 0.74f, cy - r * 0.74f))
                    drawCircle(secondary, r * 0.21f, Offset(cx + r * 0.74f, cy - r * 0.74f))
                }
                drawCircle(primary, r, Offset(cx, cy))
                if (spec.kind == PlushKind.PANDA) {
                    drawOval(secondary, Offset(cx - r * 0.58f, cy - r * 0.24f), Size(r * 0.44f, r * 0.38f))
                    drawOval(secondary, Offset(cx + r * 0.14f, cy - r * 0.24f), Size(r * 0.44f, r * 0.38f))
                }
                drawOval(secondary, Offset(cx - r * 0.38f, cy + r * 0.08f), Size(r * 0.76f, r * 0.54f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
                if (spec.kind == PlushKind.CROWN_BEAR) {
                    drawCrown(cx, cy - r * 0.92f, r * 0.72f, Color(0xFFFFCA3A), isLocked)
                }
            }
            PlushKind.BUNNY -> {
                drawOval(primary, Offset(cx - r * 0.62f, cy - r * 1.80f), Size(r * 0.44f, r * 1.15f))
                drawOval(primary, Offset(cx + r * 0.18f, cy - r * 1.80f), Size(r * 0.44f, r * 1.15f))
                drawOval(accent, Offset(cx - r * 0.51f, cy - r * 1.62f), Size(r * 0.22f, r * 0.80f))
                drawOval(accent, Offset(cx + r * 0.29f, cy - r * 1.62f), Size(r * 0.22f, r * 0.80f))
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(secondary, Offset(cx - r * 0.32f, cy + r * 0.12f), Size(r * 0.64f, r * 0.46f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
            }
            PlushKind.CAT, PlushKind.FOX -> {
                drawTriangle(cx - r * 0.82f, cy - r * 0.34f, cx - r * 0.22f, cy - r * 0.66f, cx - r * 0.62f, cy - r * 1.38f, primary)
                drawTriangle(cx + r * 0.82f, cy - r * 0.34f, cx + r * 0.22f, cy - r * 0.66f, cx + r * 0.62f, cy - r * 1.38f, primary)
                drawTriangle(cx - r * 0.68f, cy - r * 0.46f, cx - r * 0.32f, cy - r * 0.66f, cx - r * 0.58f, cy - r * 1.12f, secondary)
                drawTriangle(cx + r * 0.68f, cy - r * 0.46f, cx + r * 0.32f, cy - r * 0.66f, cx + r * 0.58f, cy - r * 1.12f, secondary)
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(secondary, Offset(cx - r * 0.42f, cy + r * 0.08f), Size(r * 0.84f, r * 0.56f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
            }
            PlushKind.DOG -> {
                drawOval(accent, Offset(cx - r * 1.24f, cy - r * 0.42f), Size(r * 0.48f, r * 0.96f))
                drawOval(accent, Offset(cx + r * 0.76f, cy - r * 0.42f), Size(r * 0.48f, r * 0.96f))
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(secondary, Offset(cx - r * 0.42f, cy + r * 0.06f), Size(r * 0.84f, r * 0.58f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
            }
            PlushKind.DUCK -> {
                drawOval(primary, Offset(cx - r * 0.18f, cy - r * 1.25f), Size(r * 0.36f, r * 0.45f))
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(accent, Offset(cx - r * 0.42f, cy + r * 0.06f), Size(r * 0.84f, r * 0.36f))
                drawCircle(eyeColor, r * 0.14f, Offset(cx - r * 0.36f, cy - r * 0.14f))
                drawCircle(eyeColor, r * 0.14f, Offset(cx + r * 0.36f, cy - r * 0.14f))
                if (!isLocked) {
                    drawCircle(Color.White, r * 0.055f, Offset(cx - r * 0.31f, cy - r * 0.19f))
                    drawCircle(Color.White, r * 0.055f, Offset(cx + r * 0.41f, cy - r * 0.19f))
                }
            }
            PlushKind.FROG -> {
                drawCircle(primary, r * 0.42f, Offset(cx - r * 0.56f, cy - r * 0.76f))
                drawCircle(primary, r * 0.42f, Offset(cx + r * 0.56f, cy - r * 0.76f))
                drawOval(primary, Offset(cx - r * 1.06f, cy - r * 0.68f), Size(r * 2.12f, r * 1.56f))
                drawCircle(eyeColor, r * 0.16f, Offset(cx - r * 0.56f, cy - r * 0.76f))
                drawCircle(eyeColor, r * 0.16f, Offset(cx + r * 0.56f, cy - r * 0.76f))
                if (!isLocked) {
                    drawCircle(Color.White, r * 0.06f, Offset(cx - r * 0.51f, cy - r * 0.81f))
                    drawCircle(Color.White, r * 0.06f, Offset(cx + r * 0.61f, cy - r * 0.81f))
                    drawOval(cheekColor, Offset(cx - r * 0.78f, cy + r * 0.06f), Size(r * 0.30f, r * 0.18f))
                    drawOval(cheekColor, Offset(cx + r * 0.48f, cy + r * 0.06f), Size(r * 0.30f, r * 0.18f))
                }
            }
            PlushKind.UNICORN -> {
                drawTriangle(cx - r * 0.20f, cy - r * 0.76f, cx + r * 0.20f, cy - r * 0.76f, cx, cy - r * 1.82f, accent)
                drawCircle(secondary, r * 0.34f, Offset(cx - r * 0.46f, cy - r * 0.78f))
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(secondary, Offset(cx - r * 0.38f, cy + r * 0.10f), Size(r * 0.76f, r * 0.48f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = secondary)
            }
            PlushKind.DINO -> {
                drawTriangle(cx - r * 0.36f, cy - r * 0.72f, cx + r * 0.04f, cy - r * 0.72f, cx - r * 0.18f, cy - r * 1.38f, accent)
                drawTriangle(cx + r * 0.10f, cy - r * 0.68f, cx + r * 0.50f, cy - r * 0.68f, cx + r * 0.30f, cy - r * 1.28f, accent)
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(secondary, Offset(cx - r * 0.40f, cy + r * 0.08f), Size(r * 0.80f, r * 0.52f))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
            }
            PlushKind.DRAGON -> {
                drawTriangle(cx - r * 0.68f, cy - r * 0.56f, cx - r * 0.32f, cy - r * 0.78f, cx - r * 0.76f, cy - r * 1.48f, accent)
                drawTriangle(cx + r * 0.68f, cy - r * 0.56f, cx + r * 0.32f, cy - r * 0.78f, cx + r * 0.76f, cy - r * 1.48f, accent)
                drawTriangle(cx - r * 0.90f, cy + r * 0.30f, cx - r * 1.48f, cy - r * 0.30f, cx - r * 0.86f, cy - r * 0.15f, secondary)
                drawTriangle(cx + r * 0.90f, cy + r * 0.30f, cx + r * 1.48f, cy - r * 0.30f, cx + r * 0.86f, cy - r * 0.15f, secondary)
                drawCircle(primary, r, Offset(cx, cy))
                drawCuteFace(cx, cy, r, eyeColor, cheekColor, noseColor = accent)
            }
            PlushKind.ROBOT -> {
                drawRoundRect(secondary, Offset(cx - r * 0.08f, cy - r * 1.42f), Size(r * 0.16f, r * 0.58f), CornerRadius(6f))
                drawCircle(accent, r * 0.22f, Offset(cx, cy - r * 1.46f))
                drawRoundRect(primary, Offset(cx - r * 1.02f, cy - r * 0.82f), Size(r * 2.04f, r * 1.62f), CornerRadius(r * 0.36f))
                drawRoundRect(eyeColor, Offset(cx - r * 0.76f, cy - r * 0.42f), Size(r * 1.52f, r * 0.68f), CornerRadius(r * 0.20f))
                drawCircle(if (isLocked) eyeColor else accent, r * 0.16f, Offset(cx - r * 0.34f, cy - r * 0.08f))
                drawCircle(if (isLocked) eyeColor else accent, r * 0.16f, Offset(cx + r * 0.34f, cy - r * 0.08f))
            }
            PlushKind.ROCKET -> {
                drawTriangle(cx - r * 0.52f, cy + r * 0.45f, cx - r * 1.08f, cy + r * 0.95f, cx - r * 0.44f, cy - r * 0.08f, primary)
                drawTriangle(cx + r * 0.52f, cy + r * 0.45f, cx + r * 1.08f, cy + r * 0.95f, cx + r * 0.44f, cy - r * 0.08f, primary)
                drawRoundRect(secondary, Offset(cx - r * 0.54f, cy - r * 0.58f), Size(r * 1.08f, r * 1.38f), CornerRadius(r * 0.32f))
                drawTriangle(cx - r * 0.56f, cy - r * 0.44f, cx + r * 0.56f, cy - r * 0.44f, cx, cy - r * 1.48f, primary)
                drawCircle(if (isLocked) eyeColor else accent, r * 0.28f, Offset(cx, cy + r * 0.06f))
            }
            PlushKind.ALIEN -> {
                drawLine(primary, Offset(cx - r * 0.34f, cy - r * 0.78f), Offset(cx - r * 0.58f, cy - r * 1.42f), strokeWidth = 8f)
                drawLine(primary, Offset(cx + r * 0.34f, cy - r * 0.78f), Offset(cx + r * 0.58f, cy - r * 1.42f), strokeWidth = 8f)
                drawCircle(accent, r * 0.20f, Offset(cx - r * 0.58f, cy - r * 1.42f))
                drawCircle(accent, r * 0.20f, Offset(cx + r * 0.58f, cy - r * 1.42f))
                drawCircle(primary, r, Offset(cx, cy))
                drawOval(eyeColor, Offset(cx - r * 0.62f, cy - r * 0.30f), Size(r * 0.42f, r * 0.52f))
                drawOval(eyeColor, Offset(cx + r * 0.20f, cy - r * 0.30f), Size(r * 0.42f, r * 0.52f))
                if (!isLocked) {
                    drawCircle(Color.White, r * 0.08f, Offset(cx - r * 0.36f, cy - r * 0.14f))
                    drawCircle(Color.White, r * 0.08f, Offset(cx + r * 0.46f, cy - r * 0.14f))
                }
            }
            PlushKind.STAR_BUDDY -> {
                val path = Path()
                for (i in 0 until 10) {
                    val ang = (-90.0 + i * 36.0) * PI / 180.0
                    val rad = if (i % 2 == 0) r * 1.24f else r * 0.58f
                    val px = cx + (cos(ang) * rad).toFloat()
                    val py = (cy - r * 0.08f) + (sin(ang) * rad).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, primary)
                drawCircle(eyeColor, r * 0.13f, Offset(cx - r * 0.28f, cy - r * 0.12f))
                drawCircle(eyeColor, r * 0.13f, Offset(cx + r * 0.28f, cy - r * 0.12f))
                if (!isLocked) {
                    drawCircle(Color.White, r * 0.05f, Offset(cx - r * 0.24f, cy - r * 0.16f))
                    drawCircle(Color.White, r * 0.05f, Offset(cx + r * 0.32f, cy - r * 0.16f))
                }
            }
        }
    }
}

private fun DrawScope.drawCuteFace(
    cx: Float,
    cy: Float,
    r: Float,
    eyeColor: Color,
    cheekColor: Color,
    noseColor: Color,
) {
    drawCircle(eyeColor, r * 0.14f, Offset(cx - r * 0.34f, cy - r * 0.10f))
    drawCircle(eyeColor, r * 0.14f, Offset(cx + r * 0.34f, cy - r * 0.10f))
    if (cheekColor.alpha > 0.01f) {
        drawCircle(Color.White, r * 0.055f, Offset(cx - r * 0.29f, cy - r * 0.15f))
        drawCircle(Color.White, r * 0.055f, Offset(cx + r * 0.39f, cy - r * 0.15f))
        drawOval(cheekColor, Offset(cx - r * 0.72f, cy + r * 0.06f), Size(r * 0.26f, r * 0.16f))
        drawOval(cheekColor, Offset(cx + r * 0.46f, cy + r * 0.06f), Size(r * 0.26f, r * 0.16f))
    }
    drawOval(noseColor, Offset(cx - r * 0.12f, cy + r * 0.16f), Size(r * 0.24f, r * 0.16f))
}

private fun DrawScope.drawTriangle(
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(x1, y1)
        lineTo(x2, y2)
        lineTo(x3, y3)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawCrown(cx: Float, bottomY: Float, width: Float, color: Color, isLocked: Boolean) {
    if (isLocked) return
    val hw = width * 0.5f
    val h = width * 0.55f
    val path = Path().apply {
        moveTo(cx - hw, bottomY)
        lineTo(cx - hw * 1.05f, bottomY - h)
        lineTo(cx - hw * 0.38f, bottomY - h * 0.45f)
        lineTo(cx, bottomY - h * 1.15f)
        lineTo(cx + hw * 0.38f, bottomY - h * 0.45f)
        lineTo(cx + hw * 1.05f, bottomY - h)
        lineTo(cx + hw, bottomY)
        close()
    }
    drawPath(path, color)
}
