package com.example.ui.chess

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.chess.ChessFeedbackEvent
import com.example.chess.ChessUiState
import com.example.chess.ChessViewModel
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.BlackPieceFill
import com.example.ui.theme.WhitePieceFill

@Composable
fun ChessScreen(viewModel: ChessViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(feedback) {
        val event = feedback?.second ?: return@LaunchedEffect
        when (event) {
            ChessFeedbackEvent.Move -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            ChessFeedbackEvent.Capture,
            ChessFeedbackEvent.Check,
            ChessFeedbackEvent.GameOver -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                WideChessLayout(
                    state = state,
                    onSquareClick = viewModel::onSquareTapped,
                    onModeSwitch = viewModel::setModeQuick,
                    onUndo = viewModel::undoMove,
                    onFlip = viewModel::flipBoard,
                    onNewGame = viewModel::openNewGameDialog
                )
            } else {
                CompactChessLayout(
                    state = state,
                    onSquareClick = viewModel::onSquareTapped,
                    onModeSwitch = viewModel::setModeQuick,
                    onUndo = viewModel::undoMove,
                    onFlip = viewModel::flipBoard,
                    onNewGame = viewModel::openNewGameDialog,
                    onOpenMoves = { viewModel.setMoveHistoryVisible(true) }
                )
            }
        }
    }

    val pendingPromotion = state.pendingPromotion
    if (pendingPromotion != null) {
        PromotionDialog(
            pending = pendingPromotion,
            onSelect = viewModel::onPromotionSelected,
            onDismiss = viewModel::dismissPromotion
        )
    }

    if (state.showNewGameDialog) {
        NewGameDialog(
            currentMode = state.mode,
            currentDifficulty = state.aiDifficulty,
            currentPlayerColor = state.playerColor,
            onStart = { mode, difficulty, color ->
                viewModel.startNewGame(mode, difficulty, color)
            },
            onDismiss = viewModel::dismissNewGameDialog
        )
    }

    if (state.showGameOverDialog && state.status.isGameOver) {
        GameOverDialog(
            status = state.status,
            onPlayAgain = {
                viewModel.startNewGame(
                    mode = state.mode,
                    aiDifficulty = state.aiDifficulty,
                    playerColor = state.playerColor
                )
            },
            onReviewBoard = viewModel::dismissGameOverDialog
        )
    }

    if (state.showMoveHistorySheet) {
        MoveHistorySheet(
            moves = state.moveHistory,
            onDismiss = { viewModel.setMoveHistoryVisible(false) }
        )
    }
}

@Composable
private fun CompactChessLayout(
    state: ChessUiState,
    onSquareClick: (com.example.chess.Square) -> Unit,
    onModeSwitch: (GameMode) -> Unit,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onNewGame: () -> Unit,
    onOpenMoves: () -> Unit
) {
    val topColor = if (state.isBoardFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header row: Brand + Mode switcher
        TopChessHeader(
            mode = state.mode,
            onModeSwitch = onModeSwitch,
            modifier = Modifier.fillMaxWidth()
        )

        // Centered board group
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusBanner(state = state, modifier = Modifier.fillMaxWidth())

            PlayerStrip(
                color = topColor,
                label = playerLabel(topColor, state),
                captured = capturedBy(topColor, state),
                advantage = materialAdvantageFor(topColor, state),
                isActive = !state.status.isGameOver && state.position.turn == topColor,
                isThinking = state.isAiThinking && state.position.turn == topColor,
                isInCheck = state.status is GameStatus.Check && state.status.sideInCheck == topColor
            )

            ChessBoardView(
                position = state.position,
                selectedSquare = state.selectedSquare,
                legalTargets = state.legalTargets,
                lastMove = state.lastMove,
                checkedKingSquare = state.checkedKingSquare,
                isFlipped = state.isBoardFlipped,
                onSquareClick = onSquareClick,
                modifier = Modifier.fillMaxWidth()
            )

            PlayerStrip(
                color = bottomColor,
                label = playerLabel(bottomColor, state),
                captured = capturedBy(bottomColor, state),
                advantage = materialAdvantageFor(bottomColor, state),
                isActive = !state.status.isGameOver && state.position.turn == bottomColor,
                isThinking = state.isAiThinking && state.position.turn == bottomColor,
                isInCheck = state.status is GameStatus.Check && state.status.sideInCheck == bottomColor
            )
        }

        // Bottom controls
        BottomActionBar(
            canUndo = state.canUndo,
            moveCount = state.moveHistory.size,
            showMovesButton = true,
            onUndo = onUndo,
            onMoves = onOpenMoves,
            onFlip = onFlip,
            onNewGame = onNewGame,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        )
    }
}

