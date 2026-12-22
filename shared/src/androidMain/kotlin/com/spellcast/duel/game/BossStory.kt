package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr

/**
 * The story of the journey: the shattered Prism, an opening for every world, and for every boss
 * where it came from and why it has to be beaten. Shown before a fight and in the bestiary.
 */
object BossStory {
    val prologue: String get() = tr(R.string.story_prologue)

    /** The opening of [c] (the world intro card). */
    fun chapter(c: Chapter): String = tr(when (c) {
        Chapter.ELEMENTS -> R.string.story_ch_elements
        Chapter.SHADOWS -> R.string.story_ch_shadows
        Chapter.FROZEN -> R.string.story_ch_frozen
        Chapter.TIME -> R.string.story_ch_time
        Chapter.CHAOS -> R.string.story_ch_chaos
        Chapter.FOREST -> R.string.story_ch_forest
        Chapter.DEPTHS -> R.string.story_ch_depths
        Chapter.SKY_CITY -> R.string.story_ch_sky
        Chapter.STARS -> R.string.story_ch_stars
        Chapter.CLOCKWORK -> R.string.story_ch_clockwork
        Chapter.CRYSTAL -> R.string.story_ch_crystal
        Chapter.CIRCUS -> R.string.story_ch_circus
        Chapter.DREAMS -> R.string.story_ch_dreams
        Chapter.GATE -> R.string.story_ch_gate
    })

