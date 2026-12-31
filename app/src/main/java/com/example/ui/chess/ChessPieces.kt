package com.example.ui.chess

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.BlackPieceFill
import com.example.ui.theme.BlackPieceShade
import com.example.ui.theme.BlackPieceStroke
import com.example.ui.theme.WhitePieceFill
import com.example.ui.theme.WhitePieceShade
import com.example.ui.theme.WhitePieceStroke

@Composable
fun ChessPieceIcon(
    piece: Piece,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true
) {
    Canvas(modifier = modifier) {
        drawChessPiece(piece = piece, showShadow = showShadow)
    }
}

private fun DrawScope.drawChessPiece(piece: Piece, showShadow: Boolean) {
    val s = minOf(size.width, size.height)
    val scaleFactor = s / 100f
    val isWhite = piece.color == PieceColor.WHITE
    val mainColor = if (isWhite) WhitePieceFill else BlackPieceFill
    val shadeColor = if (isWhite) WhitePieceShade else BlackPieceShade
    val strokeColor = if (isWhite) WhitePieceStroke else BlackPieceStroke
    val detailColor = if (isWhite) Color(0xFF3E362C) else Color(0xFFD9D0C0)
    val fillBrush = Brush.linearGradient(
        colors = listOf(mainColor, shadeColor),
        start = Offset(22f, 10f),
        end = Offset(82f, 92f)
    )
    val outline = Stroke(
        width = if (isWhite) 3.1f else 2.8f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val detailStroke = Stroke(
        width = 2.4f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
        if (showShadow) {
            drawOval(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(19f, 83.5f),
                size = Size(62f, 10f)
            )
        }

        when (piece.type) {
            PieceType.PAWN -> drawPawn(fillBrush, strokeColor, detailColor, outline, detailStroke)
            PieceType.ROOK -> drawRook(fillBrush, strokeColor, detailColor, outline, detailStroke)
            PieceType.KNIGHT -> drawKnight(fillBrush, strokeColor, detailColor, outline, detailStroke)
            PieceType.BISHOP -> drawBishop(fillBrush, strokeColor, detailColor, outline, detailStroke)
            PieceType.QUEEN -> drawQueen(fillBrush, strokeColor, detailColor, outline, detailStroke)
            PieceType.KING -> drawKing(fillBrush, strokeColor, detailColor, outline, detailStroke)
        }
    }
}

private fun DrawScope.drawPawn(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    val body = Path().apply {
        moveTo(27f, 86f)
        lineTo(73f, 86f)
        cubicTo(73f, 75f, 65f, 69f, 59f, 63f)
        lineTo(56f, 48f)
        lineTo(44f, 48f)
        lineTo(41f, 63f)
        cubicTo(35f, 69f, 27f, 75f, 27f, 86f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = stroke, style = outline)

    // Collar
    drawRoundRect(
        brush = fill,
        topLeft = Offset(36f, 42f),
        size = Size(28f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(36f, 42f),
        size = Size(28f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f),
        style = outline
    )

    // Head
    drawCircle(brush = fill, radius = 13.5f, center = Offset(50f, 30f))
    drawCircle(color = stroke, radius = 13.5f, center = Offset(50f, 30f), style = outline)

    // Base trim line
    drawLine(color = detail, start = Offset(32f, 79f), end = Offset(68f, 79f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawRook(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    val path = Path().apply {
        moveTo(23f, 86f)
        lineTo(77f, 86f)
        lineTo(77f, 77f)
        lineTo(70f, 71f)
        lineTo(66f, 41f)
        lineTo(75f, 34f)
        lineTo(75f, 19f)
        lineTo(63f, 19f)
        lineTo(63f, 27f)
        lineTo(56f, 27f)
        lineTo(56f, 19f)
        lineTo(44f, 19f)
        lineTo(44f, 27f)
        lineTo(37f, 27f)
        lineTo(37f, 19f)
        lineTo(25f, 19f)
        lineTo(25f, 34f)
        lineTo(34f, 41f)
        lineTo(30f, 71f)
        lineTo(23f, 77f)
        close()
    }
    drawPath(path, brush = fill)
    drawPath(path, color = stroke, style = outline)

    // Masonry accent lines
    drawLine(detail, Offset(29f, 35f), Offset(71f, 35f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(35f, 42f), Offset(65f, 42f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(31f, 71f), Offset(69f, 71f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(27f, 78f), Offset(73f, 78f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawKnight(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    val horse = Path().apply {
        moveTo(23f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 77f)
        lineTo(71f, 71f)
        // Back of neck / mane curve
        cubicTo(76f, 52f, 75f, 29f, 58f, 20f)
        lineTo(56f, 13f)
        lineTo(48f, 20f)
        // Forehead to muzzle
        cubicTo(39f, 21f, 31f, 29f, 24f, 41f)
        lineTo(20f, 51f)
        cubicTo(20f, 57f, 25f, 59f, 30f, 58f)
        lineTo(35f, 54f)
        // Jaw to chest
        cubicTo(42f, 53f, 46f, 48f, 46f, 44f)
        cubicTo(45f, 55f, 32f, 60f, 30f, 71f)
        lineTo(23f, 77f)
        close()
    }
    drawPath(horse, brush = fill)
    drawPath(horse, color = stroke, style = outline)

    // Eye & nostril
    drawCircle(color = detail, radius = 2.6f, center = Offset(40f, 33f))
    drawCircle(color = detail, radius = 1.8f, center = Offset(26.5f, 49.5f))

    // Mane accent line
    val mane = Path().apply {
        moveTo(57f, 25f)
        cubicTo(68f, 33f, 70f, 50f, 65f, 66f)
    }
    drawPath(mane, color = detail, style = detailStroke)

    // Base lines
    drawLine(detail, Offset(30f, 72f), Offset(71f, 72f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(26f, 79f), Offset(75f, 79f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawBishop(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    // Base pedestal
    val pedestal = Path().apply {
        moveTo(23f, 86f)
        lineTo(77f, 86f)
        lineTo(73f, 76f)
        lineTo(62f, 71f)
        lineTo(57f, 57f)
        lineTo(43f, 57f)
        lineTo(38f, 71f)
        lineTo(27f, 76f)
        close()
    }
    drawPath(pedestal, brush = fill)
    drawPath(pedestal, color = stroke, style = outline)

    // Mitre
    val mitre = Path().apply {
        moveTo(50f, 19f)
        cubicTo(66f, 31f, 69f, 45f, 58f, 57f)
        lineTo(42f, 57f)
        cubicTo(31f, 45f, 34f, 31f, 50f, 19f)
        close()
    }
    drawPath(mitre, brush = fill)
    drawPath(mitre, color = stroke, style = outline)

    // Collar band
    drawRoundRect(
        brush = fill,
        topLeft = Offset(37f, 54f),
        size = Size(26f, 6.5f),
        cornerRadius = CornerRadius(3.5f, 3.5f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(37f, 54f),
        size = Size(26f, 6.5f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
        style = outline
    )

    // Finial dot
    drawCircle(brush = fill, radius = 5f, center = Offset(50f, 15.5f))
    drawCircle(color = stroke, radius = 5f, center = Offset(50f, 15.5f), style = outline)

    // Diagonal notch + cross mark
    drawLine(detail, Offset(54f, 30f), Offset(43f, 43f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(detail, Offset(30f, 79f), Offset(70f, 79f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawQueen(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    // Crown & body
    val crown = Path().apply {
        moveTo(26f, 86f)
        lineTo(74f, 86f)
        lineTo(76f, 76f)
        lineTo(68f, 65f)
        lineTo(82f, 31f)
        lineTo(64f, 48f)
        lineTo(65f, 22f)
        lineTo(54f, 44f)
        lineTo(50f, 17f)
        lineTo(46f, 44f)
        lineTo(35f, 22f)
        lineTo(36f, 48f)
        lineTo(18f, 31f)
        lineTo(32f, 65f)
        lineTo(24f, 76f)
        close()
    }
    drawPath(crown, brush = fill)
    drawPath(crown, color = stroke, style = outline)

    // Crown orbs
    val orbs = listOf(
        Offset(17f, 28f),
        Offset(34f, 19f),
        Offset(50f, 14f),
        Offset(66f, 19f),
        Offset(83f, 28f)
    )
    for (pt in orbs) {
        drawCircle(brush = fill, radius = 4.2f, center = pt)
        drawCircle(color = stroke, radius = 4.2f, center = pt, style = outline)
    }

    // Accent bands
    drawLine(detail, Offset(33f, 65f), Offset(67f, 65f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(28f, 74f), Offset(72f, 74f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(28f, 80f), Offset(72f, 80f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawKing(
    fill: Brush,
    stroke: Color,
    detail: Color,
    outline: Stroke,
    detailStroke: Stroke
) {
    // Cross finial
    drawLine(stroke, Offset(50f, 10f), Offset(50f, 28f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(stroke, Offset(42f, 17f), Offset(58f, 17f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    val finialColor = if (stroke == WhitePieceStroke) WhitePieceFill else BlackPieceFill
    drawLine(finialColor, Offset(50f, 11.2f), Offset(50f, 26.8f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    drawLine(finialColor, Offset(43.2f, 17f), Offset(56.8f, 17f), strokeWidth = 2.2f, cap = StrokeCap.Round)

    // Lobed royal crown
    val body = Path().apply {
        moveTo(25f, 86f)
        lineTo(75f, 86f)
        lineTo(77f, 76f)
        lineTo(68f, 65f)
        cubicTo(82f, 52f, 86f, 34f, 71f, 28f)
        cubicTo(61f, 25f, 54f, 31f, 50f, 38f)
        cubicTo(46f, 31f, 39f, 25f, 29f, 28f)
        cubicTo(14f, 34f, 18f, 52f, 32f, 65f)
        lineTo(23f, 76f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = stroke, style = outline)

    // Center spine & crown collar lines
    drawLine(detail, Offset(50f, 38f), Offset(50f, 64f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawArc(
        color = detail,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Rect(Offset(32f, 61f), Size(36f, 12f)).topLeft,
        size = Size(36f, 12f),
        style = detailStroke
    )
    drawLine(detail, Offset(28f, 74f), Offset(72f, 74f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
    drawLine(detail, Offset(27f, 80f), Offset(73f, 80f), strokeWidth = detailStroke.width, cap = StrokeCap.Round)
}
