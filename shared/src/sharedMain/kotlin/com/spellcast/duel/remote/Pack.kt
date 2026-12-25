package com.spellcast.duel.remote

import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.Progression
import com.spellcast.duel.data.Titles
import com.spellcast.duel.data.WizardColors
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.ColorEffect
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearItem
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.UpgradeSet

/**
 * Everything one gift code gives, in any combination. Items are kept by the keys the save uses:
 * [items] are owned things (gear "h3", characters "p5" and their color sets "p5v2", spell effects
 * "e1"), [colors] the special robe and glow colors ("robe8"), [opened] what [Opened] names (bosses,
 * chapters, modes, spells, titles).
 */
data class Pack(
    val coins: Long = 0,
    val points: Long = 0,
    val xp: Long = 0,
    /** Levels added, and a level to reach (never lowers anyone); both may be 0. */
    val addLevels: Int = 0,
    val toLevel: Int = 0,
    val items: Set<String> = emptySet(),
    val colors: Set<String> = emptySet(),
    val opened: Set<String> = emptySet(),
    /** Upgrade levels added to spells. */
    val upgrades: Map<Spell, Int> = emptyMap(),
    val message: String = "",
) {
    /** Nothing in it (a message alone is not a gift). */
    val isEmpty: Boolean get() = copy(message = "") == Pack()

    /** Both gifts' things together, with this one's amounts and message. */
    operator fun plus(o: Pack): Pack = copy(items = items + o.items, colors = colors + o.colors, opened = opened + o.opened)

    /** The rewards one by one, in the order they are shown. */
    fun rewards(): List<Reward> = buildList {
        if (coins > 0) add(Reward.Coins(coins))
        if (points > 0) add(Reward.Points(points))
        if (xp > 0) add(Reward.Xp(xp))
        if (addLevels > 0) add(Reward.AddLevels(addLevels))
        if (toLevel > 1) add(Reward.ToLevel(toLevel))
        for (h in Hero.entries) {
            if (h.key in items) add(Reward.Character(h, 0))
            for (v in h.palettes.indices) if (h.variantKey(v) in items) add(Reward.Character(h, v))
        }
        // The big ones first: whole skins, then the pieces.
        for (g in Gear.every.sortedBy { if (it.slot == GearSlot.SKIN) 0 else 1 }) if (g.key in items) add(Reward.Item(g))
        for (e in ColorEffect.entries) if (e.ownedKey in items) add(Reward.Effect(e))
        for (c in WizardColors.unlockOrder + megaGlows) if (c in colors) add(Reward.Color(c))
        for (s in Spell.entries) if (Opened.spell(s) in opened) add(Reward.SpellOpen(s))
        for (s in Spell.entries) upgrades[s]?.let { if (it > 0) add(Reward.Upgrade(s, it)) }
        for (m in Opened.modes) if (m in opened) add(Reward.Mode(m))
        for (c in Chapter.entries) if (Opened.chapter(c) in opened) add(Reward.World(c))
        for (b in Boss.campaign + Boss.megas) if (Opened.boss(b) in opened) add(Reward.BossOpen(b))
        for (t in Titles.all) if (Opened.title(t) in opened) add(Reward.Title(t))
    }

    /** Whether [r] is in it (for amounts and upgrades: any number of them). */
    fun has(r: Reward): Boolean = when (r) {
        is Reward.Coins -> coins > 0
        is Reward.Points -> points > 0
        is Reward.Xp -> xp > 0
        is Reward.AddLevels -> addLevels > 0
        is Reward.ToLevel -> toLevel > 1
        is Reward.Upgrade -> r.spell in upgrades
        is Reward.Color -> r.id in colors
        else -> keyOf(r) in items || keyOf(r) in opened
    }

    /** The same gift with [r] added or taken out. A character's color set brings the character with it. */
    fun with(r: Reward, on: Boolean): Pack {
        fun Set<String>.set(vararg k: String) = if (on) this + k else this - k.first()
        return when (r) {
            is Reward.Coins -> copy(coins = if (on) r.amount else 0)
            is Reward.Points -> copy(points = if (on) r.amount else 0)
            is Reward.Xp -> copy(xp = if (on) r.amount else 0)
            is Reward.AddLevels -> copy(addLevels = if (on) r.levels else 0)
            is Reward.ToLevel -> copy(toLevel = if (on) r.level else 0)
            is Reward.Upgrade -> copy(upgrades = if (on) upgrades + (r.spell to r.levels) else upgrades - r.spell)
            is Reward.Color -> copy(colors = colors.set(r.id))
            is Reward.Character -> copy(items = if (r.variant > 0 && r.hero.key in allHeroKeys) items.set(r.hero.variantKey(r.variant), r.hero.key) else items.set(keyOf(r)))
            is Reward.Item, is Reward.Effect -> copy(items = items.set(keyOf(r)))
            else -> copy(opened = opened.set(keyOf(r)))
        }
    }

    companion object {
        private fun keyOf(r: Reward): String = when (r) {
            is Reward.Item -> r.item.key
            is Reward.Character -> if (r.variant == 0) r.hero.key else r.hero.variantKey(r.variant)
            is Reward.Effect -> r.effect.ownedKey ?: ""
            is Reward.SpellOpen -> Opened.spell(r.spell)
            is Reward.World -> Opened.chapter(r.chapter)
            is Reward.BossOpen -> Opened.boss(r.boss)
            is Reward.Mode -> r.id
            is Reward.Title -> Opened.title(r.title)
            else -> ""
        }

        /** Every skin and character with all its colors. */
        val skins: Pack get() = Pack(items = (allGear.filter { it.slot == GearSlot.SKIN }.map { it.key } + allHeroKeys).toSet())
        val spells: Pack get() = Pack(opened = Spell.entries.map { Opened.spell(it) }.toSet())
        /** Everything there is to own or open (no amounts). */
        val everything: Pack get() = Pack(items = (allGear.map { it.key } + allHeroKeys + allEffects.mapNotNull { it.ownedKey }).toSet(), colors = allColors.toSet(), opened = Opened.everything)

        const val MAX_MESSAGE = 200
        private val megaGlows: List<String> get() = Boss.megas.mapNotNull { WizardColors.megaGlowIndex(it) }.map { "glow$it" }

        /** What can be given: everything but the free items (everyone has them) and the hidden ones. */
        private fun giveable(u: GearUnlock) = u != GearUnlock.Free && u != GearUnlock.Hidden
        val allGear: List<GearItem> get() = Gear.every.filter { giveable(it.unlock) }
        val allHeroes: List<Hero> get() = Hero.entries.filter { it != Hero.CLASSIC && it.unlock != GearUnlock.Hidden }
        /** Every character and color set as item keys. */
        val allHeroKeys: List<String> get() = allHeroes.flatMap { h -> listOfNotNull(h.key.takeIf { giveable(h.unlock) }) + h.palettes.indices.filter { giveable(h.palettes[it].unlock) }.map { h.variantKey(it) } }
        val allEffects: List<ColorEffect> get() = ColorEffect.entries.filter { it != ColorEffect.NONE }
        val allColors: List<String> get() = WizardColors.unlockOrder + megaGlows
    }
}

