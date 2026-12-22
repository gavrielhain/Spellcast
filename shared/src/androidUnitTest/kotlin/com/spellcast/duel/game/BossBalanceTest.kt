package com.spellcast.duel.game

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/**
 * Simulates a human-ish player against every boss and checks that fights last roughly 1-3
 * minutes and that difficulty ramps up. The simulated player casts every 1.4-2.4 s (85% of
 * shapes recognized), shields about half the normal attacks and most telegraphed big attacks,
 * mostly respects the boss mechanics (waits out the mirror, uses lightning vs the flying
 * dragon, aims at skulls) and heals when low.
 */
class BossBalanceTest {
    @org.junit.After fun resetRandom() { GameRandom.source = Random.Default }

    private fun fight(
        boss: Boss, seed: Int, skill: Float = 1f, difficulty: BossDifficulty = BossDifficulty.NORMAL,
        upgrades: UpgradeSet = UpgradeSet.NONE,
    ) = BalanceSim.fight(boss, seed, skill, difficulty, upgrades)

    @Test
    fun fightsLastOneToThreeMinutesAndRampUp() {
        // -DbossBalance.noSig=1 compares with the bosses' signature attacks turned off.
        BossBrain.signaturesOn = System.getProperty("bossBalance.noSig") == null
        val rates = ArrayList<Float>()
        val checks = ArrayList<() -> Unit>()
        val only = System.getProperty("bossBalance.only")?.split(",")?.toSet()
        for (boss in Boss.campaign) {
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
            assertTrue("${c.name}: the final should be harder than the first boss", rates[bs.last().index] < rates[bs.first().index])
        }
        // Each chapter starts no easier than the last one's start (a smooth ramp). With 40 games a
        // win rate wobbles by about 0.08 between runs, so two of them need a margin of 0.15.
        val firsts = Chapter.entries.mapNotNull { it.bosses.firstOrNull() }.map { rates[it.index] }
        for (i in 1 until firsts.size) assertTrue("chapter ${i + 1} should start harder than chapter $i", firsts[i] <= firsts[i - 1] + 0.15f)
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

    /**
     * The campaign is balanced without upgrades (see [fightsLastOneToThreeMinutesAndRampUp]); Hard
     * Mode assumes some: it is clearly harder than normal without them, and they clearly help.
     */
    @Test
    fun hardModeAssumesSomeUpgrades() {
        // A moderate amount: 25 levels over the five spells the simulated player uses.
        val some = spread(25)
        val boss = Boss.ICE_WITCH
        val normal = (0 until 20).count { fight(boss, it * 37).won }
        val hardBare = (0 until 20).count { fight(boss, it * 37, difficulty = BossDifficulty.HARD).won }
        val hardUp = (0 until 20).count { fight(boss, it * 37, difficulty = BossDifficulty.HARD, upgrades = some).won }
        println("HARD ${boss.name}: normal $normal/20, hard $hardBare/20, hard with upgrades $hardUp/20")
        assertTrue("Hard Mode without upgrades should be harder", hardBare < normal)
        assertTrue("upgrades should clearly help in Hard Mode", hardUp >= hardBare + 4)
        // A chapter final with upgrades: normal mode gets clearly easier.
        val finalBare = (0 until 20).count { fight(Boss.SHADOW_LORD, it * 37).won }
        val finalUp = (0 until 20).count { fight(Boss.SHADOW_LORD, it * 37, upgrades = some).won }
        println("UPGRADES SHADOW_LORD: $finalBare/20 -> $finalUp/20")
        assertTrue("upgrades should help against a final", finalUp > finalBare)
    }

    /** Mega bosses: 15-25% wins without upgrades, 3-6 minute fights (a margin for the 20-game wobble). */
    @Test
    fun megaBossesAreHardButWinnable() {
        val only = System.getProperty("bossBalance.only")?.split(",")?.toSet()
        val checks = ArrayList<() -> Unit>()
        for (boss in Boss.megas) {
            if (only != null && boss.name !in only) continue
            val games = 30
            val results = (0 until games).map { fight(boss, it * 13 + boss.ordinal) }
            val wins = results.count { it.won }
            val median = results.map { it.seconds }.sorted()[games / 2]
            val winMedian = results.filter { it.won }.map { it.seconds }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }
            val left = results.filter { !it.won }.map { it.bossLeft }.average()
            val phases = results.groupingBy { it.phase }.eachCount().toSortedMap()
            println("MEGA ${boss.name}: player wins $wins/$games, median fight ${median.toInt()} s, median win ${winMedian.toInt()} s, boss left ${"%.2f".format(left)}, phases $phases")
            checks.add {
                assertTrue("${boss.name} too easy: $wins/$games", wins <= games * 0.32f)
                assertTrue("${boss.name} too hard: $wins/$games", wins >= games * 0.1f)
                assertTrue("${boss.name} fight too short: $median", median >= 150f)
                assertTrue("${boss.name} fight too long: $median", median <= 400f)
            }
        }
        checks.forEach { it() }
    }

