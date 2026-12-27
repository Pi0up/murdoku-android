package com.murdoku.game.engine

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object MurdokuNative {
    init {
        System.loadLibrary("murdoku_jni")
    }

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @JvmStatic
    external fun engineVersion(): String

    @JvmStatic
    external fun generatePuzzle(difficulty: Int, seed: Long): String

    @JvmStatic
    external fun getHint(puzzleJson: String, placementsJson: String): String

    @JvmStatic
    external fun validateState(puzzleJson: String, placementsJson: String): String

    fun safeEngineVersion(): String = runCatching { engineVersion() }
        .getOrDefault("Moteur Rust indisponible")

    fun loadPuzzle(difficulty: Difficulty, seed: Long): Pair<PuzzleDto, String> {
        val raw = generatePuzzle(difficulty.code, seed)
        checkForError(raw)
        return json.decodeFromString<PuzzleDto>(raw) to raw
    }

    fun computeHint(puzzleJson: String, placements: List<PlacementDto>): HintResultDto {
        val plJson = json.encodeToString(placements)
        val raw = getHint(puzzleJson, plJson)
        checkForError(raw)
        return json.decodeFromString(raw)
    }

    fun validate(puzzleJson: String, placements: List<PlacementDto>): ValidationResultDto {
        val plJson = json.encodeToString(placements)
        val raw = validateState(puzzleJson, plJson)
        checkForError(raw)
        return json.decodeFromString(raw)
    }

    private fun checkForError(raw: String) {
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
        val err = obj["error"]?.jsonPrimitive?.content
        if (!err.isNullOrBlank()) {
            throw IllegalStateException(err)
        }
    }
}
