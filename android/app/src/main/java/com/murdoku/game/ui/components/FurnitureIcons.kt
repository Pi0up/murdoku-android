package com.murdoku.game.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.murdoku.game.engine.Furniture

fun DrawScope.drawFurnitureGlyph(
    furniture: Furniture,
    topLeft: Offset,
    cellSize: Float,
    alpha: Float = 1f,
) {
    if (furniture == Furniture.EMPTY) return
    val pad = cellSize * 0.22f
    val x = topLeft.x
    val y = topLeft.y
    val w = cellSize - pad * 2f
    val h = cellSize - pad * 2f
    val cx = x + cellSize / 2f
    val cy = y + cellSize / 2f
    val ox = x + pad
    val oy = y + pad
    val strokeW = (cellSize * 0.04f).coerceAtLeast(1.2f)

    if (furniture.isBlocking) {
        // Subtle diagonal hatching across blocking cells so they unmistakably read as non-occupiable
        val hatchColor = Color(0xFF3E454D).copy(alpha = 0.14f * alpha)
        val step = cellSize / 4f
        var i = 0
        while (i <= 7) {
            val d = step * i
            val x1 = (x + d - cellSize).coerceIn(x, x + cellSize)
            val y1 = (y + d - (x1 - x)).coerceIn(y, y + cellSize)
            val x2 = (x + d).coerceIn(x, x + cellSize)
            val y2 = (y + d - (x2 - x)).coerceIn(y, y + cellSize)
            drawLine(hatchColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokeW * 0.8f)
            i++
        }
    }

    val wood = Color(0xFF6B4F35).copy(alpha = alpha)
    val woodLight = Color(0xFFA67C52).copy(alpha = alpha)
    val slate = Color(0xFF475569).copy(alpha = alpha)
    val green = Color(0xFF2F6F4E).copy(alpha = alpha)
    val greenDark = Color(0xFF1F4D36).copy(alpha = alpha)
    val fabric = Color(0xFF5A6D7E).copy(alpha = alpha)
    val rug = Color(0xFF9C4242).copy(alpha = 0.72f * alpha)
    val bedSheet = Color(0xFFDCE5EE).copy(alpha = alpha)
    val glass = Color(0xFF3B82A6).copy(alpha = alpha)
    val stone = Color(0xFF5D6670).copy(alpha = alpha)
    val flame = Color(0xFFD97706).copy(alpha = alpha)

    when (furniture) {
        Furniture.EMPTY -> Unit

        Furniture.CHAIR -> {
            // Simple overhead chair: backrest + seat
            drawRoundRect(
                color = woodLight,
                topLeft = Offset(ox + w * 0.15f, oy + h * 0.25f),
                size = Size(w * 0.7f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
            drawRoundRect(
                color = wood,
                topLeft = Offset(ox + w * 0.15f, oy + h * 0.12f),
                size = Size(w * 0.7f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            drawRoundRect(
                color = wood,
                topLeft = Offset(ox + w * 0.15f, oy + h * 0.25f),
                size = Size(w * 0.7f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                style = Stroke(strokeW * 0.8f),
            )
        }

        Furniture.CARPET -> {
            drawRect(
                color = rug,
                topLeft = Offset(ox, oy + h * 0.14f),
                size = Size(w, h * 0.72f),
            )
            drawRect(
                color = Color(0xFFF6E6C9).copy(alpha = alpha),
                topLeft = Offset(ox + w * 0.14f, oy + h * 0.26f),
                size = Size(w * 0.72f, h * 0.48f),
                style = Stroke(strokeW * 0.9f),
            )
        }

        Furniture.BED -> {
            drawRoundRect(
                color = bedSheet,
                topLeft = Offset(ox + w * 0.05f, oy),
                size = Size(w * 0.9f, h),
                cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            )
            drawRoundRect(
                color = wood,
                topLeft = Offset(ox + w * 0.05f, oy),
                size = Size(w * 0.9f, h),
                cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                style = Stroke(strokeW),
            )
            // Pillow
            drawRoundRect(
                color = Color.White.copy(alpha = alpha),
                topLeft = Offset(ox + w * 0.18f, oy + h * 0.12f),
                size = Size(w * 0.64f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            // Blanket
            drawRect(
                color = Color(0xFF4A6FA5).copy(alpha = 0.75f * alpha),
                topLeft = Offset(ox + w * 0.07f, oy + h * 0.44f),
                size = Size(w * 0.86f, h * 0.54f),
            )
        }

        Furniture.SOFA -> {
            drawRoundRect(
                color = fabric,
                topLeft = Offset(ox, oy + h * 0.20f),
                size = Size(w, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            )
            // Backrest
            drawRoundRect(
                color = slate,
                topLeft = Offset(ox + w * 0.04f, oy + h * 0.14f),
                size = Size(w * 0.92f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            // Cushion divider
            drawLine(
                color = Color.White.copy(alpha = 0.45f * alpha),
                start = Offset(cx, oy + h * 0.36f),
                end = Offset(cx, oy + h * 0.82f),
                strokeWidth = strokeW * 0.8f,
            )
        }

        Furniture.WINDOW -> {
            drawRect(
                color = glass.copy(alpha = 0.25f * alpha),
                topLeft = Offset(ox, oy + h * 0.28f),
                size = Size(w, h * 0.44f),
            )
            drawRect(
                color = glass,
                topLeft = Offset(ox, oy + h * 0.28f),
                size = Size(w, h * 0.44f),
                style = Stroke(strokeW),
            )
            drawLine(
                color = glass,
                start = Offset(cx, oy + h * 0.28f),
                end = Offset(cx, oy + h * 0.72f),
                strokeWidth = strokeW * 0.9f,
            )
            drawLine(
                color = glass,
                start = Offset(ox, cy),
                end = Offset(ox + w, cy),
                strokeWidth = strokeW * 0.9f,
            )
        }

        Furniture.TABLE -> {
            drawRoundRect(
                color = wood,
                topLeft = Offset(ox, oy + h * 0.10f),
                size = Size(w, h * 0.80f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
            drawRoundRect(
                color = woodLight,
                topLeft = Offset(ox + w * 0.10f, oy + h * 0.20f),
                size = Size(w * 0.80f, h * 0.60f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            // Small 'blocked' cross mark subtly in center
            drawLine(
                wood,
                Offset(cx - w * 0.12f, cy - h * 0.12f),
                Offset(cx + w * 0.12f, cy + h * 0.12f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawLine(
                wood,
                Offset(cx + w * 0.12f, cy - h * 0.12f),
                Offset(cx - w * 0.12f, cy + h * 0.12f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }

        Furniture.PLANT -> {
            drawCircle(
                color = greenDark,
                radius = w * 0.28f,
                center = Offset(cx - w * 0.14f, cy - h * 0.08f),
            )
            drawCircle(
                color = green,
                radius = w * 0.28f,
                center = Offset(cx + w * 0.14f, cy - h * 0.08f),
            )
            drawCircle(
                color = green,
                radius = w * 0.26f,
                center = Offset(cx, cy + h * 0.16f),
            )
            drawCircle(
                color = wood,
                radius = w * 0.16f,
                center = Offset(cx, cy),
            )
        }

        Furniture.BOOKSHELF -> {
            drawRect(
                color = wood,
                topLeft = Offset(ox, oy + h * 0.08f),
                size = Size(w, h * 0.84f),
            )
            val colors = listOf(
                Color(0xFFB54D4D),
                Color(0xFF4F7CAC),
                Color(0xFFD1A34F),
                Color(0xFF5A8F6B),
            )
            for (b in 0 until 4) {
                drawRect(
                    color = colors[b].copy(alpha = alpha),
                    topLeft = Offset(ox + w * (0.08f + b * 0.22f), oy + h * 0.18f),
                    size = Size(w * 0.17f, h * 0.28f),
                )
                drawRect(
                    color = colors[(b + 2) % 4].copy(alpha = alpha),
                    topLeft = Offset(ox + w * (0.08f + b * 0.22f), oy + h * 0.54f),
                    size = Size(w * 0.17f, h * 0.28f),
                )
            }
        }

        Furniture.STATUE -> {
            drawCircle(
                color = stone.copy(alpha = 0.35f * alpha),
                radius = w * 0.44f,
                center = Offset(cx, cy),
            )
            val diamond = Path().apply {
                moveTo(cx, oy + h * 0.06f)
                lineTo(ox + w * 0.90f, cy)
                lineTo(cx, oy + h * 0.94f)
                lineTo(ox + w * 0.10f, cy)
                close()
            }
            drawPath(diamond, color = stone)
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = alpha),
                radius = w * 0.16f,
                center = Offset(cx, cy),
            )
        }

        Furniture.FIREPLACE -> {
            drawRoundRect(
                color = slate,
                topLeft = Offset(ox, oy + h * 0.14f),
                size = Size(w, h * 0.72f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            drawRect(
                color = Color(0xFF1F2933).copy(alpha = alpha),
                topLeft = Offset(ox + w * 0.18f, oy + h * 0.34f),
                size = Size(w * 0.64f, h * 0.46f),
            )
            val firePath = Path().apply {
                moveTo(cx, oy + h * 0.38f)
                lineTo(ox + w * 0.68f, oy + h * 0.74f)
                lineTo(ox + w * 0.32f, oy + h * 0.74f)
                close()
            }
            drawPath(firePath, color = flame)
        }
    }
}