/** One thing in a gift, as it is shown when the gift opens. */
sealed class Reward {
    data class Coins(val amount: Long) : Reward()
    data class Points(val amount: Long) : Reward()
    data class Xp(val amount: Long) : Reward()
    data class AddLevels(val levels: Int) : Reward()
    data class ToLevel(val level: Int) : Reward()
    data class Item(val item: GearItem) : Reward()
    /** A character ([variant] 0) or one of its color sets. */
    data class Character(val hero: Hero, val variant: Int) : Reward()
    data class Effect(val effect: ColorEffect) : Reward()
    data class Color(val id: String) : Reward()
    data class SpellOpen(val spell: Spell) : Reward()
    data class Upgrade(val spell: Spell, val levels: Int) : Reward()
    data class World(val chapter: Chapter) : Reward()
    data class BossOpen(val boss: Boss) : Reward()
    data class Mode(val id: String) : Reward()
    data class Title(val title: Titles.Title) : Reward()

    /** Whether [p] already has it (it is skipped then; amounts always count). */
    fun owned(p: com.spellcast.duel.data.Profile): Boolean = when (this) {
        is Coins, is Points, is Xp -> false
        is AddLevels -> p.level >= Progression.MAX_LEVEL
        is ToLevel -> p.level >= level.coerceAtMost(Progression.MAX_LEVEL)
        is Item -> p.gearUnlocked(item)
        is Character -> if (variant == 0) p.heroUnlocked(hero) else p.heroVariantUnlocked(hero, variant)
        is Effect -> p.effectUnlocked(effect)
        is Color -> id.filter { it.isDigit() }.toInt().let { if (id.startsWith("robe")) p.robeUnlocked(it) else p.glowUnlocked(it) }
        is SpellOpen -> p.isUnlocked(spell)
        is Upgrade -> p.upgradeLevel(spell) >= UpgradeSet.MAX_LEVEL
        is World -> chapter.bosses.all { p.bossUnlocked(it) }
        is BossOpen -> p.bossUnlocked(boss)
        is Mode -> when (id) { Opened.HARD -> p.hardOpen; Opened.RUSH -> p.rushOpen; else -> p.megaRushOpen }
        is Title -> title in p.ownedTitles
    }
}

