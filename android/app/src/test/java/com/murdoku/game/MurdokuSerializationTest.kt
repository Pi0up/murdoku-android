package com.murdoku.game

import com.murdoku.game.engine.Difficulty
import com.murdoku.game.engine.Furniture
import com.murdoku.game.engine.HintResultDto
import com.murdoku.game.engine.PuzzleDto
import com.murdoku.game.engine.ValidationResultDto
import com.murdoku.game.state.formatDuration
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MurdokuSerializationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesSamplePuzzlePayloadFromRust() {
        val sample = """
            {
              "seed": 12345,
              "difficulty": "easy",
              "size": 2,
              "title": "Test · #100",
              "intro": "Intro",
              "rooms": [
                {"id": 0, "name": "Salon", "article_in": "dans le Salon", "color_index": 0}
              ],
              "cells": [
                {"row": 0, "col": 0, "room_id": 0, "furniture": "chair"},
                {"row": 0, "col": 1, "room_id": 0, "furniture": "table"},
                {"row": 1, "col": 0, "room_id": 0, "furniture": "empty"},
                {"row": 1, "col": 1, "room_id": 0, "furniture": "carpet"}
              ],
              "people": [
                {"id": 0, "code": "A", "name": "Arthur", "role": "Majordome", "gender": "masculine", "is_victim": false, "color_hex": "#2B5B84"},
                {"id": 1, "code": "V", "name": "Victor", "role": "Victime", "gender": "masculine", "is_victim": true, "color_hex": "#A61C1C"}
              ],
              "clues": [
                {"id": 0, "kind": {"type": "in_room", "person": 0, "room_id": 0}, "text": "Arthur est dans le Salon.", "related_persons": [0], "related_rooms": [0]}
              ],
              "solution": [
                {"person_id": 0, "row": 0, "col": 0},
                {"person_id": 1, "row": 1, "col": 1}
              ],
              "murderer_id": 0,
              "victim_id": 1,
              "victim_room_id": 0,
              "deduction_tier": 1
            }
        """.trimIndent()

        val puzzle = json.decodeFromString<PuzzleDto>(sample)
        assertEquals(Difficulty.EASY, puzzle.difficulty)
        assertEquals(2, puzzle.size)
        assertFalse(puzzle.cellAt(0, 0).furniture.isBlocking)
        assertTrue(puzzle.cellAt(0, 1).furniture.isBlocking)
        assertEquals(Furniture.CARPET, puzzle.cellAt(1, 1).furniture)
    }

    @Test
    fun decodesHintAndValidation() {
        val hintJson = """{"kind":"deduction","message":"OK","target_person":0,"target_row":1,"target_col":2,"highlight_clue_id":0}"""
        val hint = json.decodeFromString<HintResultDto>(hintJson)
        assertEquals("deduction", hint.kind)
        assertEquals(2, hint.targetCol)

        val valJson = """{"is_complete":true,"is_valid":true,"is_solved":true,"conflicts":[],"wrong_cells":[],"murderer_id":0}"""
        val v = json.decodeFromString<ValidationResultDto>(valJson)
        assertTrue(v.isSolved)
        assertEquals(0, v.murdererId)
        assertEquals("02:05", formatDuration(125))
    }
}
