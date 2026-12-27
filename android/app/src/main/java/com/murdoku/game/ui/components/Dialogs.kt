package com.murdoku.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.murdoku.game.engine.Difficulty
import com.murdoku.game.engine.PuzzleDto
import com.murdoku.game.state.VictoryInfo
import com.murdoku.game.state.formatDuration
import com.murdoku.game.ui.theme.MurdokuColors

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MurdokuColors.CardSurface,
        title = {
            Text(
                text = "Règles de Murdoku",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RuleItem(
                    "1. Une personne par rangée et colonne",
                    "Chaque suspect ainsi que Victor (V, la victime) occupent chacun une rangée et une colonne uniques, comme au Sudoku.",
                )
                RuleItem(
                    "2. Respectez le mobilier",
                    "On peut se tenir sur une case vide, une chaise, un tapis, un lit, un canapé ou devant une fenêtre. Les cases hachurées (table, plante, bibliothèque, statue, cheminée) sont bloquantes.",
                )
                RuleItem(
                    "3. Prenez chaque indice au pied de la lettre",
                    "« À côté » et « au nord/sud/est/ouest d'un meuble » concernent toujours une case adjacente dans la même pièce. La solution est unique : aucune devinette n'est nécessaire.",
                )
                RuleItem(
                    "4. Démasquez le coupable",
                    "Une fois toutes les personnes placées, regardez la pièce où se trouve Victor : le seul suspect présent avec lui est le meurtrier.",
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Astuce : appuyez longuement sur une case libre pour la barrer rapidement (×).",
                    fontSize = 12.sp,
                    color = MurdokuColors.Brass,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MurdokuColors.Ink),
            ) {
                Text("Compris")
            }
        },
    )
}

@Composable
private fun RuleItem(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MurdokuColors.Crimson,
        )
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = MurdokuColors.Ink,
        )
    }
}

@Composable
fun AccuseDialog(
    puzzle: PuzzleDto,
    onAccuse: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val suspects = puzzle.people.filter { !it.isVictim }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MurdokuColors.CardSurface,
        title = {
            Text(
                text = "Qui est le coupable ?",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Désignez l'unique suspect qui se trouve seul avec Victor dans sa pièce.",
                    fontSize = 13.sp,
                    color = MurdokuColors.InkMuted,
                )
                Spacer(modifier = Modifier.height(4.dp))
                suspects.forEach { person ->
                    val color = parseHexColor(person.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MurdokuColors.Parchment)
                            .border(1.dp, MurdokuColors.GridLine, RoundedCornerShape(12.dp))
                            .clickable { onAccuse(person.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = person.code,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = person.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MurdokuColors.Ink,
                            )
                            Text(
                                text = person.role,
                                fontSize = 12.sp,
                                color = MurdokuColors.InkMuted,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = MurdokuColors.InkMuted)
            }
        },
        confirmButton = {},
    )
}

@Composable
fun VictoryDialog(
    puzzle: PuzzleDto,
    info: VictoryInfo,
    onNextCase: () -> Unit,
    onReturnHome: () -> Unit,
    onDismiss: () -> Unit,
) {
    val murderer = puzzle.people[info.actualMurdererId]
    val accused = puzzle.people[info.accusedPersonId]
    val victimRoom = puzzle.rooms[puzzle.victimRoomId]

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MurdokuColors.CardSurface,
        title = {
            Text(
                text = if (info.isVictory) "Affaire résolue !" else "Pas tout à fait…",
                style = MaterialTheme.typography.headlineSmall,
                color = if (info.isVictory) MurdokuColors.Forest else MurdokuColors.Crimson,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (info.isVictory) {
                    Text(
                        text = "Bravo ! ${murderer.name} (${murderer.role}) était bien seul(e) avec Victor ${victimRoom.articleIn}.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MurdokuColors.Ink,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MurdokuColors.ForestSoft)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatBadge("Temps", formatDuration(info.elapsedSeconds))
                        StatBadge("Indices", "${info.hintsUsed}")
                        StatBadge("Niveau", puzzle.difficulty.labelFr)
                    }
                } else {
                    val reason = when {
                        !info.gridComplete ->
                            "La grille n'est pas encore complète ou comporte une erreur de placement. Terminez-la avant d'accuser ${accused.name}."
                        else ->
                            "La grille est exacte, mais ${accused.name} n'est pas dans la même pièce que Victor. Vérifiez la pièce de la victime !"
                    }
                    Text(
                        text = reason,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MurdokuColors.Ink,
                    )
                }
            }
        },
        confirmButton = {
            if (info.isVictory) {
                Button(
                    onClick = onNextCase,
                    colors = ButtonDefaults.buttonColors(containerColor = MurdokuColors.Crimson),
                ) {
                    Text("Affaire suivante")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MurdokuColors.Ink),
                ) {
                    Text("Continuer l'enquête")
                }
            }
        },
        dismissButton = {
            if (info.isVictory) {
                OutlinedButton(onClick = onReturnHome) {
                    Text("Accueil", color = MurdokuColors.Ink)
                }
            }
        },
    )
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MurdokuColors.Ink)
        Text(label, fontSize = 11.sp, color = MurdokuColors.InkMuted)
    }
}

@Composable
fun CustomSeedDialog(
    initialDifficulty: Difficulty,
    onStart: (Difficulty, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var seedText by remember { mutableStateOf("") }
    var diff by remember { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MurdokuColors.CardSurface,
        title = {
            Text("Graine personnalisée", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Entrez un code numérique pour rejouer ou partager exactement la même enquête.",
                    fontSize = 13.sp,
                    color = MurdokuColors.InkMuted,
                )
                OutlinedTextField(
                    value = seedText,
                    onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) seedText = it },
                    label = { Text("Code d'affaire (ex. 202612)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Difficulty.entries.forEach { d ->
                        val selected = d == diff
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MurdokuColors.Ink else MurdokuColors.Parchment)
                                .border(
                                    1.dp,
                                    if (selected) MurdokuColors.Ink else MurdokuColors.GridLine,
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable { diff = d }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = d.labelFr.take(4),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MurdokuColors.Ink,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val seed = seedText.toLongOrNull() ?: 424242L
                    onStart(diff, seed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MurdokuColors.Crimson),
            ) {
                Text("Ouvrir le dossier")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = MurdokuColors.InkMuted)
            }
        },
    )
}
