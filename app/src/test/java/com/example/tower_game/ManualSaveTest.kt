package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class ManualSaveTest {
    @Test fun allMapsAndModesHaveIndependentManualAndAutomaticSaves() {
        val keys = mutableSetOf<String>()
        for (field in Field.entries) for (mode in Difficulty.entries) {
            assertTrue(keys.add(mode.saveKey(field)))
            assertTrue(keys.add(ManualSave.key(field, mode)))
            val game = Battle(field, mode)
            val snapshot = ManualSave.capture(game)
            assertFalse(snapshot.fighting)
            val copy = ManualSave.read(snapshot.encoded, field, mode)!!
            assertArrayEquals(game.save(), copy.restore().save())
        }
        assertEquals(72, keys.size)
    }

    @Test fun midWaveSnapshotSurvivesReplayingAndRestarting() {
        val game = Battle()
        game.build(1, Tower.ARCHER)
        game.upgrade(1)
        game.start()
        repeat(230) { game.tick(1f / 60) }
        assertTrue(game.enemies.isNotEmpty())
        val original = game.save()
        val manual = ManualSave.capture(game)
        assertTrue(manual.fighting)
        val storage = mutableMapOf(ManualSave.key(game.field, game.difficulty) to manual.encoded)
        val restored = manual.restore()
        repeat(140) {
            game.tick(1f / 60)
            restored.tick(1f / 60)
        }
        assertArrayEquals(game.save(), restored.save())
        assertFalse(original.contentEquals(restored.save()))
        val restart = Battle(game.field, game.difficulty)
        storage[game.difficulty.saveKey(game.field)] = java.util.Base64.getEncoder().encodeToString(restart.save())
        val reloaded = ManualSave.read(storage[ManualSave.key(game.field, game.difficulty)], game.field, game.difficulty)!!
        assertArrayEquals(original, reloaded.restore().save())
        assertArrayEquals(original, manual.restore().save())
    }

    @Test fun missingInvalidOrWrongCampaignDoesNotLoad() {
        val data = ManualSave.capture(Battle()).encoded
        assertNull(ManualSave.read(null, Field.VALLEY, Difficulty.NORMAL))
        assertNull(ManualSave.read("???", Field.VALLEY, Difficulty.NORMAL))
        assertNull(ManualSave.read(data.take(24), Field.VALLEY, Difficulty.NORMAL))
        assertNull(ManualSave.read(data, Field.VALLEY, Difficulty.HARD))
        assertNull(ManualSave.read(data, Field.FORK, Difficulty.NORMAL))
    }
}
