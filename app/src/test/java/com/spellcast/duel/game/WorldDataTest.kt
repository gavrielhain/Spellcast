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
            assertTrue("${b.name}: glow $i", i in WizardColors.allGlows.indices)
            assertTrue("${b.name}: its glow unlocks", all.glowUnlocked(i))
            assertNotNull("${b.name}: title", b.megaTitle)
            assertEquals(b.chapter.mega, b)
        }
        assertEquals("the mega glows are all different", WizardColors.megaGlows.size, WizardColors.megaGlows.toSet().size)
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