    /**
     * Upgrades spread over the five spells the simulated player uses (fireball, ice, lightning,
     * shield, heal), [total] levels in all.
     */
    private fun spread(total: Int): UpgradeSet {
        val used = listOf(Spell.FIREBALL, Spell.ICE, Spell.LIGHTNING, Spell.SHIELD, Spell.HEAL)
        return UpgradeSet(used.withIndex().associate { (i, s) -> s to total / used.size + if (i < total % used.size) 1 else 0 })
    }

    private fun wins(boss: Boss, games: Int, total: Int, difficulty: BossDifficulty = BossDifficulty.NORMAL, skill: Float = 1f) =
        (0 until games).count { fight(boss, it * 23 + boss.ordinal, skill, difficulty, spread(total)).won }

    /**
     * The campaign at 0, 10, 25, 50 and 100 total upgrade levels: upgrades always help, but even a
     * heavily upgraded wizard still has to play well against chapter finals, Hard Mode and the
     * mega bosses, and those two expect a moderate amount of upgrades.
     */
    @Test
    fun upgradeLevelsHelpButNeverTrivialize() {
        val levels = listOf(0, 10, 25, 50, 100)
        val only = System.getProperty("bossBalance.only")?.split(",")?.toSet()
        System.getProperty("bossBalance.adapt")?.split(",")?.let { BossBrain.ADAPT_HP = it[0].toFloat(); BossBrain.ADAPT_DAMAGE = it[1].toFloat() }
        val checks = ArrayList<() -> Unit>()
        val games = 20
        fun row(label: String, boss: Boss, difficulty: BossDifficulty, skill: Float = 1f): List<Int> {
            val r = levels.map { wins(boss, games, it, difficulty, skill) }
            println("SWEEP $label ${boss.name}: " + levels.zip(r).joinToString("  ") { (l, w) -> "$l→$w/$games" })
            return r
        }
        for (c in Chapter.entries) {
            val final = c.bosses.lastOrNull() ?: continue
            if (only != null && final.name !in only) continue
            val r = row("FINAL", final, BossDifficulty.NORMAL)
            val sloppy = wins(final, games, 100, skill = 0.6f)
            println("SWEEP SLOPPY ${final.name}: 100→$sloppy/$games")
            checks.add {
                assertTrue("${final.name}: upgrades should help ($r)", r[3] > r[0])
                assertTrue("${final.name}: 100 levels must not make it trivial ($r)", r[4] <= games * 0.9f)
                assertTrue("${final.name}: careless play with 100 levels still loses sometimes ($sloppy)", sloppy <= games * 0.85f)
            }
        }
        for (boss in listOf(Boss.ICE_WITCH, Chapter.entries[4].bosses[1])) {
            if (only != null && boss.name !in only) continue
            val r = row("HARD", boss, BossDifficulty.HARD)
            checks.add {
                assertTrue("${boss.name} Hard Mode expects upgrades ($r)", r[2] >= r[0] + 3)
                assertTrue("${boss.name} Hard Mode with 25 levels is winnable ($r)", r[2] >= games * 0.25f)
                assertTrue("${boss.name} Hard Mode stays hard with 100 levels ($r)", r[4] <= games * 0.85f)
            }
        }
        for (boss in Boss.megas) {
            if (only != null && boss.name !in only) continue
            val r = row("MEGA", boss, BossDifficulty.NORMAL)
            checks.add {
                assertTrue("${boss.name}: mega bosses expect upgrades ($r)", r[2] >= r[0] + 2)
                assertTrue("${boss.name}: still a fight with 100 levels ($r)", r[4] <= games * 0.85f)
            }
        }
        checks.forEach { it() }
    }
}