@Composable
private fun WideChessLayout(
    state: ChessUiState,
    onSquareClick: (com.example.chess.Square) -> Unit,
    onModeSwitch: (GameMode) -> Unit,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onNewGame: () -> Unit
) {
    val topColor = if (state.isBoardFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            ChessBoardView(
                position = state.position,
                selectedSquare = state.selectedSquare,
                legalTargets = state.legalTargets,
                lastMove = state.lastMove,
                checkedKingSquare = state.checkedKingSquare,
                isFlipped = state.isBoardFlipped,
                onSquareClick = onSquareClick,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TopChessHeader(
                    mode = state.mode,
                    onModeSwitch = onModeSwitch,
                    modifier = Modifier.fillMaxWidth()
                )
                StatusBanner(state = state, modifier = Modifier.fillMaxWidth())
                PlayerStrip(
                    color = topColor,
                    label = playerLabel(topColor, state),
                    captured = capturedBy(topColor, state),
                    advantage = materialAdvantageFor(topColor, state),
                    isActive = !state.status.isGameOver && state.position.turn == topColor,
                    isThinking = state.isAiThinking && state.position.turn == topColor,
                    isInCheck = state.status is GameStatus.Check && state.status.sideInCheck == topColor
                )
                PlayerStrip(
                    color = bottomColor,
                    label = playerLabel(bottomColor, state),
                    captured = capturedBy(bottomColor, state),
                    advantage = materialAdvantageFor(bottomColor, state),
                    isActive = !state.status.isGameOver && state.position.turn == bottomColor,
                    isThinking = state.isAiThinking && state.position.turn == bottomColor,
                    isInCheck = state.status is GameStatus.Check && state.status.sideInCheck == bottomColor
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_moves_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MoveHistoryList(
                        moves = state.moveHistory,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            BottomActionBar(
                canUndo = state.canUndo,
                moveCount = state.moveHistory.size,
                showMovesButton = false,
                onUndo = onUndo,
                onMoves = {},
                onFlip = onFlip,
                onNewGame = onNewGame,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TopChessHeader(
    mode: GameMode,
    onModeSwitch: (GameMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                ModePill(
                    label = stringResource(R.string.mode_vs_ai),
                    selected = mode == GameMode.VS_AI,
                    onClick = { onModeSwitch(GameMode.VS_AI) },
                    modifier = Modifier.testTag("mode_vs_ai_tab")
                )
                ModePill(
                    label = stringResource(R.string.mode_two_player),
                    selected = mode == GameMode.PASS_AND_PLAY,
                    onClick = { onModeSwitch(GameMode.PASS_AND_PLAY) },
                    modifier = Modifier.testTag("mode_two_player_tab")
                )
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusBanner(
    state: ChessUiState,
    modifier: Modifier = Modifier
) {
    val text = when (val status = state.status) {
        is GameStatus.Checkmate -> stringResource(
            if (status.winner == PieceColor.WHITE) {
                R.string.status_checkmate_white
            } else {
                R.string.status_checkmate_black
            }
        )
        GameStatus.Stalemate -> stringResource(R.string.status_stalemate)
        GameStatus.DrawInsufficientMaterial -> stringResource(R.string.status_draw_insufficient)
        GameStatus.DrawFiftyMoveRule -> stringResource(R.string.status_draw_fifty)
        GameStatus.DrawThreefoldRepetition -> stringResource(R.string.status_draw_repetition)
        is GameStatus.Check -> {
            val turnText = turnLabel(state)
            "$turnText · ${stringResource(R.string.status_check)}"
        }
        GameStatus.Playing -> turnLabel(state)
    }

    val isCheck = state.status is GameStatus.Check
    val isGameOver = state.status.isGameOver
    val accentColor = when {
        isCheck -> MaterialTheme.colorScheme.error
        isGameOver -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val moveLabel = when (state.moveHistory.size) {
        0 -> null
        1 -> stringResource(R.string.move_count_single)
        else -> stringResource(R.string.move_count_format, state.moveHistory.size)
    }

    Row(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .testTag("game_status_text"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCheck) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (moveLabel != null) {
            Text(
                text = moveLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlayerStrip(
    color: PieceColor,
    label: String,
    captured: List<PieceType>,
    advantage: Int,
    isActive: Boolean,
    isThinking: Boolean,
    isInCheck: Boolean
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    }
    val border = when {
        isInCheck -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
        isActive -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Piece color badge
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (color == PieceColor.WHITE) WhitePieceFill else BlackPieceFill)
                        .border(
                            width = 1.5.dp,
                            color = if (color == PieceColor.WHITE) {
                                Color(0xFF4A4035)
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (advantage > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+$advantage",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (captured.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-4).dp)
                        ) {
                            captured.take(10).forEach { type ->
                                ChessPieceIcon(
                                    piece = Piece(color.opposite(), type),
                                    modifier = Modifier.size(16.dp),
                                    showShadow = false
                                )
                            }
                            if (captured.size > 10) {
                                Text(
                                    text = " +${captured.size - 10}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isThinking,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BottomActionBar(
    canUndo: Boolean,
    moveCount: Int,
    showMovesButton: Boolean,
    onUndo: () -> Unit,
    onMoves: () -> Unit,
    onFlip: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionBarButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = stringResource(R.string.action_undo),
                contentDescription = stringResource(R.string.cd_undo_move),
                enabled = canUndo,
                onClick = onUndo,
                modifier = Modifier
                    .weight(1f)
                    .testTag("undo_button")
            )
            if (showMovesButton) {
                ActionBarButton(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    label = if (moveCount > 0) "$moveCount" else stringResource(R.string.action_moves),
                    contentDescription = stringResource(R.string.cd_open_moves),
                    enabled = true,
                    onClick = onMoves,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("moves_button")
                )
            }
            ActionBarButton(
                icon = Icons.Rounded.SwapVert,
                label = stringResource(R.string.action_flip),
                contentDescription = stringResource(R.string.cd_flip_board),
                enabled = true,
                onClick = onFlip,
                modifier = Modifier
                    .weight(1f)
                    .testTag("flip_button")
            )
            ActionBarButton(
                icon = Icons.Rounded.Add,
                label = stringResource(R.string.action_new_game),
                contentDescription = stringResource(R.string.cd_new_game),
                enabled = true,
                highlight = true,
                onClick = onNewGame,
                modifier = Modifier
                    .weight(1f)
                    .testTag("new_game_button")
            )
        }
    }
}

@Composable
private fun ActionBarButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val bgColor = if (highlight) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        highlight -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 54.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun playerLabel(color: PieceColor, state: ChessUiState): String {
    return if (state.mode == GameMode.VS_AI) {
        if (color == state.playerColor) {
            stringResource(R.string.player_you)
        } else {
            stringResource(R.string.player_computer)
        }
    } else {
        stringResource(if (color == PieceColor.WHITE) R.string.player_white else R.string.player_black)
    }
}

@Composable
private fun turnLabel(state: ChessUiState): String {
    return when {
        state.isAiThinking -> stringResource(R.string.status_thinking)
        state.mode == GameMode.VS_AI && state.position.turn == state.playerColor ->
            stringResource(R.string.status_your_turn)
        state.position.turn == PieceColor.WHITE -> stringResource(R.string.status_white_to_move)
        else -> stringResource(R.string.status_black_to_move)
    }
}

private fun capturedBy(color: PieceColor, state: ChessUiState): List<PieceType> {
    return if (color == PieceColor.WHITE) {
        state.materialSummary.capturedByWhite
    } else {
        state.materialSummary.capturedByBlack
    }
}

private fun materialAdvantageFor(color: PieceColor, state: ChessUiState): Int {
    val adv = state.materialSummary.whiteAdvantage
    return if (color == PieceColor.WHITE) adv.coerceAtLeast(0) else (-adv).coerceAtLeast(0)
}
