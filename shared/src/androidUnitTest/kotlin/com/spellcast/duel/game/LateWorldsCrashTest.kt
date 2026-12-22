package com.spellcast.duel.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** One class per world, so the worlds can run side by side (`-Dtest.forks=3`). */
class LateClockworkCrashTest : LateWorldsCrashTest(Chapter.CLOCKWORK)
class LateCrystalCrashTest : LateWorldsCrashTest(Chapter.CRYSTAL)
class LateCircusCrashTest : LateWorldsCrashTest(Chapter.CIRCUS)
class LateDreamsCrashTest : LateWorldsCrashTest(Chapter.DREAMS)
class LateGateCrashTest : LateWorldsCrashTest(Chapter.GATE)

/**
 * Every boss and mega boss of [world] (world 10 on), played the way the boss fight screen builds it
 * (engine, brain and scene, the boss's own arena, every frame drawn): a win with the fight
 * saved and resumed along the way, a loss, a fight started at every phase, and Hard Mode.
 * Collects every exception instead of stopping at the first.
 * `-Dlate.only=TINKER,MEGA_CIRCUS` runs only those bosses.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-mdpi")
abstract class LateWorldsCrashTest(private val world: Chapter) {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val bmp by lazy { Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888) }
    private val only = System.getProperty("late.only")?.split(",")?.filter { it.isNotBlank() }

    @After fun reset() { GameRandom.source = Random.Default }

    private val bosses: List<Boss> get() = (world.bosses + world.mega).filter { only == null || it.name in only }

    private class Fight(val engine: DuelEngine, val brain: BossBrain, val scene: DuelScene)

    private val fancy = Gear(Hat.CELESTIAL, RobeStyle.ABYSS, Staff.PRISM, Aura.entries.last(), Trail.entries.last(), Victory.entries.last(), SpellTheme.entries.last())

    private fun build(boss: Boss, difficulty: BossDifficulty, graphics: GraphicsQuality, save: String? = null): Fight {
        val engine = DuelEngine(Wizard("A", 3, 2, 60, fancy), Wizard(boss.hebrewName, boss.robe, boss.glow, 10))
        engine.playerSpells = Spell.entries.toList()
        val brain = BossBrain(engine, boss, difficulty)
        if (save != null) check(FightSave.restore(save, engine, brain)) { "the save didn't restore" }
        val scene = DuelScene(context, engine, brain, CastingSetup(null, InputMode.TOUCH), 60, false, {}).apply {
            arena = Arena.forBoss(boss)
            this.graphics = graphics
            activeSpells = Spell.entries.take(Spell.LOADOUT_SIZE)
            ownedSpells = Spell.entries.toSet()
        }
        return Fight(engine, brain, scene)
    }

    private fun draw(scene: DuelScene) {
        val c = Canvas(bmp)
        scene.draw(c, W, H)
    }

    /** One crash: where it happened and the top of its stack. */
    /** Progress, readable while the test runs (stdout is only written at the end). */
    private fun progress(line: String) {
        java.io.File("build/late-progress.txt").appendText("${java.time.LocalTime.now().withNano(0)} ${world.name} $line\n")
    }

    private fun describe(boss: Boss, what: String, f: Fight?, t: Float, e: Throwable): String {
        val at = e.stackTrace.filter { it.className.startsWith("com.spellcast") }.take(6).joinToString(" < ") { "${it.fileName}:${it.lineNumber} ${it.methodName}" }
        return "${boss.name} [$what] t=${"%.1f".format(t)} phase=${f?.brain?.phase} hp=${f?.engine?.foe?.hp}: $e @ $at"
    }

    /**
     * Plays one fight. [win]: the player keeps casting everything (and never dies); otherwise the
     * player stands still until the boss wins. [saveEvery]: save and resume into a fresh fight.
     */
    private fun play(boss: Boss, difficulty: BossDifficulty, win: Boolean, seed: Int, crashes: MutableList<String>, what: String,
                     graphics: GraphicsQuality = GraphicsQuality.HIGH, saveEvery: Float = 0f, startHp: Float = 1f, limit: Float = 300f): Boolean {
        GameRandom.source = Random(seed)
        var f: Fight? = null
        var t = 0f
        try {
            f = build(boss, difficulty, graphics)
            f.engine.foe.hp = f.engine.foe.maxHp * startHp
            var next = 0f
            var casts = 0
            var saveAt = saveEvery
            var frame = 0
            val rnd = Random(seed)
            while (t < limit && f!!.engine.phase.value != Phase.OVER) {
                val e = f.engine
                if (win) { e.me.hp = e.me.maxHp; e.me.mana = e.me.maxMana }
                f.scene.update(DT, W, H)
                if (frame++ % 4 == 0) draw(f.scene)
                t += DT
                if (e.phase.value != Phase.FIGHT) continue
                if (win) {
                    next -= DT
                    if (next <= 0f) {
                        next = 0.45f
                        e.me.cooldowns.fill(0f); e.me.dualCooldown = 0f
                        val mech = f.brain.mech
                        val lane = mech?.bestLane() ?: mech?.laneTargets.orEmpty().firstOrNull { it.alive }?.lane
                            ?: f.brain.visuals.tentacles.firstOrNull { it.alive }?.lane ?: f.brain.realLane
                        val target = e.projectiles.firstOrNull { it.kind == ShotKind.SKULL && it.from == Side.FOE }?.id ?: -1
                        val spells = Spell.entries
                        val s = spells[casts % spells.size]
                        if (casts % 7 == 3) e.castDualLocal(s, spells[(casts + 5) % spells.size], true, true, lane = lane)
                        else e.castLocal(s, true, targetId = if (casts % 5 == 0) target else -1, lane = lane)
                        casts++
                        // Every few casts a big hit, so the fight moves through its phases.
                        if (casts % 6 == 0) e.foe.hp = maxOf(1f, e.foe.hp - e.foe.maxHp * 0.03f * rnd.nextFloat())
                    }
                }
                if (saveEvery > 0f && t >= saveAt) {
                    saveAt += saveEvery
                    val json = FightSave.capture(e, f.brain)
                    check(FightSave.summary(json) != null) { "the save has no summary" }
                    f = build(boss, difficulty, graphics, json)
                }
            }
            progress("${boss.name} $what: t=${"%.0f".format(t)} over=${f!!.engine.phase.value == Phase.OVER} winner=${f!!.engine.winner.value} phase=${f!!.brain.phase}")
            return f!!.engine.phase.value == Phase.OVER
        } catch (e: Throwable) {
            progress("${boss.name} $what: CRASH $e")
            crashes += describe(boss, what, f, t, e)
            e.printStackTrace()
            return false
        }
    }

    @Test
    fun everyLateBossWinsWithSaves() {
        val crashes = ArrayList<String>()
        val notDone = ArrayList<String>()
        for ((i, b) in bosses.withIndex()) {
            val done = play(b, BossDifficulty.NORMAL, win = true, seed = 300 + i, crashes = crashes, what = "win+save", saveEvery = 11f, limit = 420f)
            println("LATE ${b.name} win: $done")
            if (!done) notDone += b.name
        }
        assertTrue("crashes:\n" + crashes.joinToString("\n"), crashes.isEmpty())
        assertTrue("not finished: $notDone", notDone.isEmpty())
    }

    @Test
    fun everyLateBossCanBeatThePlayer() {
        val crashes = ArrayList<String>()
        for ((i, b) in bosses.withIndex()) {
            play(b, BossDifficulty.HARD, win = false, seed = 500 + i, crashes = crashes, what = "loss", graphics = GraphicsQuality.MEDIUM, limit = 200f)
        }
        assertTrue("crashes:\n" + crashes.joinToString("\n"), crashes.isEmpty())
    }

    @Test
    fun everyLatePhaseStarts() {
        val crashes = ArrayList<String>()
        for ((i, b) in bosses.withIndex()) {
            val markers = runCatching { BossBrain(DuelEngine(Wizard("a", 0, 0, 60), Wizard("b", 0, 0, 10)), b).phaseMarkers }.getOrElse { e ->
                crashes += describe(b, "markers", null, 0f, e); emptyList()
            }
            for ((k, m) in markers.withIndex()) {
                play(b, BossDifficulty.EASY, win = true, seed = 700 + i * 10 + k, crashes = crashes, what = "phase ${k + 2}",
                    graphics = GraphicsQuality.LOW, startHp = m * 0.98f, limit = 25f)
            }
        }
        assertTrue("crashes:\n" + crashes.joinToString("\n"), crashes.isEmpty())
    }

    companion object {
        const val W = 411
        const val H = 891
        const val DT = 1f / 30f
    }
}
