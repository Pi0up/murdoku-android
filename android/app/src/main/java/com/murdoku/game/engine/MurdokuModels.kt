package com.murdoku.game.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(
    val code: Int,
    val labelFr: String,
    val gridSize: Int,
    val suspectCount: Int,
    val roomCount: Int,
    val subtitleFr: String,
    val rulesBadgeFr: String,
) {
    @SerialName("easy")
    EASY(
        code = 0,
        labelFr = "Facile",
        gridSize = 5,
        suspectCount = 4,
        roomCount = 4,
        subtitleFr = "Grille 5×5 · 4 suspects + Victor · 4 pièces",
        rulesBadgeFr = "Logique directe, repères clairs"
    ),

    @SerialName("medium")
    MEDIUM(
        code = 1,
        labelFr = "Moyen",
        gridSize = 6,
        suspectCount = 5,
        roomCount = 5,
        subtitleFr = "Grille 6×6 · 5 suspects + Victor · 5 pièces",
        rulesBadgeFr = "Indices négatifs & relations"
    ),

    @SerialName("hard")
    HARD(
        code = 2,
        labelFr = "Difficile",
        gridSize = 7,
        suspectCount = 6,
        roomCount = 6,
        subtitleFr = "Grille 7×7 · 6 suspects + Victor · 6 pièces",
        rulesBadgeFr = "Victime cachée, chaînes logiques"
    ),

    @SerialName("expert")
    EXPERT(
        code = 3,
        labelFr = "Expert",
        gridSize = 8,
        suspectCount = 7,
        roomCount = 7,
        subtitleFr = "Grille 8×8 · 7 suspects + Victor · 7 pièces",
        rulesBadgeFr = "Ensemble minimal, déduction avancée"
    );

    companion object {
        fun fromCode(code: Int): Difficulty = entries.firstOrNull { it.code == code } ?: EASY
    }
}

@Serializable
enum class Furniture(val isBlocking: Boolean, val labelFr: String) {
    @SerialName("empty")
    EMPTY(false, "Vide"),

    @SerialName("chair")
    CHAIR(false, "Chaise"),

    @SerialName("carpet")
    CARPET(false, "Tapis"),

    @SerialName("bed")
    BED(false, "Lit"),

    @SerialName("sofa")
    SOFA(false, "Canapé"),

    @SerialName("window")
    WINDOW(false, "Fenêtre"),

    @SerialName("table")
    TABLE(true, "Table"),

    @SerialName("plant")
    PLANT(true, "Plante"),

    @SerialName("bookshelf")
    BOOKSHELF(true, "Bibliothèque"),

    @SerialName("statue")
    STATUE(true, "Statue"),

    @SerialName("fireplace")
    FIREPLACE(true, "Cheminée");
}

@Serializable
enum class Gender {
    @SerialName("masculine")
    MASCULINE,

    @SerialName("feminine")
    FEMININE,
}

@Serializable
data class PersonDto(
    val id: Int,
    val code: String,
    val name: String,
    val role: String,
    val gender: Gender,
    @SerialName("is_victim") val isVictim: Boolean,
    @SerialName("color_hex") val colorHex: String,
)

@Serializable
data class RoomDto(
    val id: Int,
    val name: String,
    @SerialName("article_in") val articleIn: String,
    @SerialName("color_index") val colorIndex: Int,
)

@Serializable
data class CellDto(
    val row: Int,
    val col: Int,
    @SerialName("room_id") val roomId: Int,
    val furniture: Furniture,
)

@Serializable
data class ClueDto(
    val id: Int,
    val text: String,
    @SerialName("related_persons") val relatedPersons: List<Int> = emptyList(),
    @SerialName("related_rooms") val relatedRooms: List<Int> = emptyList(),
)

@Serializable
data class PlacementDto(
    @SerialName("person_id") val personId: Int,
    val row: Int,
    val col: Int,
)

@Serializable
data class PuzzleDto(
    val seed: Long,
    val difficulty: Difficulty,
    val size: Int,
    val title: String,
    val intro: String,
    val rooms: List<RoomDto>,
    val cells: List<CellDto>,
    val people: List<PersonDto>,
    val clues: List<ClueDto>,
    val solution: List<PlacementDto>,
    @SerialName("murderer_id") val murdererId: Int,
    @SerialName("victim_id") val victimId: Int,
    @SerialName("victim_room_id") val victimRoomId: Int,
    @SerialName("deduction_tier") val deductionTier: Int,
) {
    fun cellAt(row: Int, col: Int): CellDto = cells[row * size + col]
}

@Serializable
data class HintResultDto(
    val kind: String,
    val message: String,
    @SerialName("target_person") val targetPerson: Int? = null,
    @SerialName("target_row") val targetRow: Int? = null,
    @SerialName("target_col") val targetCol: Int? = null,
    @SerialName("highlight_clue_id") val highlightClueId: Int? = null,
)

@Serializable
data class ValidationResultDto(
    @SerialName("is_complete") val isComplete: Boolean,
    @SerialName("is_valid") val isValid: Boolean,
    @SerialName("is_solved") val isSolved: Boolean,
    val conflicts: List<String> = emptyList(),
    @SerialName("wrong_cells") val wrongCells: List<List<Int>> = emptyList(),
    @SerialName("murderer_id") val murdererId: Int? = null,
)
