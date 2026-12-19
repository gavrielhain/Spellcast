package com.spellcast.duel.game

import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.WizardColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Everything kept per world or per mega boss covers every world, so a new world can't read past
 * a list made for the old ones (world 10's mega boss intro once did: its glow wasn't there).
 */
@RunWith(RobolectricTestRunner::class)
class WorldDataTest {
    @Test
    fun everyMegaBossHasItsGlowAndTitle() {
        assertEquals(Chapter.entries.size, Boss.megas.size)
        assertEquals(Boss.megas.size, WizardColors.megaGlows.size)
        assertEquals(Boss.megas.size, WizardColors.megaGlowNames.size)
        assertEquals(WizardColors.allGlows.size, WizardColors.allGlowNames.size)
        val all = Profile(created = true).copy(bossStars = Boss.megas.associateWith { 3 }, campaignProgress = Boss.campaign.size)
        for (b in Boss.megas) {
            val i = WizardColors.megaGlowIndex(b)
            assertNotNull("${b.name}: glow", i)
            assertTrue("${b.name}: glow $i", i!! in WizardColors.allGlows.indices)
            assertEquals("${b.name}: glow color", b.megaGlow!!.color, WizardColors.allGlows[i])
            assertEquals("${b.name}: glow name", b.megaGlow!!.name, WizardColors.allGlowNames[i])
            assertEquals(b, WizardColors.megaBossOfGlow(i))
            assertTrue("${b.name}: its glow unlocks", all.glowUnlocked(i))
            assertNotNull("${b.name}: title", b.megaTitle)
            assertEquals(b.chapter.mega, b)
        }
        assertEquals("the mega glows are all different", WizardColors.megaGlows.size, WizardColors.megaGlows.toSet().size)
        // Saved slots: 0..n-1, each once, and only mega bosses have one.
        assertEquals((0 until Boss.megas.size).toList(), Boss.megas.map { it.megaGlow!!.slot }.sorted())
        assertTrue(Boss.campaign.all { it.megaGlow == null && WizardColors.megaGlowIndex(it) == null })
        // The first nine keep the slots old saves have ("glow12".."glow20").
        assertEquals(listOf(Boss.MEGA_TITAN, Boss.MEGA_NIGHT, Boss.MEGA_WINTER, Boss.MEGA_SPHINX, Boss.MEGA_HEART, Boss.MEGA_WORLD_TREE, Boss.MEGA_SERPENT, Boss.MEGA_COLOSSUS, Boss.MEGA_TWILIGHT),
            (0 until 9).map { slot -> Boss.megas.first { it.megaGlow!!.slot == slot } })
    }

    @Test
    fun everyBossHasAllItsData() {
        for (b in Boss.entries) {
            val n = b.name
            assertTrue("$n texts", b.hebrewName.isNotBlank() && b.title.isNotBlank() && b.introLine.isNotBlank() && b.howTo.isNotBlank() && b.hint.isNotBlank())
            assertTrue("$n hp", b.maxHp > 0f)
            assertTrue("$n chapter", b in b.chapter.bosses || b == b.chapter.mega)
            assertTrue("$n number", b.numberInChapter in 1..Boss.BOSSES_PER_CHAPTER + 1)
            assertTrue("$n phases", b.phases >= 1)
            assertTrue("$n story", BossStory.backstory(b).isNotBlank() && BossStory.reason(b).isNotBlank())
            assertTrue("$n coins", Coins.bossBase(b) > 0)
            assertTrue("$n xp", b.xpFor(true, BossDifficulty.NORMAL) > 0 && b.xpFor(false, BossDifficulty.HARD) > 0)
            Arena.forBoss(b)
            com.spellcast.duel.audio.Music.theme(b.chapter.ordinal)
            b.keySpells
            assertEquals(b, Boss.byName(n))
            if (b.isMega) {
                val spec = MegaSpec.of(b)
                assertEquals("$n spec", b, spec.boss)
                assertEquals("$n phases", spec.phases, b.phases)
                assertNotNull("$n title", b.megaTitle)
                assertNotNull("$n glow", b.megaGlow)
                assertEquals("$n chapter", b, Boss.megaOf(b.chapter))
            } else {
                assertEquals("$n chapter by campaign place", Chapter.entries[b.index / Boss.BOSSES_PER_CHAPTER], b.chapter)
                assertTrue("$n stars", b.stars(1f, 1f) == 3)
            }
        }
        assertEquals(Chapter.entries.size, Chapter.entries.map { it.mega }.toSet().size)
        assertEquals(Boss.megas.toSet(), Chapter.entries.map { it.mega }.toSet())
    }

    @Test
    fun unknownIndexesFallBackInsteadOfCrashing() {
        assertEquals(WizardColors.glows[0], WizardColors.glowColor(9999))
        assertEquals(WizardColors.glows[0], WizardColors.glowColor(-1))
        assertEquals(WizardColors.glowNames[0], WizardColors.glowName(9999))
        assertEquals(WizardColors.robes[0], WizardColors.robeColor(9999))
        assertEquals(null, WizardColors.megaBossOfGlow(9999))
        assertEquals(null, Boss.byName("NOT_A_BOSS"))
        val p = Profile(created = true).copy(glow = 9999, robe = -3)
        assertEquals(WizardColors.glows[0], p.glowColor)
        assertEquals(WizardColors.robes[0], p.robeColor)
    }

    @Test
    fun everyWorldHasItsBossesArenaStoryAndMusic() {
        for (c in Chapter.entries) {
            assertEquals("${c.name} bosses", Boss.BOSSES_PER_CHAPTER, c.bosses.size)
            assertTrue(c.bosses.all { it.chapter == c && !it.isMega })
            Arena.forChapter(c)
            assertTrue("${c.name} story", BossStory.chapter(c).isNotBlank())
            assertTrue("${c.name} name", c.hebrewName.isNotBlank() && c.subtitle.isNotBlank() && c.title.isNotBlank())
            for (b in c.bosses + c.mega) {
                assertTrue("${b.name} backstory", BossStory.backstory(b).isNotBlank())
                assertTrue("${b.name} reason", BossStory.reason(b).isNotBlank())
                assertTrue("${b.name} name", b.hebrewName.isNotBlank())
            }
        }
        // Campaign order: every non-mega boss once, numbered 0..n-1.
        assertEquals(Boss.campaign.indices.toList(), Boss.campaign.map { it.index })
        assertEquals(Boss.entries.count { !it.isMega }, Boss.campaign.size)
    }
}
