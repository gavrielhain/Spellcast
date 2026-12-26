package com.spellcast.duel.fx.scenery

import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter

/**
 * Where a fight takes place, as far as the eye can see: the five arenas and the fourteen worlds of the
 * campaign, plus the backdrops of the menus. (The [Arena] still decides the sound, the tint of the
 * spells and what is saved and sent to other players.)
 */
enum class Place {
    TOWER, CAVE, LIBRARY, VOLCANO, SKY,
    VALLEY, SHADOWS, FROZEN, DESERT, CHAOS, FOREST, DEPTHS, SKY_CITY, STARS, CLOCKWORK, CRYSTAL, CIRCUS, DREAMS, GATE,
    MENU, MAP, SHOP, WARDROBE, SPELLBOOK;

    companion object {
        fun of(a: Arena): Place = when (a) {
            Arena.TOWER -> TOWER; Arena.CAVE -> CAVE; Arena.LIBRARY -> LIBRARY; Arena.VOLCANO -> VOLCANO; Arena.SKY -> SKY
        }

        fun of(c: Chapter): Place = when (c) {
            Chapter.ELEMENTS -> VALLEY; Chapter.SHADOWS -> SHADOWS; Chapter.FROZEN -> FROZEN; Chapter.TIME -> DESERT
            Chapter.CHAOS -> CHAOS; Chapter.FOREST -> FOREST; Chapter.DEPTHS -> DEPTHS; Chapter.SKY_CITY -> SKY_CITY
            Chapter.STARS -> STARS; Chapter.CLOCKWORK -> CLOCKWORK; Chapter.CRYSTAL -> CRYSTAL; Chapter.CIRCUS -> CIRCUS
            Chapter.DREAMS -> DREAMS; Chapter.GATE -> GATE
        }

        fun of(b: Boss): Place = of(b.chapter)
    }
}

/** Which version of a place: an ordinary fight, a boss's (its color burns in the lights), or the mega boss's own. */
internal class Look(val boss: Boolean, val mega: Boolean, val accent: Int) {
    val key get() = (if (mega) 2 else if (boss) 1 else 0) * 31 + (if (boss) accent else 0)
}

/**
 * Paints one place, back to front. Each function fills one depth layer; the brush comes with the
 * right haze and light for it. Living things are added with flame(), fog(), piece()... on the way.
 */
internal abstract class Scenery {
    /** Top, middle and bottom of the first quick picture, shown until the place is painted. */
    abstract fun dusk(v: Look): IntArray
    /** Light and air of the whole place. */
    abstract fun Ink.air(v: Look)
    abstract fun Ink.sky(v: Look)
    abstract fun Ink.far(v: Look)
    abstract fun Ink.mid(v: Look)
    abstract fun Ink.ground(v: Look)
    abstract fun Ink.near(v: Look)
    abstract fun Ink.front(v: Look)

    companion object {
        fun of(p: Place): Scenery = when (p) {
            Place.TOWER -> TowerPlace
            Place.CAVE -> CavePlace
            Place.LIBRARY -> LibraryPlace
            Place.VOLCANO -> VolcanoPlace
            Place.SKY -> SkyPlace
            Place.VALLEY -> ValleyPlace
            Place.SHADOWS -> ShadowsPlace
            Place.FROZEN -> FrozenPlace
            Place.DESERT -> DesertPlace
            Place.CHAOS -> ChaosPlace
            Place.FOREST -> ForestPlace
            Place.DEPTHS -> DepthsPlace
            Place.SKY_CITY -> SkyCityPlace
            Place.STARS -> StarsPlace
            Place.CLOCKWORK -> ClockworkPlace
            Place.CRYSTAL -> CrystalPlace
            Place.CIRCUS -> CircusPlace
            Place.DREAMS -> DreamsPlace
            Place.GATE -> GatePlace
            Place.MENU -> MenuPlace
            Place.MAP -> MapPlace
            Place.SHOP -> ShopPlace
            Place.WARDROBE -> WardrobePlace
            Place.SPELLBOOK -> SpellbookPlace
        }
    }
}