/**
 * [Pack] as bytes, small enough for a code people send each other: sections of (tag, length,
 * content). Lists of numbers are written as steps or as a bitmap, whichever is shorter. A section
 * or a number this version doesn't know is reported, so a newer gift asks for an update instead
 * of giving only half. Tags and numbers are in codes already sent: never change them.
 */
internal object PackBytes {
    private const val COINS = 1
    private const val POINTS = 2
    private const val XP = 3
    private const val ADD_LEVELS = 4
    private const val TO_LEVEL = 5
    private const val MESSAGE = 6
    private const val GEAR = 10 // + the slot's place in [slots]
    private const val HEROES = 20
    private const val VARIANTS = 21
    private const val EFFECTS = 22
    private const val ROBES = 23
    private const val GLOWS = 24
    private const val CHAPTERS = 30
    private const val BOSSES = 31
    private const val MEGAS = 32
    private const val MODES = 33
    private const val SPELLS = 34
    private const val UPGRADES = 35
    private const val TITLES = 36
    private val slots = listOf(GearSlot.HAT, GearSlot.ROBE, GearSlot.STAFF, GearSlot.AURA, GearSlot.TRAIL, GearSlot.VICTORY, GearSlot.THEME, GearSlot.SKIN)

    /** What was read: [newer] = there is something in it that this version doesn't have. */
    class Read(val pack: Pack, val newer: Boolean)

    fun write(p: Pack): ByteArray {
        val out = Out()
        fun number(tag: Int, n: Long) { if (n > 0) out.section(tag) { long(n) } }
        fun set(tag: Int, all: Collection<Int>) { if (all.isNotEmpty()) out.section(tag) { numbers(all) } }
        number(COINS, p.coins); number(POINTS, p.points); number(XP, p.xp)
        number(ADD_LEVELS, p.addLevels.toLong()); number(TO_LEVEL, p.toLevel.toLong())
        if (p.message.isNotBlank()) out.section(MESSAGE) { bytes(p.message.trim().take(Pack.MAX_MESSAGE).encodeToByteArray()) }
        for ((i, s) in slots.withIndex()) set(GEAR + i, Gear.every.filter { it.slot == s && it.key in p.items }.map { it.id })
        set(HEROES, Hero.entries.filter { it.key in p.items }.map { it.id })
        set(VARIANTS, Hero.entries.flatMap { h -> h.palettes.indices.filter { h.variantKey(it) in p.items }.map { h.id * 8 + it } })
        set(EFFECTS, ColorEffect.entries.filter { it.ownedKey in p.items }.map { it.id })
        fun colors(kind: String) = p.colors.filter { it.startsWith(kind) }.mapNotNull { it.removePrefix(kind).toIntOrNull() }
        set(ROBES, colors("robe")); set(GLOWS, colors("glow"))
        set(CHAPTERS, Chapter.entries.filter { Opened.chapter(it) in p.opened }.map { it.ordinal })
        set(BOSSES, Boss.campaign.filter { Opened.boss(it) in p.opened }.map { it.index })
        set(MEGAS, Boss.megas.filter { Opened.boss(it) in p.opened }.map { it.chapter.ordinal })
        set(MODES, Opened.modes.indices.filter { Opened.modes[it] in p.opened })
        set(SPELLS, Spell.entries.filter { Opened.spell(it) in p.opened }.map { it.id })
        val ups = p.upgrades.filterValues { it > 0 }
        if (ups.isNotEmpty()) out.section(UPGRADES) { for ((s, n) in ups.entries.sortedBy { it.key.id }) { int(s.id); int(n) } }
        set(TITLES, Titles.all.filter { Opened.title(it) in p.opened }.map { it.number })
        return out.done()
    }

