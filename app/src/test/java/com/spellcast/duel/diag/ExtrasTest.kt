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

    private fun w() = com.spellcast.duel.game.Wizard("W", 0, 0, 30)
}
