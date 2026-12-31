package com.example.ui.chess

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.BoardPosition
import com.example.chess.ChessMove
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.LocalChessBoardColors

@Composable
fun ChessBoardView(
    position: BoardPosition,
    selectedSquare: Square?,
    legalTargets: Set<Square>,
    lastMove: ChessMove?,
    checkedKingSquare: Square?,
    isFlipped: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardColors = LocalChessBoardColors.current
    val boardCd = stringResource(R.string.cd_chess_board)

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = boardCd }
            .testTag("chess_board"),
        shape = RoundedCornerShape(14.dp),
        color = boardColors.frame,
        shadowElevation = 6.dp,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .padding(5.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(0.5.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (displayRow in 0..7) {
                    val row = if (isFlipped) 7 - displayRow else displayRow
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (displayCol in 0..7) {
                            val col = if (isFlipped) 7 - displayCol else displayCol
                            val square = Square(row, col)
                            val isLight = (row + col) % 2 == 0
                            val piece = position.pieceAt(square)
                            val isSelected = selectedSquare == square
                            val isLastMove = lastMove?.from == square || lastMove?.to == square
                            val isLegalTarget = square in legalTargets
                            val isChecked = checkedKingSquare == square
                            val isEnPassantCapture = isLegalTarget &&
                                position.enPassantTarget == square &&
                                selectedSquare != null &&
                                position.pieceAt(selectedSquare)?.type == PieceType.PAWN
                            val isCaptureTarget = isLegalTarget && (piece != null || isEnPassantCapture)

                            val baseColor = if (isLight) boardColors.lightSquare else boardColors.darkSquare
                            val coordColor = if (isLight) boardColors.darkSquare else boardColors.lightSquare
                            val dotColor = if (isLight) boardColors.dotOnLight else boardColors.dotOnDark

                            val pieceScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.09f else 1f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                                label = "piece_scale"
                            )

                            val sqDescription = buildSquareDescription(square, piece?.color, piece?.type)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(baseColor)
                                    .testTag("square_${square.toAlgebraic()}")
                                    .semantics { contentDescription = sqDescription }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSquareClick(square) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                // Last move & selection highlight tint
                                if (isLastMove) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(boardColors.lastMoveTint)
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(boardColors.selectedTint)
                                    )
                                }

                                // Soft radial glow under king in check
                                if (isChecked) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    boardColors.checkGlow.copy(alpha = 0.92f),
                                                    boardColors.checkGlow.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                ),
                                                radius = size.minDimension * 0.62f
                                            )
                                        )
                                    }
                                }

                                // Coordinates tucked into outer rank/file squares
                                if (displayCol == 0) {
                                    Text(
                                        text = "${8 - row}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = coordColor.copy(alpha = 0.92f),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 3.dp, top = 2.dp)
                                    )
                                }
                                if (displayRow == 7) {
                                    Text(
                                        text = "${'a' + col}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = coordColor.copy(alpha = 0.92f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 3.dp, bottom = 1.dp)
                                    )
                                }

                                // Piece
                                if (piece != null) {
                                    ChessPieceIcon(
                                        piece = piece,
                                        modifier = Modifier
                                            .fillMaxSize(0.86f)
                                            .scale(pieceScale)
                                    )
                                }

                                // Legal move indicators
                                if (isLegalTarget) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        if (isCaptureTarget) {
                                            val strokeWidth = size.minDimension * 0.085f
                                            drawCircle(
                                                color = dotColor,
                                                radius = (size.minDimension - strokeWidth) * 0.46f,
                                                style = Stroke(width = strokeWidth)
                                            )
                                        } else {
                                            drawCircle(
                                                color = dotColor,
                                                radius = size.minDimension * 0.165f
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun buildSquareDescription(
    square: Square,
    color: PieceColor?,
    type: PieceType?
): String {
    val coord = square.toAlgebraic()
    if (color == null || type == null) return coord
    val colorName = stringResource(
        if (color == PieceColor.WHITE) R.string.player_white else R.string.player_black
    )
    val typeName = stringResource(
        when (type) {
            PieceType.KING -> R.string.piece_king
            PieceType.QUEEN -> R.string.piece_queen
            PieceType.ROOK -> R.string.piece_rook
            PieceType.BISHOP -> R.string.piece_bishop
            PieceType.KNIGHT -> R.string.piece_knight
            PieceType.PAWN -> R.string.piece_pawn
        }
    )
    return "$coord $colorName $typeName"
}
