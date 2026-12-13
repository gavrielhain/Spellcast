package com.spellcast.duel.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Spell
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saves from before Wind Blade (10) and Water Wave (11) were removed keep everything else. */
@RunWith(RobolectricTestRunner::class)
class SaveMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun removedSpellsLeaveTheLoadoutsAndCombosOfAnOldSave() = runBlocking {
        val repo = ProfileRepository(context)
        repo.clearForTest()
        // An old save: level 30 or so, Wind Blade and Water Wave in two loadouts and in the combo book.
        repo.writeRaw("xp", Progression.totalXpForLevel(30))
        repo.writeRaw("loadouts", "0,10,2,11,3,7,9|10,11|")
        repo.writeRaw("discovered_combos", "STEAM,TSUNAMI,ELECTRIC_STORM,FOREST_FIRE")
        repo.writeRaw("combo_counts", "STEAM:3,TSUNAMI:2,FOREST_FIRE:1")
        repo.writeRaw("spell_counts", "0:5,10:40,11:2")

        repo.migrate()
        val p = repo.profile.first()
        for (i in 0 until 2) {
            val l = p.loadout(i)
            assertEquals(Spell.LOADOUT_SIZE, l.size)
            assertEquals(l.size, l.distinct().size)
            assertTrue("loadout $i: $l", l.all { p.isUnlocked(it) })
            assertTrue(p.loadouts[i].none { it in Spell.REMOVED_IDS })
        }
        // The spells that were there stay, in their order; the two empty slots get other unlocked spells.
        assertEquals(listOf(Spell.FIREBALL, Spell.SHIELD, Spell.ICE, Spell.STONE_WALL, Spell.POISON_CLOUD), p.loadout(0).take(5))
        // A loadout that was never saved is still "the classic seven".
        assertTrue(p.loadouts.getOrNull(2).isNullOrEmpty())
        assertEquals(Spell.classic, p.loadout(2))

        assertEquals(setOf(Combo.STEAM, Combo.FOREST_FIRE), p.discoveredCombos)
        assertEquals(3, p.comboCounts[Combo.STEAM])
        assertFalse(p.spellCounts.keys.any { it in Spell.REMOVED_IDS })
        assertEquals(Spell.FIREBALL, p.favoriteSpell)

        // Running it again changes nothing.
        repo.migrate()
        assertEquals(p, repo.profile.first())
    }
}
