package com.spellcast.duel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every boss has a story and a reason to fight; every world has an opening. */
@RunWith(RobolectricTestRunner::class)
class BossStoryTest {
    @Test
    fun everyBossAndWorldHasItsStory() {
        assertTrue(BossStory.prologue.length > 100)
        for (c in Chapter.entries) assertTrue("$c", BossStory.chapter(c).length > 60)
        assertEquals(Chapter.entries.size, Chapter.entries.map { BossStory.chapter(it) }.toSet().size)
        for (b in Boss.entries) {
            assertTrue("$b backstory", BossStory.backstory(b).length > 40)
            assertTrue("$b reason", BossStory.reason(b).length > 20)
        }
        assertEquals(Boss.entries.size, Boss.entries.map { BossStory.backstory(it) }.toSet().size)
        assertEquals(Boss.entries.size, Boss.entries.map { BossStory.reason(it) }.toSet().size)
    }
}
