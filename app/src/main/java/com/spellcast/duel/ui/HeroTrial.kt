package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.Tweak
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.HandTracker
import com.spellcast.duel.tr

/**
 * "ניסיון בקרב": the player's spells, cast as character [hero] in color set [variant], at a practice
 * dummy that never falls. Nobody loses health or mana, and nothing is saved or rewarded.
 */
@Composable
fun HeroTrialScreen(profile: Profile, hero: Hero, variant: Int, onExit: () -> Unit) {
    val context = LocalContext.current
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    val gear = remember(hero, variant, profile.gear) { profile.gear.on(hero, variant) }
    val engine = remember(hero, variant) {
        DuelEngine(
            Wizard(hero.hebrewName, profile.robeColor, profile.glowColor, profile.level, gear, profile.spellPalette),
            Wizard("🎯", 0xFF3A3A48.toInt(), 0xFFFFC040.toInt(), 1),
        ).also {
            it.me.tweak = Tweak(noHpLoss = true, freeMana = true)
            it.foe.tweak = Tweak(noHpLoss = true, freeMana = true)
            it.me.upgrades = profile.upgrades
        }
    }
    var castAt by remember { mutableLongStateOf(0L) }
    val scene = remember(engine) { duelScene(context, engine, null, casting, profile, null) }
    DuelFrame(engine, scene, casting) {
        Box(Modifier.fillMaxSize()) {
            Text(
                "✕", color = Color.White, fontSize = 20.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0x66000000)).clickable { onExit() }.padding(horizontal = 14.dp, vertical = 8.dp).testTag("trialExit"),
            )
            // The character itself (the fight is seen through its eyes), casting with the player.
            Column(
                Modifier.align(Alignment.CenterStart).padding(start = 6.dp).width(150.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Color(0x66000000)).padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeroFigure(gear, profile.robeColor, profile.glowColor, Modifier.size(136.dp).testTag("trialHero"), castAt = castAt)
                Text(hero.hebrewName, color = Palette.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.testTag("trialTitle"))
                Text("🎯 " + tr(R.string.hero_trial_title), color = Palette.text, fontSize = 12.sp, textAlign = TextAlign.Center)
                Text(tr(R.string.hero_trial_hint), color = Palette.dim, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
            }
            // Quick casts: the equipped spells, ready at once.
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).width(104.dp)
                    .verticalScroll(rememberScrollState()).testTag("trialSpells"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (s in profile.equipped) {
                    Text(
                        s.hebrewName, color = Color.White, fontSize = 13.sp, maxLines = 1, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(s.color).copy(alpha = 0.45f))
                            .clickable {
                                castAt = System.nanoTime()
                                engine.me.cooldowns.fill(0f)
                                engine.me.mana = engine.me.maxMana
                                engine.castLocal(s, true)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp).testTag("trialSpell_${s.name}"),
                    )
                }
            }
        }
    }
}
