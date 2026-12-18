package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Tweak
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.HandTracker
import com.spellcast.duel.game.CastingSetup

/**
 * Every spell, combo, triple combo, boss attack and sound on demand, against a target (or a
 * boss) that never falls, with no fight to win or lose. Nothing here is saved or rewarded.
 */
@Composable
fun EffectsLabScreen(profile: Profile, boss: Boss?, onExit: () -> Unit, onPickBoss: (Boss?) -> Unit) {
    val context = LocalContext.current
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    val engine = remember(boss) {
        DuelEngine(
            Wizard(profile.name, profile.robeColor, profile.glowColor, com.spellcast.duel.data.Progression.MAX_LEVEL, profile.gear, profile.spellPalette),
            if (boss != null) Wizard(boss.hebrewName, boss.robe, boss.glow, 10) else Wizard("🎯", 0xFF3A3A48.toInt(), 0xFFFFC040.toInt(), 10),
        ).also {
            it.me.tweak = Tweak(noHpLoss = true, freeMana = true)
            it.foe.tweak = Tweak(noHpLoss = true, freeMana = true)
        }
    }
    val brain = remember(boss) { boss?.let { BossBrain(engine, it) } }
    val scene = remember(boss) {
        duelScene(context, engine, brain, casting, profile, null, spellLevel = com.spellcast.duel.data.Progression.MAX_LEVEL,
            arena = boss?.let { com.spellcast.duel.game.Arena.forBoss(it) } ?: profile.arena)
    }
    fun ready() {
        val me = engine.me
        me.cooldowns.fill(0f); me.comboCooldowns.fill(0f); me.usedTriples.clear()
        me.mana = me.maxMana
    }
    fun cast(s: Spell) { ready(); engine.castLocal(s, true) }
    fun combo(c: Combo) {
        // The spells one after another inside the combo window, as a player would draw them.
        ready()
        engine.me.lastSpell = null; engine.me.prevSpell = null
        c.spells.forEachIndexed { i, s -> engine.schedule(i * 0.3f) { engine.me.cooldowns.fill(0f); engine.me.mana = engine.me.maxMana; engine.castLocal(s, true) } }
    }
    DuelFrame(engine, scene, casting) {
        var tab by remember { mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize()) {
            Text(
                "✕", color = Color.White, fontSize = 20.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0x66000000)).clickable { onExit() }.padding(horizontal = 14.dp, vertical = 8.dp).testTag("fxExit"),
            )
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC0A0618)).padding(8.dp).testTag("fxPanel"),
            ) {
                val tabs = listOf(Lx.t(Lx.FX_SPELLS), Lx.t(Lx.FX_COMBOS), Lx.t(Lx.FX_TRIPLES), Lx.t(Lx.FX_BOSS), Lx.t(Lx.FX_SOUNDS))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEachIndexed { i, t -> XChip(t, if (i == tab) Palette.gold else Palette.violet, "fxTab_$i") { tab = i } }
                }
                Box(Modifier.fillMaxWidth().height(190.dp).padding(top = 6.dp)) {
                    when (tab) {
                        0 -> Grid(Spell.entries, { it.hebrewName }, { Color(it.color) }, "fxSpell") { cast(it) }
                        1 -> Grid(Combo.pairs, { it.hebrewName }, { Color(it.color) }, "fxCombo") { combo(it) }
                        2 -> Grid(Combo.triples, { it.hebrewName }, { Color(it.color) }, "fxTriple") { combo(it) }
                        3 -> Column(Modifier.fillMaxSize()) {
                            if (brain != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                                XChip("⚔ " + Lx.t(Lx.FX_ATTACK), Palette.red, "fxAttack") { brain.attackNow() }
                                XChip("☄ " + Lx.t(Lx.FX_SPECIAL), Palette.red, "fxSpecial") { brain.specialWithin(0.05f) }
                            }
                            val choices: List<Boss?> = listOf(null) + Boss.campaign + Boss.megas
                            Grid(choices, { it?.hebrewName ?: Lx.t(Lx.FX_TARGET) }, { b -> if (b == boss) Palette.gold else Color(b?.theme ?: 0xFF8888AA.toInt()) }, "fxBoss") { onPickBoss(it) }
                        }
                        else -> Grid(Sfx.entries, { it.name.lowercase().replace('_', ' ') }, { Palette.cyan }, "fxSound") { SoundEngine.play(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> Grid(items: List<T>, label: (T) -> String, color: (T) -> Color, tag: String, onClick: (T) -> Unit) {
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        items(items) { item ->
            val c = color(item).copy(alpha = 1f)
            Text(
                label(item), color = Color.White, fontSize = 12.sp, maxLines = 2, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.35f))
                    .clickable { onClick(item) }.padding(horizontal = 6.dp, vertical = 8.dp).testTag(tag),
            )
        }
    }
}
