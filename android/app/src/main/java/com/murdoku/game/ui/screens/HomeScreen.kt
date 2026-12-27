package com.murdoku.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.murdoku.game.data.DifficultyStats
import com.murdoku.game.engine.Difficulty
import com.murdoku.game.state.GameUiState
import com.murdoku.game.state.formatDuration
import com.murdoku.game.ui.components.CustomSeedDialog
import com.murdoku.game.ui.components.RulesDialog
import com.murdoku.game.ui.theme.MurdokuColors

@Composable
fun HomeScreen(
    state: GameUiState,
    onSelectDailyDifficulty: (Difficulty) -> Unit,
    onStartDaily: (Difficulty) -> Unit,
    onStartNew: (Difficulty) -> Unit,
    onStartCustomSeed: (Difficulty, Long) -> Unit,
) {
    var showRules by remember { mutableStateOf(false) }
    var showSeedDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MurdokuColors.Parchment)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "DOSSIERS DE LOGIQUE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.4.sp,
                color = MurdokuColors.Crimson,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "MURDOKU",
                style = MaterialTheme.typography.displaySmall,
                letterSpacing = 5.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MurdokuColors.ParchmentDeep)
                    .border(1.dp, MurdokuColors.GridLine, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Moteur Rust · Solution unique garantie",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MurdokuColors.InkMuted,
                )
            }
        }

        // Daily Case Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MurdokuColors.Ink)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "ENQUÊTE DU JOUR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = Color(0xFFFBBF24),
                )
            }
            Text(
                text = "Un dossier inédit chaque jour, identique pour tous les détectives.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Color(0xFFE5DFD3),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Difficulty.entries.forEach { d ->
                    val selected = d == state.selectedHomeDifficulty
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) Color(0xFFF6F1E5) else Color(0xFF2E3845)
                            )
                            .clickable { onSelectDailyDifficulty(d) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = d.labelFr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MurdokuColors.Ink else Color(0xFFD2CCC0),
                        )
                    }
                }
            }
            Button(
                onClick = { onStartDaily(state.selectedHomeDifficulty) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MurdokuColors.Crimson),
            ) {
                Text(
                    text = "Ouvrir l'enquête (${state.selectedHomeDifficulty.labelFr})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        // Difficulty selection cards
        Text(
            text = "CHOISIR UN NIVEAU",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
            color = MurdokuColors.InkMuted,
            modifier = Modifier.padding(top = 4.dp),
        )

        Difficulty.entries.forEach { difficulty ->
            val stats = state.statsByDifficulty[difficulty] ?: DifficultyStats()
            DifficultyCard(
                difficulty = difficulty,
                stats = stats,
                onClick = { onStartNew(difficulty) },
            )
        }

        // Secondary actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { showSeedDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tag,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MurdokuColors.Ink,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Code graine", color = MurdokuColors.Ink, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = { showRules = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MurdokuColors.Ink,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Règles", color = MurdokuColors.Ink, fontSize = 13.sp)
            }
        }

        // Engine footer
        if (state.engineVersion.isNotBlank()) {
            Text(
                text = state.engineVersion,
                fontSize = 10.sp,
                color = MurdokuColors.InkMuted.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp, bottom = 8.dp),
            )
        }
    }

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }
    if (showSeedDialog) {
        CustomSeedDialog(
            initialDifficulty = state.selectedHomeDifficulty,
            onStart = { d, seed ->
                showSeedDialog = false
                onStartCustomSeed(d, seed)
            },
            onDismiss = { showSeedDialog = false },
        )
    }
}

@Composable
private fun DifficultyCard(
    difficulty: Difficulty,
    stats: DifficultyStats,
    onClick: () -> Unit,
) {
    val accent = when (difficulty) {
        Difficulty.EASY -> MurdokuColors.Forest
        Difficulty.MEDIUM -> Color(0xFF2B5B84)
        Difficulty.HARD -> MurdokuColors.Brass
        Difficulty.EXPERT -> MurdokuColors.Crimson
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MurdokuColors.CardSurface)
            .border(1.dp, MurdokuColors.GridLine, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${difficulty.gridSize}×${difficulty.gridSize}",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = accent,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = difficulty.labelFr,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Serif,
                    color = MurdokuColors.Ink,
                )
                Text(
                    text = difficulty.rulesBadgeFr,
                    fontSize = 10.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            Text(
                text = difficulty.subtitleFr,
                fontSize = 12.sp,
                color = MurdokuColors.InkMuted,
            )
            if (stats.solvedCount > 0) {
                val best = stats.bestTimeSeconds?.let { " · Record ${formatDuration(it)}" } ?: ""
                Text(
                    text = "${stats.solvedCount} résolue(s)$best",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MurdokuColors.Forest,
                )
            }
        }
    }
}
