package com.spellcast.duel.game

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Simulates a human-ish player against every boss and checks that fights last roughly 1-3
 * minutes and that difficulty ramps up. The simulated player casts every 1.4-2.4 s (85% of
 * shapes recognized), shields about half the normal attacks and most telegraphed big attacks,
 * mostly respects the boss mechanics (waits out the mirror, uses lightning vs the flying
 * dragon, aims at skulls) and heals when low.
 */
class BossBalanceTest {
    data class Result(val won: Boolean, val seconds: Float)

    private fun fight(boss: Boss, seed: Int, skill: Float = 1f, difficulty: BossDifficulty = BossDifficulty.NORMAL): Result {
        val level = maxOf(4, boss.spellLevel)
        val engine = DuelEngine(Wizard("me", 0, 0, level), Wizard(boss.hebrewName, boss.robe, boss.glow, 10))
        val brain = BossBrain(engine, boss, difficulty)
        val rnd = Random(seed)
        var t = 0f
        var fightT = 0f
        var next = 1.5f
        val seen = HashSet<Int>()
        val pendingShield = ArrayList<Pair<Float, Int>>()
        var reactedSpecial: Any? = null
        fun cast(s: Spell, target: Int = -1) {
            if (rnd.nextFloat() > 0.85f) return // not recognized
            // With copies on screen: aim at the shimmering one when it shows, else guess.
            val alive = brain.figures.filter { it.alive }
            val lane = when {
                alive.isEmpty() -> 0f
                alive.any { it.real && it.shimmer > 0.5f } && rnd.nextFloat() < 0.9f * skill -> brain.realLane
                rnd.nextFloat() < 0.35f * skill -> brain.realLane // remembers where it was
                else -> alive[rnd.nextInt(alive.size)].lane
            }
            engine.castLocal(s, level >= s.unlockLevel, target, lane)
        }
        while (engine.phase.value != Phase.OVER && t < 900f) {
            val dt = 1f / 30f
            t += dt
            if (engine.phase.value == Phase.FIGHT) {
                fightT += dt
                // Normal projectiles: shield about half of them, after a reaction delay.
                for (p in engine.incoming(Side.ME)) {
                    if (!seen.add(p.id)) continue
                    val chance = when (p.kind) {
                        ShotKind.NORMAL, ShotKind.DAGGER, ShotKind.SHADOW -> 0.45f
                        ShotKind.BAT -> 0.25f
                        ShotKind.SKULL -> 0.2f
                        else -> 0f // handled from the telegraph below
                    } * skill
                    if (rnd.nextFloat() < chance) pendingShield.add(t + 0.5f + rnd.nextFloat() * 0.5f to p.id)
                }
                val due = pendingShield.filter { it.first <= t }
                pendingShield.removeAll(due)
                for ((_, id) in due) {
                    val p = engine.projectiles.firstOrNull { it.id == id } ?: continue
                    if (p.duration - p.t < Spell.SHIELD_DURATION && engine.me.shield <= 0f) engine.castLocal(Spell.SHIELD, true)
                    else if (engine.me.shield <= 0f) pendingShield.add(t + 0.3f to id)
                }
                // Telegraphed attacks: shield near the end of the charge most of the time.
                val sp = brain.special
                val quiet = setOf(BossBrain.Special.MIRROR, BossBrain.Special.HEAL, BossBrain.Special.TAKEOFF, BossBrain.Special.SPLIT,
                    BossBrain.Special.PUPPET, BossBrain.Special.SWARM, BossBrain.Special.GRAB, BossBrain.Special.VANISH)
                if (sp != null && sp !in quiet &&
                    brain.charge > 0.75f && reactedSpecial !== brain.warning) {
                    reactedSpecial = brain.warning
                    if (rnd.nextFloat() < 0.7f * skill) engine.castLocal(Spell.SHIELD, true)
                }
                val mirrorDanger = brain.mirrored > 0f || (sp == BossBrain.Special.MIRROR && brain.charge > 0.4f) ||
                    brain.visuals.strings > 0f || sp == BossBrain.Special.GRAB
                if (t > next) {
                    next = t + 1.4f + rnd.nextFloat()
                    if (mirrorDanger && rnd.nextFloat() < 0.75f * skill) continue
                    val skull = engine.projectiles.firstOrNull { it.kind == ShotKind.SKULL }
                    when {
                        engine.me.hp < 40f && rnd.nextFloat() < 0.5f -> cast(Spell.HEAL)
                        brain.visuals.bats > 0 && rnd.nextFloat() < 0.6f * skill -> cast(Spell.LIGHTNING)
                        boss == Boss.VAMPIRE && rnd.nextFloat() < 0.6f * skill -> cast(Spell.FIREBALL)
                        skull != null && rnd.nextFloat() < 0.6f * skill -> cast(Spell.FIREBALL, skull.id)
                        brain.flying && rnd.nextFloat() < 0.75f * skill -> cast(Spell.LIGHTNING)
                        else -> cast(listOf(Spell.FIREBALL, Spell.FIREBALL, Spell.ICE, Spell.LIGHTNING)[rnd.nextInt(4)])
                    }
                }
            }
            engine.update(dt); brain.update(dt); engine.events.clear()
        }
        return Result(engine.winner.value == Side.ME, fightT)
    }

    @Test
    fun fightsLastOneToThreeMinutesAndRampUp() {
        val rates = ArrayList<Float>()
        val checks = ArrayList<() -> Unit>()
        val only = System.getProperty("bossBalance.only")?.split(",")?.toSet()
        for (boss in Boss.entries) {
            if (only != null && boss.name !in only) { rates.add(rates.lastOrNull() ?: 1f); continue }
            val games = 40
            val results = (0 until games).map { fight(boss, it * 17 + boss.ordinal) }
            val wins = results.count { it.won }
            val sorted = results.map { it.seconds }.sorted()
            val median = sorted[games / 2]
            val winMedian = results.filter { it.won }.map { it.seconds }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }
            println("BOSS ${boss.number} ${boss.name}: player wins $wins/$games, median fight ${median.toInt()} s, median win ${winMedian.toInt()} s")
            rates.add(wins / games.toFloat())
            checks.add {
                assertTrue("${boss.name} fight too short: $median", median >= 45f)
                assertTrue("${boss.name} fight too long: $median", median <= 200f)
                assertTrue("${boss.name} too hard: $wins/$games", wins >= games * 0.2f)
            }
        }
        checks.forEach { it() }
        if (only != null) return
        assertTrue("the first boss should be the easiest", rates.first() >= rates.max() - 0.05f)
        for (c in Chapter.entries) {
            val bs = c.bosses
            if (bs.size < 2) continue
            assertTrue("${c.name}: the final should be harder than the first boss", rates[bs.last().ordinal] < rates[bs.first().ordinal])
        }
        // Each chapter starts harder than the last one's start (a smooth ramp).
        val firsts = Chapter.entries.mapNotNull { it.bosses.firstOrNull() }.map { rates[it.ordinal] }
        for (i in 1 until firsts.size) assertTrue("chapter ${i + 1} should start harder than chapter $i", firsts[i] <= firsts[i - 1] + 0.05f)
    }

    @Test
    fun easyModeIsEasier() {
        for (boss in listOf(Boss.DRAGON, Boss.SHADOW_LORD)) {
            val normal = (0 until 20).count { fight(boss, it * 31).won }
            val easy = (0 until 20).count { fight(boss, it * 31, difficulty = BossDifficulty.EASY).won }
            println("EASY ${boss.name}: normal $normal/20, easy $easy/20")
            assertTrue("${boss.name}: easy mode should win more", easy > normal)
        }
    }
}