    /** Null when [b] isn't a pack at all. */
    fun read(b: ByteArray): Read? = try {
        val r = In(b)
        var newer = false
        var p = Pack()
        while (r.more) {
            val tag = r.int()
            val s = In(r.bytes(r.int()))
            /** The keys of the section's numbers; a number without one is from a newer version. */
            fun keys(key: (Int) -> String?): Set<String> = s.numbers().mapNotNull { n -> key(n).also { if (it == null) newer = true } }.toSet()
            when (tag) {
                COINS -> p = p.copy(coins = s.long())
                POINTS -> p = p.copy(points = s.long())
                XP -> p = p.copy(xp = s.long())
                ADD_LEVELS -> p = p.copy(addLevels = s.int())
                TO_LEVEL -> p = p.copy(toLevel = s.int())
                MESSAGE -> p = p.copy(message = s.rest().decodeToString().take(Pack.MAX_MESSAGE))
                in GEAR until GEAR + slots.size -> {
                    val slot = slots[tag - GEAR]
                    val all = Gear.every.filter { it.slot == slot }.associateBy { it.id }
                    p = p.copy(items = p.items + keys { all[it]?.key })
                }
                HEROES -> p = p.copy(items = p.items + keys { n -> Hero.entries.firstOrNull { it.id == n }?.key })
                VARIANTS -> p = p.copy(items = p.items + keys { n -> Hero.entries.firstOrNull { it.id == n / 8 && n % 8 in it.palettes.indices }?.variantKey(n % 8) })
                EFFECTS -> p = p.copy(items = p.items + keys { n -> ColorEffect.entries.firstOrNull { it.id == n && n > 0 }?.ownedKey })
                ROBES -> p = p.copy(colors = p.colors + keys { n -> "robe$n".takeIf { n in WizardColors.allRobes.indices } })
                GLOWS -> p = p.copy(colors = p.colors + keys { n -> "glow$n".takeIf { n in WizardColors.allGlows.indices } })
                CHAPTERS -> p = p.copy(opened = p.opened + keys { Chapter.entries.getOrNull(it)?.let(Opened::chapter) })
                BOSSES -> p = p.copy(opened = p.opened + keys { Boss.campaign.getOrNull(it)?.let(Opened::boss) })
                MEGAS -> p = p.copy(opened = p.opened + keys { n -> Boss.megas.firstOrNull { it.chapter.ordinal == n }?.let(Opened::boss) })
                MODES -> p = p.copy(opened = p.opened + keys { Opened.modes.getOrNull(it) })
                SPELLS -> p = p.copy(opened = p.opened + keys { Spell.byId(it)?.let(Opened::spell) })
                UPGRADES -> {
                    val m = HashMap<Spell, Int>()
                    while (s.more) { val sp = Spell.byId(s.int()); val n = s.int(); if (sp == null) newer = true else m[sp] = n }
                    p = p.copy(upgrades = m)
                }
                TITLES -> p = p.copy(opened = p.opened + keys { Titles.byNumber(it)?.let(Opened::title) })
                else -> newer = true
            }
        }
        Read(p, newer)
    } catch (e: IllegalArgumentException) {
        null
    }

    /** Writes numbers seven bits at a time. */
    class Out {
        private var b = ByteArray(64)
        private var n = 0
        fun byte(v: Int) { if (n == b.size) b = b.copyOf(n * 2); b[n++] = v.toByte() }
        fun long(v: Long) { var x = v; while (x and 0x7FL.inv() != 0L) { byte((x.toInt() and 0x7F) or 0x80); x = x ushr 7 }; byte(x.toInt()) }
        fun int(v: Int) = long(v.toLong())
        fun bytes(a: ByteArray) { for (x in a) byte(x.toInt()) }
        fun numbers(all: Collection<Int>) {
            val sorted: List<Int> = all.distinct().sorted()
            val steps = Out().apply { byte(0); var last = -1; for (x in sorted) { int(x - last - 1); last = x } }.done()
            val bits = Out().apply { byte(1); val map = ByteArray(sorted.last() / 8 + 1); for (x in sorted) map[x / 8] = (map[x / 8].toInt() or (1 shl (x % 8))).toByte(); bytes(map) }.done()
            bytes(if (bits.size < steps.size) bits else steps)
        }
        fun section(tag: Int, f: Out.() -> Unit) { val s = Out().apply(f).done(); int(tag); int(s.size); bytes(s) }
        fun done(): ByteArray = b.copyOf(n)
    }

    /** Reads what [Out] wrote; anything that doesn't add up is an IllegalArgumentException. */
    class In(private val b: ByteArray) {
        var at = 0
            private set
        val more: Boolean get() = at < b.size
        fun byte(): Int { require(at < b.size); return b[at++].toInt() and 0xFF }
        fun long(): Long {
            var v = 0L
            for (shift in 0 until 63 step 7) { val x = byte(); v = v or ((x and 0x7F).toLong() shl shift); if (x and 0x80 == 0) return v }
            throw IllegalArgumentException("a number too long")
        }
        fun int(): Int { val v = long(); require(v in 0..Int.MAX_VALUE); return v.toInt() }
        fun bytes(n: Int): ByteArray { require(n <= b.size - at); return b.copyOfRange(at, at + n).also { at += n } }
        fun rest() = bytes(b.size - at)
        fun numbers(): List<Int> {
            val out = ArrayList<Int>()
            if (byte() == 0) { var last = -1; while (more) { val v = last + 1L + int(); require(v in 0..100_000); last = v.toInt(); out.add(last) } }
            else rest().forEachIndexed { i, x -> for (k in 0 until 8) if (x.toInt() and (1 shl k) != 0) out.add(i * 8 + k) }
            return out
        }
    }
}
