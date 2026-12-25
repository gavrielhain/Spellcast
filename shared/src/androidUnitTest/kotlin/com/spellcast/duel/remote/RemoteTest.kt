package com.spellcast.duel.remote

import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.SpellPower
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class RemoteTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    @After
    fun tearDown() {
        Remote.setForTest(RemoteConfig.EMPTY)
        Remote.http = { throw java.io.IOException("offline") }
        Remote.clock = { System.currentTimeMillis() }
    }

    private val sample = """
    {
      "messages": [
        {"id": "hello", "title": {"he": "שלום", "en": "Hello"}, "text": "!", "style": "gold", "start": "2026-12-20", "end": "2026-12-21"},
        {"id": "bad"},
        {"title": "no id"}
      ],
      "events": [
        {"id": "x2", "type": "double_xp", "start": "2026-12-20T18:00", "end": "2026-12-22"},
        {"id": "sale", "type": "shop_sale", "sale": 95},
        {"id": "boss", "type": "featured_boss", "boss": "NOPE"},
        {"id": "weird", "type": "free_everything"}
      ],
      "balance": {"spellDamage": {"FIREBALL": 5, "ICE": 0.9}, "bossHp": {"*": 0.1}},
      "weekly": {"id": "w51", "boss": "DRAGON", "difficulty": "hard", "coins": 999999, "start": "2026-12-20", "end": "2026-12-26"},
      "minVersion": 300,
      "featuredSkin": "7"
    }
    """

    @Test
    fun aConfigIsCheckedItemByItemAndKeptInsideSafeLimits() {
        val c = RemoteConfig.parse(sample, zone)!!
        assertEquals(listOf("hello"), c.messages.map { it.id })
        assertEquals(MessageStyle.GOLD, c.messages[0].style)
        assertEquals(listOf("x2", "sale"), c.events.map { it.id })
        assertEquals(75, c.events[1].salePct)
        assertEquals(RemoteConfig.BALANCE_MAX, c.balance.damage(Spell.FIREBALL))
        assertEquals(0.9f, c.balance.damage(Spell.ICE), 1e-6f)
        assertEquals(RemoteConfig.BALANCE_MIN, c.balance.hp(Boss.DRAGON))
        assertEquals(RemoteConfig.MAX_REWARD, c.weekly!!.coins)
        assertEquals(BossDifficulty.HARD, c.weekly!!.difficulty)
        assertEquals(300, c.minVersion)
        assertNull(RemoteConfig.parse("not json"))
        assertEquals(RemoteConfig.EMPTY, RemoteConfig.parse("{}"))
    }

    @Test
    fun windowsDecideWhatIsOn() {
        Remote.setForTest(RemoteConfig.parse(sample, zone)!!)
        assertEquals(1, Remote.xpMultiplier(at("2026-12-20T17:59")))
        assertEquals(2, Remote.xpMultiplier(at("2026-12-20T18:00")))
        assertEquals(2, Remote.xpMultiplier(at("2026-12-22T23:59")))
        assertEquals(1, Remote.xpMultiplier(at("2026-12-23T00:00")))
        assertEquals(1, Remote.messages(at("2026-12-20T12:00")).size)
        assertEquals(0, Remote.messages(at("2026-12-22T12:00")).size)
        // The sale has no dates: always on.
        assertEquals(25, Remote.sale(100, at("2030-01-01T00:00")))
        assertTrue(Remote.updateRequired(299))
        assertFalse(Remote.updateRequired(300))
        assertNotNull(Remote.weekly(at("2026-12-23T10:00")))
        assertNull(Remote.weekly(at("2026-12-27T10:00")))
    }

    @Test
    fun balanceReachesSpellPowerAndAnEmptyConfigChangesNothing() {
        val base = SpellPower.NONE.damage(Spell.ICE)
        Remote.setForTest(RemoteConfig.parse("""{"balance": {"spellDamage": {"ICE": 1.2}, "manaCost": {"ICE": 0.8}}}""")!!)
        assertEquals(base * 1.2f, SpellPower.NONE.damage(Spell.ICE), 1e-5f)
        assertEquals(0.8f, SpellPower.NONE.mana(Spell.ICE), 1e-5f)
        Remote.setForTest(RemoteConfig.EMPTY)
        assertEquals(base, SpellPower.NONE.damage(Spell.ICE), 1e-6f)
    }

    @Test
    fun aFetchThatFailsOrDoesNotReadKeepsTheLastConfig() {
        val good = RemoteConfig.parse("""{"minVersion": 5}""")!!
        Remote.setForTest(good)
        Remote.http = { "<html>oops</html>" }
        assertFalse(Remote.fetch())
        assertEquals(good, Remote.now)
        Remote.http = { throw java.io.IOException("offline") }
        assertFalse(Remote.fetch())
        assertEquals(good, Remote.now)
        Remote.http = { """{"minVersion": 6}""" }
        assertTrue(Remote.fetch())
        assertEquals(6, Remote.now.minVersion)
    }

    @Test
    fun giftCodesMatchOnlyTheirHash() {
        val salt = "00112233445566778899aabbccddeeff"
        val hash = Remote.giftHash(salt, "wizard-2027")
        Remote.setForTest(RemoteConfig.parse("""{"gifts": [{"salt": "$salt", "hash": "$hash", "coins": 100}]}""")!!)
        assertNotNull(Remote.findGift("WIZARD 2027"))
        assertNotNull(Remote.findGift(" wizard2027 "))
        assertNull(Remote.findGift("wizard2028"))
        assertNull(Remote.findGift(""))
    }
    @Test
    fun eachPhoneRedeemsACodeOnceBeforeItExpires() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        Gifts.resetForTest(ctx)
        val salt = "a0a1a2a3a4a5a6a7a8a9aaabacadaeaf"
        val json = """{"gifts": [
            {"salt": "$salt", "hash": "${Remote.giftHash(salt, "NEWYEAR")}", "coins": 300, "skin": "1", "expires": "2027-01-10"},
            {"salt": "$salt", "hash": "${Remote.giftHash(salt, "OLD1")}", "points": 50, "expires": "2026-01-01"}
        ]}"""
        Remote.setForTest(RemoteConfig.parse(json, zone)!!)
        val now = at("2027-01-05T12:00")
        Remote.clock = { now }
        Remote.http = { throw java.io.IOException("offline") }
        val repo = com.spellcast.duel.data.ProfileRepository(ctx)
        kotlinx.coroutines.runBlocking {
            repo.clearForTest()
            suspend fun outcome(code: String) = Gifts.redeem(repo, code).outcome
            val ok = Gifts.redeem(repo, "newyear")
            assertEquals(Gifts.Outcome.OK, ok.outcome)
            assertEquals(300L, ok.pack!!.coins)
            assertEquals(setOf(com.spellcast.duel.game.Skin.byId(1)!!.key), ok.pack!!.items)
            val p = repo.savedProfile.first()
            assertEquals(300L, p.goldCoins)
            assertTrue(p.gearUnlocked(com.spellcast.duel.game.Skin.byId(1)!!))
            assertEquals(Gifts.Outcome.USED, outcome("NEWYEAR"))
            assertEquals(Gifts.Outcome.EXPIRED, outcome("OLD1"))
            repeat(5) { assertEquals(Gifts.Outcome.BAD, outcome("guess$it")) }
            assertEquals(Gifts.Outcome.WAIT, outcome("guess9"))
            repo.clearForTest()
        }
        Gifts.resetForTest(ctx)
    }
}