    /** Where [b] came from. */
    fun backstory(b: Boss): String = tr(when (b) {
        Boss.FIRE_APPRENTICE -> R.string.story_fire_apprentice_back
        Boss.ICE_WITCH -> R.string.story_ice_witch_back
        Boss.LIGHTNING_LORD -> R.string.story_lightning_lord_back
        Boss.MIRROR_SPIRIT -> R.string.story_mirror_spirit_back
        Boss.NECROMANCER -> R.string.story_necromancer_back
        Boss.DRAGON -> R.string.story_dragon_back
        Boss.SHADOW_THIEF -> R.string.story_shadow_thief_back
        Boss.PUPPETEER -> R.string.story_puppeteer_back
        Boss.ILLUSIONIST -> R.string.story_illusionist_back
        Boss.VAMPIRE -> R.string.story_vampire_back
        Boss.BAT_KING -> R.string.story_bat_king_back
        Boss.SHADOW_LORD -> R.string.story_shadow_lord_back
        Boss.SNOW_GIANT -> R.string.story_snow_giant_back
        Boss.STORM_SPIRIT -> R.string.story_storm_spirit_back
        Boss.FROST_WOLF -> R.string.story_frost_wolf_back
        Boss.ICE_QUEEN -> R.string.story_ice_queen_back
        Boss.ICE_GOLEM -> R.string.story_ice_golem_back
        Boss.FROZEN_KRAKEN -> R.string.story_frozen_kraken_back
        Boss.SAND_GUARDIAN -> R.string.story_sand_guardian_back
        Boss.MIRROR_DEMON -> R.string.story_mirror_demon_back
        Boss.TIME_WIZARD -> R.string.story_time_wizard_back
        Boss.MUMMY -> R.string.story_mummy_back
        Boss.GIANT_SCORPION -> R.string.story_giant_scorpion_back
        Boss.PHARAOH -> R.string.story_pharaoh_back
        Boss.LAVA_DEMON -> R.string.story_lava_demon_back
        Boss.TWINS -> R.string.story_twins_back
        Boss.SPELL_MIMIC -> R.string.story_spell_mimic_back
        Boss.BLIND_PROPHET -> R.string.story_blind_prophet_back
        Boss.DEATH_KNIGHT -> R.string.story_death_knight_back
        Boss.CHAOS_GOD -> R.string.story_chaos_god_back
        Boss.DRYAD -> R.string.story_dryad_back
        Boss.GHOST_HUNTER -> R.string.story_ghost_hunter_back
        Boss.SPIDER_QUEEN -> R.string.story_spider_queen_back
        Boss.SHAMAN -> R.string.story_shaman_back
        Boss.ANCIENT_TREANT -> R.string.story_ancient_treant_back
        Boss.FOREST_SPIRIT -> R.string.story_forest_spirit_back
        Boss.SIREN -> R.string.story_siren_back
        Boss.GHOST_PIRATE -> R.string.story_ghost_pirate_back
        Boss.ELECTRIC_JELLYFISH -> R.string.story_electric_jellyfish_back
        Boss.CRAB_KING -> R.string.story_crab_king_back
        Boss.MAELSTROM -> R.string.story_maelstrom_back
        Boss.LEVIATHAN -> R.string.story_leviathan_back
        Boss.ARCANE_ENGINEER -> R.string.story_arcane_engineer_back
        Boss.RUNE_GOLEM -> R.string.story_rune_golem_back
        Boss.GRIFFIN -> R.string.story_griffin_back
        Boss.ALCHEMIST -> R.string.story_alchemist_back
        Boss.GATEKEEPER -> R.string.story_gatekeeper_back
        Boss.SKY_KING -> R.string.story_sky_king_back
        Boss.COSMIC_DEVOURER -> R.string.story_cosmic_devourer_back
        Boss.VOID_ORACLE -> R.string.story_void_oracle_back
        Boss.DARK_DOPPELGANGER -> R.string.story_dark_doppelganger_back
        Boss.CHRONOMANCER -> R.string.story_chronomancer_back
        Boss.NEWBORN_STAR -> R.string.story_newborn_star_back
        Boss.THE_VOID -> R.string.story_the_void_back
        Boss.MEGA_TITAN -> R.string.story_mega_titan_back
        Boss.MEGA_NIGHT -> R.string.story_mega_night_back
        Boss.MEGA_WINTER -> R.string.story_mega_winter_back
        Boss.MEGA_SPHINX -> R.string.story_mega_sphinx_back
        Boss.MEGA_HEART -> R.string.story_mega_heart_back
        Boss.MEGA_WORLD_TREE -> R.string.story_mega_world_tree_back
        Boss.MEGA_SERPENT -> R.string.story_mega_serpent_back
        Boss.MEGA_COLOSSUS -> R.string.story_mega_colossus_back
        Boss.MEGA_TWILIGHT -> R.string.story_mega_twilight_back
        Boss.TINKER -> R.string.story_tinker_back
        Boss.STEAM_GOLEM -> R.string.story_steam_golem_back
        Boss.MUSIC_BOX -> R.string.story_music_box_back
        Boss.FORGEMASTER -> R.string.story_forgemaster_back
        Boss.CUCKOO_OWL -> R.string.story_cuckoo_back
        Boss.GRAND_CLOCKMAKER -> R.string.story_clockmaker_back
        Boss.MEGA_CLOCKWORK -> R.string.story_mega_clockwork_back
        Boss.MINE_MOLE -> R.string.story_mole_back
        Boss.RESONANT_GOLEM -> R.string.story_resonant_golem_back
        Boss.PRISM_FAIRY -> R.string.story_prism_fairy_back
        Boss.CRYSTAL_WITCH -> R.string.story_crystal_witch_back
        Boss.SHARD_LORD -> R.string.story_shard_lord_back
        Boss.CRYSTAL_DRAGON -> R.string.story_crystal_dragon_back
        Boss.MEGA_CRYSTAL -> R.string.story_mega_crystal_back
        Boss.TIGHTROPE_WALKER -> R.string.story_tightrope_back
        Boss.FIRE_EATER -> R.string.story_fire_eater_back
        Boss.BALLOON_CLOWN -> R.string.story_balloon_clown_back
        Boss.STRONGMAN -> R.string.story_strongman_back
        Boss.KNIFE_THROWER -> R.string.story_knife_thrower_back
        Boss.RINGMASTER -> R.string.story_ringmaster_back
        Boss.MEGA_CIRCUS -> R.string.story_mega_circus_back
        Boss.SANDMAN -> R.string.story_sandman_back
        Boss.SHEPHERDESS -> R.string.story_shepherdess_back
        Boss.GIANT_TEDDY -> R.string.story_teddy_back
        Boss.DAY_NIGHT_DANCER -> R.string.story_day_night_back
        Boss.UNDER_BED -> R.string.story_under_bed_back
        Boss.NIGHTMARE_KING -> R.string.story_nightmare_king_back
        Boss.MEGA_DREAM -> R.string.story_mega_dream_back
        Boss.STAR_WEAVER -> R.string.story_weaver_back
        Boss.CELESTIAL_ARCHER -> R.string.story_archer_back
        Boss.SCALES_JUDGE -> R.string.story_judge_back
        Boss.NOVA -> R.string.story_nova_back
        Boss.GATE_GUARDIAN -> R.string.story_guardian_back
        Boss.ARCHON -> R.string.story_archon_back
        Boss.MEGA_STAR -> R.string.story_mega_star_back
    })

