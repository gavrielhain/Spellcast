package com.spellcast.duel.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.ColorEffect
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Spell
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Balances of any size, older saves with small ones, and content opened ahead of the journey. */
@RunWith(RobolectricTestRunner::class)
class BalancesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repo = ProfileRepository(context)
    private suspend fun p() = repo.profile.first()

    @Test
    fun addingNeverOverflowsOrGoesBelowZero() {
        assertEquals(5L, Amounts.add(2, 3))
        assertEquals(0L, Amounts.add(2, -3))
        assertEquals(Long.MAX_VALUE, Amounts.add(Long.MAX_VALUE, 1))
        assertEquals(Long.MAX_VALUE, Amounts.add(Long.MAX_VALUE, Long.MAX_VALUE))
        assertEquals(0L, Amounts.add(0, Long.MIN_VALUE))
    }

    @Test
    fun anOlderSaveWithSmallNumbersKeepsThem() = runBlocking {
        repo.clearForTest()
        repo.writeRaw("save_version", 5)
        repo.writeRaw("xp", 12_345)
        repo.writeRaw("magic_points", 678)
        repo.writeRaw("gold_coins", 90)
        // Read before the update too (the first frame may come first).
        assertEquals(listOf(12_345L, 678L, 90L), p().let { listOf(it.xp, it.magicPoints, it.goldCoins) })
        val old = repo.exportSave()
        repo.migrate()
        assertEquals(listOf(12_345L, 678L, 90L), p().let { listOf(it.xp, it.magicPoints, it.goldCoins) })
        repo.addCoins(10)
        repo.addXp(5)
        assertEquals(listOf(12_350L, 683L, 100L), p().let { listOf(it.xp, it.magicPoints, it.goldCoins) })
        // A file kept by the older version still loads.
        assertTrue(repo.importSave(old))
        assertEquals(listOf(12_345L, 678L, 90L), p().let { listOf(it.xp, it.magicPoints, it.goldCoins) })
    }

    @Test
    fun hugeBalancesStayHugeThroughEverything() = runBlocking {
        repo.clearForTest()
        repo.migrate()
        repo.setStats(xp = Long.MAX_VALUE, magicPoints = Long.MAX_VALUE - 3, goldCoins = Long.MAX_VALUE)
        assertEquals(Long.MAX_VALUE, repo.addCoins(500))
        repo.addXp(1_000)
        var p = p()
        assertEquals(Long.MAX_VALUE, p.xp); assertEquals(Long.MAX_VALUE, p.magicPoints)
        assertEquals(Progression.MAX_LEVEL, p.level)
        assertEquals(1f, Progression.levelProgress(p.xp))
        assertEquals(ProfileRepository.BuyResult.BOUGHT, repo.buyUpgrade(Spell.FIREBALL))
        assertEquals(Long.MAX_VALUE - 100, p().magicPoints)
        assertTrue(repo.resetUpgrades())
        assertEquals(Long.MAX_VALUE, p().magicPoints)
        val file = repo.exportSave()
        repo.clearForTest()
        assertTrue(repo.importSave(file))
        p = p()
        assertEquals(Long.MAX_VALUE, p.goldCoins); assertEquals(Long.MAX_VALUE, p.xp)
    }

    private suspend fun open(vararg keys: String) = repo.writeRaw("opened", keys.joinToString(","))

    @Test
    fun aBossOpenedAheadCanBeBeatenWithoutSkippingTheJourney() = runBlocking {
        repo.clearForTest(); repo.migrate()
        val b = Boss.campaign[8]
        open(Opened.boss(b))
        assertTrue(p().bossUnlocked(b)); assertFalse(p().bossUnlocked(Boss.campaign[7])); assertFalse(p().bossUnlocked(Boss.campaign[9]))
        assertTrue(p().chapterUnlocked(b.chapter))
        val rec = repo.recordBossFight(b, won = true, stars = 2)
        assertTrue(rec.firstClear)
        assertEquals(0, p().campaignProgress)
        assertTrue(p().bossDefeated(b)); assertEquals(2, p().stars(b)); assertEquals(1, p().bossesBeaten)
        // The one after it opens, and beating it again is not a first time.
        assertTrue(p().bossUnlocked(Boss.campaign[9]))
        assertFalse(repo.recordBossFight(b, won = true, stars = 3).firstClear)
        // The journey goes on in order, and passes over the one already beaten.
        for (i in 0..7) assertTrue(repo.recordBossFight(Boss.campaign[i], won = true, stars = 1).firstClear)
        assertEquals(9, p().campaignProgress)
    }

    @Test
    fun aWholeChapterAndItsFinal() = runBlocking {
        repo.clearForTest(); repo.migrate()
        val c = Chapter.entries[4]
        open(Opened.chapter(c), Opened.boss(Chapter.entries[6].mega))
        for (b in c.bosses) assertTrue(p().bossUnlocked(b))
        assertFalse(p().bossUnlocked(c.mega))
        assertTrue(p().bossUnlocked(Chapter.entries[6].mega)); assertTrue(p().chapterUnlocked(Chapter.entries[6]))
        assertFalse(p().bossUnlocked(Chapter.entries[6].bosses.first()))
        assertEquals(c, repo.recordBossFight(c.finalBoss!!, won = true, stars = 1).chapterDone)
        assertTrue(p().chapterDone(c)); assertTrue(p().bossUnlocked(c.mega))
        assertEquals(c.title, p().title)
    }

    @Test
    fun modesOpenedAhead() = runBlocking {
        repo.clearForTest(); repo.migrate()
        assertFalse(p().hardOpen || p().rushOpen || p().megaRushOpen)
        open(Opened.HARD, Opened.RUSH, Opened.MEGA_RUSH)
        val p = p()
        assertTrue(p.hardOpen && p.rushOpen && p.megaRushOpen)
        assertTrue(p.hardUnlocked(Boss.campaign[0])); assertFalse(p.hardUnlocked(Boss.campaign[1]))
        assertEquals(Boss.CLASSIC_COUNT, p.rushBosses.size); assertEquals(5, p.rushShortBosses.size); assertEquals(5, p.rushMegaBosses.size)
        // A Hard Mode win is not a normal one.
        assertTrue(repo.recordBossFight(Boss.campaign[0], won = true, stars = 3, hard = true).hardFirst)
        assertEquals(1, p().hardProgress); assertFalse(p().bossDefeated(Boss.campaign[0]))
        assertTrue(repo.recordBossFight(Boss.campaign[0], won = true, stars = 1).firstClear)
    }

    @Test
    fun spellsTitlesEffectsAndExclusiveGear() = runBlocking {
        repo.clearForTest(); repo.migrate()
        assertNull(p().title)
        assertFalse(p().isUnlocked(Spell.METEOR))
        val gear = Gear.every.filter { it.unlock.isProgress && it.unlock != GearUnlock.Free }
        for (g in gear) assertFalse(p().gearUnlocked(g))
        open(Opened.spell(Spell.METEOR), Opened.title(Titles.RUSH), Opened.title(Titles.chapters[2]))
        repo.writeRaw("gear_owned", (gear.map { it.key } + "e1" + "e3").joinToString(","))
        val p = p()
        assertTrue(p.isUnlocked(Spell.METEOR)); assertTrue(Spell.METEOR in p.unlockedSpells)
        assertEquals(listOf(Titles.chapters[2].text, Titles.RUSH.text), p.allTitles)
        assertEquals(Titles.RUSH.text, p.title)
        assertTrue(p.effectUnlocked(ColorEffect.RAINBOW)); assertTrue(p.effectUnlocked(ColorEffect.GOLDEN)); assertFalse(p.effectUnlocked(ColorEffect.SHADOW))
        for (g in gear) assertTrue(g.key, p.gearUnlocked(g))
        // The player picks which of their titles shows; one they don't have is ignored.
        repo.writeRaw("title_id", Titles.chapters[2].id)
        assertEquals(Titles.chapters[2].text, p().title)
        repo.writeRaw("title_id", Titles.SLAYER.id)
        assertEquals(Titles.RUSH.text, p().title)
        assertEquals(Titles.all.size, Titles.all.map { it.id }.toSet().size)
        assertEquals(Titles.all.size, Titles.all.map { it.number }.toSet().size)
    }
}
