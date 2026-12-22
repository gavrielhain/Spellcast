package com.spellcast.duel.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Hero
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Characters in the save: old saves play the classic wizard, and nothing locked can be worn. */
@RunWith(RobolectricTestRunner::class)
class HeroSaveTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun oldSavesAndLockedChoicesPlayTheClassicWizard() = runBlocking {
        val repo = ProfileRepository(context)
        repo.clearForTest()
        // A save from before characters: no hero keys at all.
        repo.writeRaw("gold_coins", 10)
        repo.writeRaw("hat", 0)
        assertEquals(Hero.CLASSIC, repo.profile.first().gear.hero)
        // A locked character written in the save (or an unknown id) is not worn.
        repo.writeRaw("hero_id", Hero.ROYAL_LICH.id)
        assertEquals(Hero.CLASSIC, repo.profile.first().gear.hero)
        repo.writeRaw("hero_id", 999)
        assertEquals(Hero.CLASSIC, repo.profile.first().gear.hero)
        // Choosing a locked one does nothing; a free one works, with a locked color set falling back.
        repo.setHero(Hero.ROYAL_LICH)
        assertEquals(Hero.CLASSIC, repo.profile.first().gear.hero)
        repo.writeRaw("hero_id", Hero.YOUNG_MAGE.id)
        repo.writeRaw("hero_variant", 1)
        val p = repo.profile.first()
        assertEquals(Hero.YOUNG_MAGE, p.gear.hero)
        assertEquals(0, p.gear.heroVariant)
    }

    @Test
    fun buyingAndEarning() = runBlocking {
        val repo = ProfileRepository(context)
        repo.clearForTest()
        repo.writeRaw("gold_coins", 1000)
        assertEquals(ProfileRepository.BuyResult.NOT_ENOUGH, repo.buyHero(Hero.FOX_SPIRIT))
        assertEquals(1000, repo.profile.first().goldCoins)
        assertEquals(ProfileRepository.BuyResult.BOUGHT, repo.buyHero(Hero.ELF_SORCERESS))
        assertEquals(100, repo.profile.first().goldCoins)
        // Twice is refused and costs nothing.
        assertEquals(ProfileRepository.BuyResult.LOCKED, repo.buyHero(Hero.ELF_SORCERESS))
        assertEquals(100, repo.profile.first().goldCoins)
        // A color set needs its character first.
        assertEquals(ProfileRepository.BuyResult.LOCKED, repo.buyHero(Hero.FOX_SPIRIT, 1))
        // Earned ones can't be bought, and an event gift needs an event.
        assertEquals(ProfileRepository.BuyResult.LOCKED, repo.buyHero(Hero.CLOCK_WARDEN))
        assertEquals(ProfileRepository.BuyResult.LOCKED, repo.buyHero(Hero.LANTERN_SPIRIT))
        // A mega boss's character comes with its defeat.
        assertFalse(repo.profile.first().heroUnlocked(Hero.CLOCK_WARDEN))
        repo.writeRaw("boss_stars", "${Boss.MEGA_CLOCKWORK.name}:2")
        assertTrue(repo.profile.first().heroUnlocked(Hero.CLOCK_WARDEN))
        repo.setHero(Hero.CLOCK_WARDEN)
        assertEquals(Hero.CLOCK_WARDEN, repo.profile.first().gear.hero)
        // Other saved things are untouched by all this.
        assertTrue(repo.profile.first().heroUnlocked(Hero.ELF_SORCERESS))
    }
}
