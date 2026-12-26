package com.spellcast.duel.ui

import androidx.compose.runtime.Composable
import com.spellcast.duel.game.CastingSetup

/** Playing over the internet needs no permissions in the browser. */
@Composable
fun NearbyPermissionGate(onBack: () -> Unit, onOnline: () -> Unit = {}, content: @Composable () -> Unit) = content()

/** No camera in the browser version: spells are cast by drawing. */
@Composable
fun CastingCamera(casting: CastingSetup) { casting.airActive = false }