    /** Why the player has to beat [b]. */
    fun reason(b: Boss): String = tr(when (b) {
        Boss.FIRE_APPRENTICE -> R.string.story_fire_apprentice_why
        Boss.ICE_WITCH -> R.string.story_ice_witch_why
        Boss.LIGHTNING_LORD -> R.string.story_lightning_lord_why
        Boss.MIRROR_SPIRIT -> R.string.story_mirror_spirit_why
        Boss.NECROMANCER -> R.string.story_necromancer_why
        Boss.DRAGON -> R.string.story_dragon_why
        Boss.SHADOW_THIEF -> R.string.story_shadow_thief_why
        Boss.PUPPETEER -> R.string.story_puppeteer_why
        Boss.ILLUSIONIST -> R.string.story_illusionist_why
        Boss.VAMPIRE -> R.string.story_vampire_why
        Boss.BAT_KING -> R.string.story_bat_king_why
        Boss.SHADOW_LORD -> R.string.story_shadow_lord_why
        Boss.SNOW_GIANT -> R.string.story_snow_giant_why
        Boss.STORM_SPIRIT -> R.string.story_storm_spirit_why
        Boss.FROST_WOLF -> R.string.story_frost_wolf_why
        Boss.ICE_QUEEN -> R.string.story_ice_queen_why
        Boss.ICE_GOLEM -> R.string.story_ice_golem_why
        Boss.FROZEN_KRAKEN -> R.string.story_frozen_kraken_why
        Boss.SAND_GUARDIAN -> R.string.story_sand_guardian_why
        Boss.MIRROR_DEMON -> R.string.story_mirror_demon_why
        Boss.TIME_WIZARD -> R.string.story_time_wizard_why
        Boss.MUMMY -> R.string.story_mummy_why
        Boss.GIANT_SCORPION -> R.string.story_giant_scorpion_why
        Boss.PHARAOH -> R.string.story_pharaoh_why
        Boss.LAVA_DEMON -> R.string.story_lava_demon_why
        Boss.TWINS -> R.string.story_twins_why
        Boss.SPELL_MIMIC -> R.string.story_spell_mimic_why
        Boss.BLIND_PROPHET -> R.string.story_blind_prophet_why
        Boss.DEATH_KNIGHT -> R.string.story_death_knight_why
        Boss.CHAOS_GOD -> R.string.story_chaos_god_why
        Boss.DRYAD -> R.string.story_dryad_why
        Boss.GHOST_HUNTER -> R.string.story_ghost_hunter_why
        Boss.SPIDER_QUEEN -> R.string.story_spider_queen_why
        Boss.SHAMAN -> R.string.story_shaman_why
        Boss.ANCIENT_TREANT -> R.string.story_ancient_treant_why
        Boss.FOREST_SPIRIT -> R.string.story_forest_spirit_why
        Boss.SIREN -> R.string.story_siren_why
        Boss.GHOST_PIRATE -> R.string.story_ghost_pirate_why
        Boss.ELECTRIC_JELLYFISH -> R.string.story_electric_jellyfish_why
        Boss.CRAB_KING -> R.string.story_crab_king_why
        Boss.MAELSTROM -> R.string.story_maelstrom_why
        Boss.LEVIATHAN -> R.string.story_leviathan_why
        Boss.ARCANE_ENGINEER -> R.string.story_arcane_engineer_why
        Boss.RUNE_GOLEM -> R.string.story_rune_golem_why
        Boss.GRIFFIN -> R.string.story_griffin_why
        Boss.ALCHEMIST -> R.string.story_alchemist_why
        Boss.GATEKEEPER -> R.string.story_gatekeeper_why
        Boss.SKY_KING -> R.string.story_sky_king_why
        Boss.COSMIC_DEVOURER -> R.string.story_cosmic_devourer_why
        Boss.VOID_ORACLE -> R.string.story_void_oracle_why
        Boss.DARK_DOPPELGANGER -> R.string.story_dark_doppelganger_why
        Boss.CHRONOMANCER -> R.string.story_chronomancer_why
        Boss.NEWBORN_STAR -> R.string.story_newborn_star_why
        Boss.THE_VOID -> R.string.story_the_void_why
        Boss.MEGA_TITAN -> R.string.story_mega_titan_why
        Boss.MEGA_NIGHT -> R.string.story_mega_night_why
        Boss.MEGA_WINTER -> R.string.story_mega_winter_why
        Boss.MEGA_SPHINX -> R.string.story_mega_sphinx_why
        Boss.MEGA_HEART -> R.string.story_mega_heart_why
        Boss.MEGA_WORLD_TREE -> R.string.story_mega_world_tree_why
        Boss.MEGA_SERPENT -> R.string.story_mega_serpent_why
        Boss.MEGA_COLOSSUS -> R.string.story_mega_colossus_why
        Boss.MEGA_TWILIGHT -> R.string.story_mega_twilight_why
        Boss.TINKER -> R.string.story_tinker_why
        Boss.STEAM_GOLEM -> R.string.story_steam_golem_why
        Boss.MUSIC_BOX -> R.string.story_music_box_why
        Boss.FORGEMASTER -> R.string.story_forgemaster_why
        Boss.CUCKOO_OWL -> R.string.story_cuckoo_why
        Boss.GRAND_CLOCKMAKER -> R.string.story_clockmaker_why
        Boss.MEGA_CLOCKWORK -> R.string.story_mega_clockwork_why
        Boss.MINE_MOLE -> R.string.story_mole_why
        Boss.RESONANT_GOLEM -> R.string.story_resonant_golem_why
        Boss.PRISM_FAIRY -> R.string.story_prism_fairy_why
        Boss.CRYSTAL_WITCH -> R.string.story_crystal_witch_why
        Boss.SHARD_LORD -> R.string.story_shard_lord_why
        Boss.CRYSTAL_DRAGON -> R.string.story_crystal_dragon_why
        Boss.MEGA_CRYSTAL -> R.string.story_mega_crystal_why
        Boss.TIGHTROPE_WALKER -> R.string.story_tightrope_why
        Boss.FIRE_EATER -> R.string.story_fire_eater_why
        Boss.BALLOON_CLOWN -> R.string.story_balloon_clown_why
        Boss.STRONGMAN -> R.string.story_strongman_why
        Boss.KNIFE_THROWER -> R.string.story_knife_thrower_why
        Boss.RINGMASTER -> R.string.story_ringmaster_why
        Boss.MEGA_CIRCUS -> R.string.story_mega_circus_why
        Boss.SANDMAN -> R.string.story_sandman_why
        Boss.SHEPHERDESS -> R.string.story_shepherdess_why
        Boss.GIANT_TEDDY -> R.string.story_teddy_why
        Boss.DAY_NIGHT_DANCER -> R.string.story_day_night_why
        Boss.UNDER_BED -> R.string.story_under_bed_why
        Boss.NIGHTMARE_KING -> R.string.story_nightmare_king_why
        Boss.MEGA_DREAM -> R.string.story_mega_dream_why
        Boss.STAR_WEAVER -> R.string.story_weaver_why
        Boss.CELESTIAL_ARCHER -> R.string.story_archer_why
        Boss.SCALES_JUDGE -> R.string.story_judge_why
        Boss.NOVA -> R.string.story_nova_why
        Boss.GATE_GUARDIAN -> R.string.story_guardian_why
        Boss.ARCHON -> R.string.story_archon_why
        Boss.MEGA_STAR -> R.string.story_mega_star_why
    })
}
