package com.spellcast.duel.diag

import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.Lang
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtrasTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    /** A gate with known test values (computed with Python's hashlib, so both sides agree). */
    private val testGate = Gate(
        ByteArray(16) { (16 + it).toByte() },
        Gate.hex("1520ee7da30bbf7b38b727ec4c8d54334adc792d6687ea8be00f6264c68e462c"),
        ByteArray(16) { it.toByte() },
        Gate.hex("4e0631143aa57660396acce6cd19174630e94e66d7376ffbcc8c2ef6f1822a59"),
        1000,
    )

    @After
    fun tearDown() {
        Extras.gate = Gate.DEFAULT
        Extras.now = { System.currentTimeMillis() }
        Extras.resetForTest(ctx)
    }

    @Test
    fun hashesMatchTheReferenceImplementation() {
        assertTrue(testGate.nameMatches("Tester"))
        assertTrue(testGate.nameMatches("  Tester "))
        assertFalse(testGate.nameMatches("tester"))
        assertFalse(testGate.nameMatches(""))
        assertTrue(testGate.codeMatches("test-code-42"))
        assertFalse(testGate.codeMatches("test-code-43"))
        assertFalse(testGate.codeMatches(""))
        // The real gate opens for no ordinary name and no simple code.
        for (n in listOf("Merlin", "שחקן", "Wizard", "")) assertFalse(n, Gate.DEFAULT.nameMatches(n))
        for (c in listOf("0000", "123456", "password")) assertFalse(c, Gate.DEFAULT.codeMatches(c))
    }

    @Test
    fun fiveWrongCodesLockTheFieldAndTheRightOneOpensIt() {
        Extras.resetForTest(ctx)
        Extras.gate = testGate
        var t = 1_000_000L
        Extras.now = { t }
        assertFalse(Extras.active.value)
        repeat(4) { assertEquals(Extras.Result.WRONG, Extras.tryCode("nope$it")) }
        assertEquals(1, Extras.triesLeft())
        assertEquals(Extras.Result.LOCKED, Extras.tryCode("nope"))
        // Even the right code waits for the lock.
        assertEquals(Extras.Result.LOCKED, Extras.tryCode("test-code-42"))
        assertFalse(Extras.active.value)
        t += Extras.LOCK_MS + 1
        assertEquals(Extras.Result.OPENED, Extras.tryCode("test-code-42"))
        assertTrue(Extras.active.value)
        // Tools are only live while open; closing turns them all off.
        Extras.update { it.copy(noHpLoss = Tool(on = true), timeK = 2f) }
        assertTrue(Extras.live.noHpLoss.on)
        Extras.close()
        assertFalse(Extras.active.value)
        assertFalse(Extras.live.noHpLoss.on)
        assertFalse(Extras.cfg.value.anyOn)
    }

    @Test
    fun settingsSurviveARestartAndBadDataIsIgnored() {
        Extras.resetForTest(ctx)
        val c = ToolCfg(damage = Tool(on = true, shared = true), damageK = 4f, startWave = 30, dayShift = -3)
        assertEquals(c, ToolCfg.fromJson(c.toJson()))
        assertEquals(ToolCfg(), ToolCfg.fromJson("{oops"))
        assertEquals(10f, ToolCfg.fromJson("""{"dk": 999}""").damageK)
    }

    @Test
    fun textsDecodeInBothLanguages() {
        for (code in Lang.Code.entries) {
            Lang.setForTest(null, code)
            for (i in 0 until Lx.size) assertTrue(Lx.t(i).isNotBlank() && !Lx.t(i).contains('\uFFFD'))
        }
        Lang.setForTest(null, Lang.Code.HE)
        assertTrue(Lx.t(Lx.CODE_LABEL).any { it in '\u0590'..'\u05FF' })
    }

    @Test
    fun toolsReachTheWizardOnlyWhileOpenAndOnlySharedOnesWithFriends() {
        Extras.resetForTest(ctx)
        Extras.gate = testGate
        Extras.update { it.copy(noHpLoss = Tool(on = true), damage = Tool(on = true, shared = true), damageK = 3f) }
        // Closed: nothing applies.
        assertTrue(com.spellcast.duel.game.DuelEngine(w(), w()).me.tweak.isNone)
        assertEquals(Extras.Result.OPENED, Extras.tryCode("test-code-42"))
        val solo = Extras.tweakFor(multiplayer = false)
        assertTrue(solo.noHpLoss)
        assertEquals(3f, solo.damageK)
        val friends = Extras.tweakFor(multiplayer = true)
        assertFalse(friends.noHpLoss)
        assertEquals(3f, friends.damageK)
        val e = com.spellcast.duel.game.DuelEngine(w(), w())
        assertTrue(e.me.tweak.noHpLoss)
        assertTrue(e.foe.tweak.isNone)
        val s = com.spellcast.duel.game.Spell.FIREBALL
        assertEquals(3f * e.foe.power.damage(s), e.me.power.damage(s), 1e-4f)
        Extras.close()
        assertTrue(Extras.tweakFor(false).isNone)
    }

    @Test
    fun theHandshakeCarriesTheCrownAndOnlySharedTools() {
        Extras.resetForTest(ctx)
        Extras.gate = testGate
        assertEquals("", Extras.wire())
        assertEquals(Extras.Peer.NONE, Extras.peer(com.spellcast.duel.game.Gear.DEFAULT.encodeExtras()))
        assertEquals(Extras.Result.OPENED, Extras.tryCode("test-code-42"))
        // Open with no tools: only the crown.
        val plain = Extras.peer("a0;t0;v0;c0" + Extras.wire())
        assertTrue(plain.badge)
        assertTrue(plain.tweak.isNone)
        Extras.update { it.copy(noHpLoss = Tool(on = true, shared = true), freeMana = Tool(on = true), damage = Tool(on = true, shared = true), damageK = 2.5f) }
        val p = Extras.peer("a3;t1;v0;c2" + Extras.wire())
        assertTrue(p.tweak.noHpLoss)
        assertFalse(p.tweak.freeMana)
        assertEquals(2.5f, p.tweak.damageK, 1e-4f)
        assertEquals(1f, p.tweak.cooldownK, 1e-4f)
        // The gear part still reads the same, and a forged value stays inside the limits.
        assertEquals(com.spellcast.duel.game.Aura.byId(3), com.spellcast.duel.game.Gear.DEFAULT.withExtras("a3;t1;v0;c2" + Extras.wire()).aura)
        assertEquals(10f, Extras.peer("x9;m99999").tweak.damageK, 1e-4f)
        assertEquals(Extras.Peer.NONE, Extras.peer("x8;m500"))
        Extras.close()
        assertEquals("", Extras.wire())
    }

    @Test
    fun aNetDuelHostAppliesTheGuestsSharedTools() {
        val host = com.spellcast.duel.game.DuelEngine(w(), w())
        val peer = Extras.peer(";x11;m300;n100")
        host.foe.tweak = peer.tweak
        val s = com.spellcast.duel.game.Spell.FIREBALL
        assertEquals(3f * host.me.power.damage(s), host.foe.power.damage(s), 1e-4f)
        assertTrue(host.foe.tweak.noHpLoss)
    }

    private fun w() = com.spellcast.duel.game.Wizard("W", 0, 0, 30)

    @Test
    fun specialSetShowsOnlyWhileOpen() {
        val hidden = listOf(com.spellcast.duel.game.Hat.REALM, com.spellcast.duel.game.RobeStyle.REALM, com.spellcast.duel.game.Staff.REALM)
        val worn = com.spellcast.duel.data.Profile(created = true, hatId = 90, robeStyleId = 90, staffId = 90)
        val shown = com.spellcast.duel.game.Gear.hiddenShown
        try {
            com.spellcast.duel.game.Gear.hiddenShown = { false }
            for (h in hidden) assertFalse(h in com.spellcast.duel.game.Gear.all)
            for (h in hidden) assertFalse(worn.gearUnlocked(h))
            assertEquals(com.spellcast.duel.game.Gear.DEFAULT.hat, worn.gear.hat)
            assertEquals(com.spellcast.duel.game.Gear.DEFAULT.staff, worn.gear.staff)
            // Never sold, never given to a computer opponent.
            for (h in hidden) assertTrue(h !in com.spellcast.duel.game.Gear.shopItems && h !in com.spellcast.duel.game.Gear.coinItems)
            repeat(200) { assertFalse(com.spellcast.duel.game.Gear.randomFor(4, kotlin.random.Random(it)).hat == com.spellcast.duel.game.Hat.REALM) }
            com.spellcast.duel.game.Gear.hiddenShown = { true }
            for (h in hidden) assertTrue(h in com.spellcast.duel.game.Gear.all)
            assertEquals(com.spellcast.duel.game.GearSet.REALM, worn.gear.fullSet)
            assertEquals(com.spellcast.duel.game.Hat.REALM, com.spellcast.duel.game.Gear.byKey("h90"))
        } finally {
            com.spellcast.duel.game.Gear.hiddenShown = shown
        }
    }
}
