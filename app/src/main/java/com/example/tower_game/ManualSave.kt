package com.example.tower_game

import java.util.Base64

// Keep a snapshot, never a reference to the running battle. Each load makes
// a fresh battle so advancing or restarting it can't change the manual save.
internal class ManualSave private constructor(val encoded: String, battle: Battle) {
    val wave = battle.wave
    val coins = battle.coins
    val lives = battle.lives
    val fighting = battle.phase == Phase.FIGHT

    fun restore() = decode(encoded)

    companion object {
        fun key(field: Field, mode: Difficulty) = "manual." + mode.saveKey(field)

        fun capture(battle: Battle): ManualSave {
            require(!battle.ended)
            return ManualSave(Base64.getEncoder().encodeToString(battle.save()), battle)
        }

        private fun decode(encoded: String) = Battle.load(Base64.getDecoder().decode(encoded))

        fun read(encoded: String?, field: Field, mode: Difficulty): ManualSave? {
            if (encoded == null) return null
            val battle = runCatching { decode(encoded) }.getOrNull() ?: return null
            if (battle.ended || battle.field != field || battle.difficulty != mode) return null
            return ManualSave(encoded, battle)
        }
    }
}
