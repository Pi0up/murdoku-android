package com.murdoku.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.murdoku.game.engine.HintResultDto
import com.murdoku.game.engine.PuzzleDto
import com.murdoku.game.ui.theme.MurdokuColors
import kotlin.math.roundToInt

fun parseHexColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(MurdokuColors.Ink)

@Composable
fun CrimeSceneBoard(
    puzzle: PuzzleDto,
    placements: Map<Int, Pair<Int, Int>>,
    notes: Map<Pair<Int, Int>, Set<Int>>,
    manualCrosses: Set<Pair<Int, Int>>,
    autoCrossEnabled: Boolean,
    conflictCells: Set<Pair<Int, Int>>,
    activeHint: HintResultDto?,
    onCellTap: (Int, Int) -> Unit,
    onCellLongPress: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = puzzle.size
    val occupiedByCell = remember(placements) {
        placements.entries.associate { (pid, rc) -> rc to pid }
    }
    val occupiedRows = remember(placements) { placements.values.map { it.first }.toSet() }
    val occupiedCols = remember(placements) { placements.values.map { it.second }.toSet() }

    // Pick a top-left anchor cell for each room's label
    val roomLabelAnchor = remember(puzzle) {
        val anchors = mutableMapOf<Pair<Int, Int>, String>()
        for (room in puzzle.rooms) {
            val topCell = puzzle.cells
                .filter { it.roomId == room.id }
                .minWithOrNull(compareBy({ it.row }, { it.col }))
            if (topCell != null) {
                anchors[topCell.row to topCell.col] = room.name
            }
        }
        anchors
    }

    val hintCoord = remember(activeHint) {
        val r = activeHint?.targetRow
        val c = activeHint?.targetCol
        if (r != null && c != null) r to c else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MurdokuColors.CardSurface)
            .border(1.dp, MurdokuColors.GridLine, RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Compact Compass header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "PLAN DE LA SCÈNE · ${n}×${n}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MurdokuColors.InkMuted,
            )
            CompassPill()
        }

        Spacer(modifier = Modifier.height(6.dp))

        val headerWidth = 18.dp
        val colHeaderHeight = 16.dp

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gridAreaWidth = maxWidth - headerWidth
            val cellDp = gridAreaWidth / n
            val density = LocalDensity.current
            val gridPx = with(density) { gridAreaWidth.toPx() }
            val cellPx = gridPx / n

            Column {
                // Column labels A..H
                Row(modifier = Modifier.height(colHeaderHeight)) {
                    Spacer(modifier = Modifier.width(headerWidth))
                    for (c in 0 until n) {
                        Text(
                            text = ('A' + c).toString(),
                            modifier = Modifier.width(cellDp),
                            textAlign = TextAlign.Center,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (autoCrossEnabled && c in occupiedCols) {
                                MurdokuColors.InkMuted.copy(alpha = 0.4f)
                            } else {
                                MurdokuColors.InkMuted
                            },
                        )
                    }
                }

                Row {
                    // Row labels 1..N
                    Column(modifier = Modifier.width(headerWidth)) {
                        for (r in 0 until n) {
                            Box(
                                modifier = Modifier.height(cellDp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = (r + 1).toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (autoCrossEnabled && r in occupiedRows) {
                                        MurdokuColors.InkMuted.copy(alpha = 0.4f)
                                    } else {
                                        MurdokuColors.InkMuted
                                    },
                                )
                            }
                        }
                    }

                    // Main interactive grid
                    Box(
                        modifier = Modifier
                            .width(gridAreaWidth)
                            .aspectRatio(1f)
                            .pointerInput(puzzle, onCellTap, onCellLongPress) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val c = (offset.x / cellPx).toInt().coerceIn(0, n - 1)
                                        val r = (offset.y / cellPx).toInt().coerceIn(0, n - 1)
                                        onCellTap(r, c)
                                    },
                                    onLongPress = { offset ->
                                        val c = (offset.x / cellPx).toInt().coerceIn(0, n - 1)
                                        val r = (offset.y / cellPx).toInt().coerceIn(0, n - 1)
                                        onCellLongPress(r, c)
                                    },
                                )
                            },
                    ) {
                        // Layer 1: Background pastels, furniture, crosses, thin grid, thick room walls, highlights
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val thinW = 1.dp.toPx()
                            val wallW = 3.2.dp.toPx()

                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    val cell = puzzle.cellAt(r, c)
                                    val topLeft = Offset(c * cellPx, r * cellPx)
                                    val roomColor = MurdokuColors.RoomPastels[
                                        puzzle.rooms[cell.roomId].colorIndex % MurdokuColors.RoomPastels.size
                                    ]

                                    drawRect(
                                        color = roomColor,
                                        topLeft = topLeft,
                                        size = Size(cellPx, cellPx),
                                    )

                                    val isOccupied = (r to c) in occupiedByCell
                                    val isAutoCrossed = autoCrossEnabled && !isOccupied &&
                                        !cell.furniture.isBlocking &&
                                        (r in occupiedRows || c in occupiedCols)
                                    val isManualCrossed = (r to c) in manualCrosses

                                    if (isAutoCrossed) {
                                        drawRect(
                                            color = Color(0xFF1E2630).copy(alpha = 0.06f),
                                            topLeft = topLeft,
                                            size = Size(cellPx, cellPx),
                                        )
                                    }

                                    // Draw furniture (slightly dimmed when occupied)
                                    drawFurnitureGlyph(
                                        furniture = cell.furniture,
                                        topLeft = topLeft,
                                        cellSize = cellPx,
                                        alpha = if (isOccupied) 0.30f else if (isAutoCrossed) 0.55f else 0.92f,
                                    )

                                    // Conflict wash
                                    if ((r to c) in conflictCells) {
                                        drawRect(
                                            color = MurdokuColors.Crimson.copy(alpha = 0.24f),
                                            topLeft = topLeft,
                                            size = Size(cellPx, cellPx),
                                        )
                                    }

                                    // Cross overlay (manual strong X or auto faint dot/X)
                                    if (isManualCrossed && !isOccupied) {
                                        val m = cellPx * 0.27f
                                        drawLine(
                                            color = MurdokuColors.InkMuted.copy(alpha = 0.72f),
                                            start = Offset(topLeft.x + m, topLeft.y + m),
                                            end = Offset(topLeft.x + cellPx - m, topLeft.y + cellPx - m),
                                            strokeWidth = 1.8.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            color = MurdokuColors.InkMuted.copy(alpha = 0.72f),
                                            start = Offset(topLeft.x + cellPx - m, topLeft.y + m),
                                            end = Offset(topLeft.x + m, topLeft.y + cellPx - m),
                                            strokeWidth = 1.8.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    } else if (isAutoCrossed) {
                                        drawCircle(
                                            color = MurdokuColors.InkMuted.copy(alpha = 0.32f),
                                            radius = cellPx * 0.055f,
                                            center = Offset(topLeft.x + cellPx / 2f, topLeft.y + cellPx / 2f),
                                        )
                                    }

                                    // Hint highlight border
                                    if (hintCoord == (r to c)) {
                                        val hintColor = if (activeHint?.kind == "error") {
                                            MurdokuColors.Crimson
                                        } else {
                                            MurdokuColors.Brass
                                        }
                                        drawRect(
                                            color = hintColor.copy(alpha = 0.18f),
                                            topLeft = topLeft,
                                            size = Size(cellPx, cellPx),
                                        )
                                        drawRect(
                                            color = hintColor,
                                            topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                                            size = Size(cellPx - 4f, cellPx - 4f),
                                            style = Stroke(width = 2.6.dp.toPx()),
                                        )
                                    }
                                }
                            }

                            // Thin internal grid lines
                            for (i in 1 until n) {
                                drawLine(
                                    color = MurdokuColors.GridLine,
                                    start = Offset(i * cellPx, 0f),
                                    end = Offset(i * cellPx, gridPx),
                                    strokeWidth = thinW,
                                )
                                drawLine(
                                    color = MurdokuColors.GridLine,
                                    start = Offset(0f, i * cellPx),
                                    end = Offset(gridPx, i * cellPx),
                                    strokeWidth = thinW,
                                )
                            }

                            // Thick architectural walls between distinct rooms
                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    val rid = puzzle.cellAt(r, c).roomId
                                    val x = c * cellPx
                                    val y = r * cellPx
                                    if (c + 1 < n && puzzle.cellAt(r, c + 1).roomId != rid) {
                                        drawLine(
                                            color = MurdokuColors.WallInk,
                                            start = Offset(x + cellPx, y),
                                            end = Offset(x + cellPx, y + cellPx),
                                            strokeWidth = wallW,
                                            cap = StrokeCap.Square,
                                        )
                                    }
                                    if (r + 1 < n && puzzle.cellAt(r + 1, c).roomId != rid) {
                                        drawLine(
                                            color = MurdokuColors.WallInk,
                                            start = Offset(x, y + cellPx),
                                            end = Offset(x + cellPx, y + cellPx),
                                            strokeWidth = wallW,
                                            cap = StrokeCap.Square,
                                        )
                                    }
                                }
                            }

                            // Outer perimeter wall
                            drawRect(
                                color = MurdokuColors.WallInk,
                                topLeft = Offset.Zero,
                                size = Size(gridPx, gridPx),
                                style = Stroke(width = wallW),
                            )
                        }

                        // Layer 2: Room labels (subtle badge in top-left corner of each room)
                        roomLabelAnchor.forEach { (coord, roomName) ->
                            val (r, c) = coord
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (c * cellPx + 4f).roundToInt(),
                                            (r * cellPx + 2f).roundToInt(),
                                        )
                                    }
                                    .padding(end = 2.dp),
                            ) {
                                Text(
                                    text = roomName.take(10),
                                    fontSize = if (n >= 7) 7.sp else 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    color = MurdokuColors.Ink.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }

                        // Layer 3: Candidate notes
                        notes.forEach { (coord, pids) ->
                            if (coord in occupiedByCell || pids.isEmpty()) return@forEach
                            val (r, c) = coord
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (c * cellPx).roundToInt(),
                                            (r * cellPx).roundToInt(),
                                        )
                                    }
                                    .size(cellDp)
                                    .padding(3.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                val text = pids.sorted().joinToString("") { puzzle.people[it].code }
                                Text(
                                    text = text,
                                    fontSize = if (n >= 7) 8.sp else 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MurdokuColors.Ink,
                                    lineHeight = 9.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Layer 4: Placed suspects & Victim tokens
                        occupiedByCell.forEach { (coord, pid) ->
                            val (r, c) = coord
                            val person = puzzle.people[pid]
                            val tokenColor = parseHexColor(person.colorHex)
                            val isConflict = coord in conflictCells
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (c * cellPx).roundToInt(),
                                            (r * cellPx).roundToInt(),
                                        )
                                    }
                                    .size(cellDp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val badgeSize = (cellDp * 0.68f).coerceAtLeast(22.dp)
                                Box(
                                    modifier = Modifier
                                        .size(badgeSize)
                                        .clip(CircleShape)
                                        .background(tokenColor)
                                        .border(
                                            width = if (person.isVictim || isConflict) 2.2.dp else 1.5.dp,
                                            color = if (isConflict) Color(0xFFFFD1D1) else Color.White,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = person.code,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (n >= 8) 12.sp else 14.sp,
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

@Composable
private fun CompassPill() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MurdokuColors.Parchment)
            .border(1.dp, MurdokuColors.GridLine, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("↑N", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MurdokuColors.Crimson)
        Text("↓S", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MurdokuColors.InkMuted)
        Text("←O", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MurdokuColors.InkMuted)
        Text("→E", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MurdokuColors.InkMuted)
    }
}
