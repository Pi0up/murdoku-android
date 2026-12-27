package com.murdoku.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PersonPinCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.murdoku.game.state.GameUiState
import com.murdoku.game.state.ToolMode
import com.murdoku.game.state.formatDuration
import com.murdoku.game.ui.components.AccuseDialog
import com.murdoku.game.ui.components.CrimeSceneBoard
import com.murdoku.game.ui.components.VictoryDialog
import com.murdoku.game.ui.components.parseHexColor
import com.murdoku.game.ui.theme.MurdokuColors

@Composable
fun GameScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onHint: () -> Unit,
    onDismissHint: () -> Unit,
    onToggleAutoCross: () -> Unit,
    onSelectPerson: (Int) -> Unit,
    onSelectMode: (ToolMode) -> Unit,
    onCellTap: (Int, Int) -> Unit,
    onCellLongPress: (Int, Int) -> Unit,
    onToggleClue: (Int) -> Unit,
    onAccuse: (Int) -> Unit,
    onNextCase: () -> Unit,
    onDismissVictory: () -> Unit,
) {
    var showAccuseDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MurdokuColors.Parchment)
            .safeDrawingPadding(),
    ) {
        // Top Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Retour",
                    tint = MurdokuColors.Ink,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.puzzle?.title ?: "Chargement…",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MurdokuColors.Ink,
                )
                val diffLabel = state.puzzle?.difficulty?.labelFr ?: ""
                val seedLabel = state.puzzle?.seed?.let { " · #$it" } ?: ""
                Text(
                    text = "$diffLabel$seedLabel · ${formatDuration(state.elapsedSeconds)}",
                    fontSize = 11.sp,
                    color = MurdokuColors.InkMuted,
                )
            }
            IconButton(onClick = onToggleAutoCross) {
                Icon(
                    imageVector = Icons.Outlined.GridOff,
                    contentDescription = "Auto-barrage",
                    tint = if (state.autoCrossEnabled) MurdokuColors.Brass else MurdokuColors.InkMuted.copy(alpha = 0.45f),
                )
            }
            IconButton(onClick = onUndo, enabled = state.undoStack.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Undo,
                    contentDescription = "Annuler",
                    tint = if (state.undoStack.isNotEmpty()) MurdokuColors.Ink else MurdokuColors.InkMuted.copy(alpha = 0.35f),
                )
            }
            IconButton(onClick = onHint, enabled = state.puzzle != null) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = "Indice",
                    tint = MurdokuColors.Brass,
                )
            }
            IconButton(onClick = onReset, enabled = state.puzzle != null) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Réinitialiser",
                    tint = MurdokuColors.Ink,
                )
            }
        }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(color = MurdokuColors.Crimson)
                    Text(
                        text = "Le moteur Rust génère une enquête à solution unique…",
                        fontSize = 14.sp,
                        color = MurdokuColors.InkMuted,
                    )
                }
            }
            return@Column
        }

        val puzzle = state.puzzle ?: return@Column

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Brief intro
            Text(
                text = puzzle.intro,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MurdokuColors.InkMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // Interactive Crime Scene Board
            CrimeSceneBoard(
                puzzle = puzzle,
                placements = state.placements,
                notes = state.notes,
                manualCrosses = state.manualCrosses,
                autoCrossEnabled = state.autoCrossEnabled,
                conflictCells = state.conflictCells,
                activeHint = state.activeHint,
                onCellTap = onCellTap,
                onCellLongPress = onCellLongPress,
            )

            // Active conflict banner
            if (state.conflictMessages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MurdokuColors.CrimsonSoft)
                        .border(1.dp, MurdokuColors.Crimson.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Conflit : ${state.conflictMessages.first()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MurdokuColors.Crimson,
                    )
                }
            }

            // Active hint banner
            state.activeHint?.let { hint ->
                val isError = hint.kind == "error"
                val bg = if (isError) MurdokuColors.CrimsonSoft else MurdokuColors.BrassSoft
                val fg = if (isError) MurdokuColors.Crimson else MurdokuColors.Brass
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(1.dp, fg.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable { onDismissHint() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = hint.message,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MurdokuColors.Ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Tool Mode Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModeButton(
                    mode = ToolMode.PLACE,
                    selected = state.toolMode == ToolMode.PLACE,
                    icon = Icons.Outlined.PersonPinCircle,
                    onClick = { onSelectMode(ToolMode.PLACE) },
                    modifier = Modifier.weight(1f),
                )
                ModeButton(
                    mode = ToolMode.NOTE,
                    selected = state.toolMode == ToolMode.NOTE,
                    icon = Icons.Outlined.Edit,
                    onClick = { onSelectMode(ToolMode.NOTE) },
                    modifier = Modifier.weight(1f),
                )
                ModeButton(
                    mode = ToolMode.CROSS,
                    selected = state.toolMode == ToolMode.CROSS,
                    icon = Icons.Outlined.Close,
                    onClick = { onSelectMode(ToolMode.CROSS) },
                    modifier = Modifier.weight(1f),
                )
                ModeButton(
                    mode = ToolMode.ERASE,
                    selected = state.toolMode == ToolMode.ERASE,
                    icon = Icons.Outlined.Backspace,
                    onClick = { onSelectMode(ToolMode.ERASE) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Horizontal Suspect & Victim Palette
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                puzzle.people.forEach { person ->
                    val isSelected = state.selectedPersonId == person.id &&
                        (state.toolMode == ToolMode.PLACE || state.toolMode == ToolMode.NOTE)
                    val isPlaced = state.placements.containsKey(person.id)
                    val tokenColor = parseHexColor(person.colorHex)

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (isSelected) tokenColor.copy(alpha = 0.16f) else MurdokuColors.CardSurface
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) tokenColor else MurdokuColors.GridLine,
                                shape = RoundedCornerShape(24.dp),
                            )
                            .clickable { onSelectPerson(person.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(tokenColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = person.code,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = person.name,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPlaced) MurdokuColors.InkMuted else MurdokuColors.Ink,
                        )
                        if (isPlaced) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Placé",
                                tint = MurdokuColors.Forest,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Clues Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "INDICES DE L'ENQUÊTE (${puzzle.clues.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = MurdokuColors.InkMuted,
                )
                Text(
                    text = "${state.placements.size}/${puzzle.size} placés",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.placements.size == puzzle.size) MurdokuColors.Forest else MurdokuColors.InkMuted,
                )
            }

            // Clues List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                puzzle.clues.forEach { clue ->
                    val checked = clue.id in state.checkedClueIds
                    val highlighted = state.activeHint?.highlightClueId == clue.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    highlighted -> MurdokuColors.BrassSoft
                                    checked -> MurdokuColors.ParchmentDeep.copy(alpha = 0.65f)
                                    else -> MurdokuColors.CardSurface
                                }
                            )
                            .border(
                                width = if (highlighted) 1.5.dp else 1.dp,
                                color = if (highlighted) MurdokuColors.Brass else MurdokuColors.GridLine,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onToggleClue(clue.id) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (checked) MurdokuColors.Forest else MurdokuColors.ParchmentDeep
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                            } else {
                                Text(
                                    text = "${clue.id + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MurdokuColors.InkMuted,
                                )
                            }
                        }
                        Text(
                            text = clue.text,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = if (checked) MurdokuColors.InkMuted else MurdokuColors.Ink,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Room Legend Compact
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Bottom CTA Bar: Accuse the Murderer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MurdokuColors.CardSurface)
                .border(width = 1.dp, color = MurdokuColors.GridLine)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val ready = state.placements.size == puzzle.size && state.conflictCells.isEmpty()
            Button(
                onClick = { showAccuseDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (ready) MurdokuColors.Crimson else MurdokuColors.Ink,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Gavel,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (ready) "Désigner le coupable" else "Accuser un suspect (${state.placements.size}/${puzzle.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 3.dp),
                )
            }
        }
    }

    val puzzle = state.puzzle
    if (showAccuseDialog && puzzle != null) {
        AccuseDialog(
            puzzle = puzzle,
            onAccuse = { pid ->
                showAccuseDialog = false
                onAccuse(pid)
            },
            onDismiss = { showAccuseDialog = false },
        )
    }

    val victory = state.victoryInfo
    if (victory != null && puzzle != null) {
        VictoryDialog(
            puzzle = puzzle,
            info = victory,
            onNextCase = onNextCase,
            onReturnHome = onBack,
            onDismiss = onDismissVictory,
        )
    }
}

@Composable
private fun ModeButton(
    mode: ToolMode,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MurdokuColors.Ink else MurdokuColors.CardSurface)
            .border(
                width = 1.dp,
                color = if (selected) MurdokuColors.Ink else MurdokuColors.GridLine,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = mode.labelFr,
            tint = if (selected) Color.White else MurdokuColors.InkMuted,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = mode.labelFr,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MurdokuColors.Ink,
            maxLines = 1,
        )
    }
}
