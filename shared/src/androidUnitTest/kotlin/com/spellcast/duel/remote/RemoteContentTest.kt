package com.spellcast.duel.remote

import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.NetSim
import com.spellcast.duel.diag.SpellTune
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.SpellPower
import com.spellcast.duel.game.UpgradeSet
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.ui.ConfigDraft
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class RemoteContentTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    @Before
    fun setUp() = Extras.resetForTest(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() {
        Remote.preview(null)
        Remote.setForTest(RemoteConfig.EMPTY)
        Bench.reset()
    }

    private val sample = """
    {
      "features": {"online": false, "shop": true, "teleport": false},
      "maintenance": {"text": {"he": "עבודות", "en": "Works"}, "blockOnline": true, "start": "2026-12-20", "end": "2026-12-20"},
      "themes": [{"id": "w", "season": "winter", "start": "2026-12-01", "end": "2027-01-31"}, {"id": "x", "season": "monsoon"}],
      "bosses": [
        {"id": "ice", "base": "DRAGON", "name": {"he": "דרקון קרח", "en": "Ice Dragon"}, "hue": 400, "hp": 99, "damage": 0.01, "speed": 1.2, "coins": 999999, "start": "2026-12-20", "end": "2026-12-27"},
        {"id": "ghost", "base": "NOT_A_BOSS"},
        {"base": "DRAGON"}
      ],
      "arenas": [
        {"id": "snowy", "name": "Snowy", "base": "SKY", "tint": "#88CCFF", "tintAmount": 3, "fog": "ffffff", "weather": "snow"},
        {"id": "bad", "name": "", "base": "SKY"},
        {"id": "odd", "name": "Odd", "base": "MOON", "tint": "red", "weather": "hail"}
      ],
      "looks": [{"id": "frost", "name": "Frost", "robe": "#1A2A6C", "glow": "#9EE7FF"}, {"id": "nocolor", "name": "N", "robe": "blue", "glow": "#FFFFFF"}],
      "achievements": [
        {"id": "w10", "title": "Ten wins", "stat": "wins", "target": 10, "coins": 300},
        {"id": "zero", "title": "Zero", "stat": "wins", "target": 0},
        {"id": "unknown", "title": "?", "stat": "jumps", "target": 5}
      ],
      "balance": {"cooldown": {"FIREBALL": 2.0, "ICE": 0.9}}
    }
    """

    @Test
    fun contentIsCheckedItemByItemWithLimits() {
        val c = RemoteConfig.parse(sample, zone)!!.content
        assertFalse(c.featureOn(Feature.ONLINE))
        assertTrue(c.featureOn(Feature.SHOP))
        assertTrue("missing switches stay on", c.featureOn(Feature.SURVIVAL))
        assertTrue(c.maintenance!!.blockOnline)
        assertEquals(listOf("w"), c.themes.map { it.id })
        val b = c.bosses.single()
        assertEquals(Boss.DRAGON, b.base)
        assertEquals(180f, b.hue)
        assertEquals(RemoteContent.HP.endInclusive, b.hp)
        assertEquals(RemoteContent.DAMAGE.start, b.damage)
        assertEquals(RemoteConfig.MAX_REWARD, b.coins)
        assertEquals(2, c.arenas.size)
        val snowy = c.arenas.first { it.id == "snowy" }
        assertEquals(Weather.SNOW, snowy.weather)
        assertEquals(0.6f, snowy.tintAmount)
        assertEquals(0xFFFFFFFF.toInt(), snowy.fog)
        val odd = c.arenas.first { it.id == "odd" }
        assertEquals("unknown arena falls back", Arena.TOWER, odd.base)
        assertEquals(Weather.NONE, odd.weather)
        assertEquals(listOf("frost"), c.looks.map { it.id })
        assertEquals(listOf("w10"), c.achievements.map { it.id })
    }

    @Test
    fun brokenContentNeverBreaksTheRest() {
        val c = RemoteConfig.parse("""{"bosses": 5, "features": [1], "maintenance": "x", "looks": [null, 3], "messages": [{"id": "m", "title": "Hi"}]}""", zone)!!
        assertEquals(RemoteContent.EMPTY, c.content)
        assertEquals(1, c.messages.size)
    }

    @Test
    fun windowsAndOnlineBlock() {
        Remote.setForTest(RemoteConfig.parse(sample, zone)!!)
        assertTrue(Remote.onlineBlocked(at("2026-12-25T12:00")))
        assertNotNull(Remote.maintenance(at("2026-12-20T12:00")))
        assertNull(Remote.maintenance(at("2026-12-21T12:00")))
        assertEquals(1, Remote.bosses(at("2026-12-21T12:00")).size)
        assertEquals(0, Remote.bosses(at("2026-12-28T12:00")).size)
        assertEquals(Season.WINTER, Remote.season(at("2026-12-25T12:00")))
        assertNull(Remote.season(at("2027-03-01T12:00")))
        Remote.setForTest(RemoteConfig.EMPTY)
        assertFalse(Remote.onlineBlocked())
    }

    @Test
    fun cooldownBalanceIsClampedAndApplied() {
        val cfg = RemoteConfig.parse(sample, zone)!!
        assertEquals(RemoteConfig.BALANCE_MAX, cfg.balance.cool(Spell.FIREBALL))
        Remote.setForTest(cfg)
        assertEquals(0.9f, SpellPower(UpgradeSet.NONE).cooldown(Spell.ICE) / UpgradeSet.NONE.cooldownK(Spell.ICE), 1e-4f)
    }

    @Test
    fun specialBossMultipliersStayInLimits() {
        val e = DuelEngine(Wizard("A", 0, 0, 60), Wizard("B", 0, 0, 10))
        val brain = BossBrain(e, Boss.DRAGON)
        val base = e.foe.maxHp
        assertTrue("a new boss starts with its full HP", base > 0f)
        brain.special(hp = 100f, damage = 100f, speed = 100f)
        assertEquals(base * RemoteContent.HP.endInclusive, e.foe.maxHp, 0.5f)
        assertEquals(RemoteContent.SPEED.endInclusive, brain.tempo)
        assertEquals(RemoteContent.DAMAGE.endInclusive, brain.hitK)
    }

    @Test
    fun benchTuningOnlyAppliesWhileABenchScreenRuns() {
        Bench.setTune(Spell.FIREBALL, SpellTune(damage = 99f, mana = 0f, cooldown = 1f))
        val t = Bench.tunes.value[Spell.FIREBALL]!!
        assertEquals(SpellTune.RANGE.endInclusive, t.damage)
        assertEquals(SpellTune.RANGE.start, t.mana)
        // The extras are closed and no bench screen runs: real games never see it.
        assertEquals(SpellTune.NONE, Bench.tune(Spell.FIREBALL))
        Bench.tuning = true
        assertEquals(SpellTune.NONE, Bench.tune(Spell.FIREBALL))
        Bench.setNet(NetSim(99999, -5, 90))
        assertEquals(NetSim(2000, 0, 50), Bench.net.value)
        assertTrue(Bench.liveNet.isOff)
        // Saved and read back.
        val json = Bench.toJson()
        Bench.reset()
        Bench.load(json)
        assertEquals(t, Bench.tunes.value[Spell.FIREBALL])
        Bench.load("not json")
        assertEquals(t, Bench.tunes.value[Spell.FIREBALL])
    }

    @Test
    fun draftKeepsEveryPartAndPreviewsLocally() {
        Remote.setForTest(RemoteConfig.parse(sample, zone)!!)
        Extras.setDraft(sample)
        Draft.upsert("bosses", JSONObject().put("id", "fire").put("base", "DRAGON").put("name", "Fire"))
        Draft.upsert("bosses", JSONObject().put("id", "fire").put("base", "PHOENIX_KING").put("name", "Fire 2"))
        assertEquals(1, Draft.items("bosses").count { it.optString("id") == "fire" })
        // The form editor writes its own parts and keeps the creators' parts.
        val d = ConfigDraft.from(Draft.text())
        d.minVersion = 7
        val out = JSONObject(d.toJson())
        assertEquals(7, out.getInt("minVersion"))
        assertTrue(out.has("bosses"))
        assertTrue(out.has("features"))
        Draft.preview(true)
        assertTrue(Remote.previewing)
        Draft.preview(false)
        assertFalse(Remote.previewing)
        Draft.remove("bosses", "fire")
        assertTrue(Draft.items("bosses").none { it.optString("id") == "fire" })
        Draft.reset()
        assertNull(Extras.draft.value)
    }
}
