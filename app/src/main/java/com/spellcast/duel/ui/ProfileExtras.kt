package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Lx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A second field under the profile name, shown for one name only, while the extras are closed.
 * The code is checked off the main thread against a salted hash; five wrong codes lock it.
 */
@Composable
fun ProfileExtraField(name: String) {
    val active by Extras.active.collectAsState()
    val opens = remember(name) { Extras.nameOpens(name) }
    if (!opens || active) return
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<Pair<String, Color>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun submit() {
        if (busy || code.isEmpty()) return
        busy = true
        val attempt = code
        scope.launch {
            val r = withContext(Dispatchers.Default) { Extras.tryCode(attempt) }
            busy = false
            code = ""
            note = when (r) {
                Extras.Result.OPENED -> { SoundEngine.play(Sfx.LEVEL_UP, 0.6f); Lx.t(Lx.CODE_OK) to Palette.gold }
                Extras.Result.WRONG -> Lx.t(Lx.CODE_WRONG, ltr("${Extras.triesLeft()}")) to Palette.red
                Extras.Result.LOCKED -> lockedNote()
            }
        }
    }
    VerticalSpace(10.dp)
    val locked = Extras.lockedFor() > 0
    OutlinedTextField(
        value = code,
        onValueChange = { if (!locked) code = it.take(32) },
        label = { Text(Lx.t(Lx.CODE_LABEL)) },
        singleLine = true,
        enabled = !locked && !busy,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        modifier = Modifier.fillMaxWidth().testTag("extraField"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.cyan, unfocusedBorderColor = Palette.panelBorder,
            focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
        ),
    )
    if (code.isNotEmpty()) {
        VerticalSpace(6.dp)
        MagicButton(Lx.t(Lx.CODE_CHECK), color = Palette.cyan, height = 44.dp, enabled = !busy, modifier = Modifier.testTag("extraSubmit")) { submit() }
    }
    val shown = note ?: if (locked) lockedNote() else null
    shown?.let { (text, color) ->
        Text(text, color = color, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("extraNote"))
    }
}

private fun lockedNote(): Pair<String, Color> {
    val min = ((Extras.lockedFor() + 59_999) / 60_000).coerceAtLeast(1)
    return Lx.t(Lx.CODE_LOCKED, ltr("$min")) to Palette.red
}

/** The crown on the main menu, shown only while the extras are open on this device. */
@Composable
fun ExtrasCrown(onClick: () -> Unit) {
    val active by Extras.active.collectAsState()
    if (!active) return
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0x55FFD050))
            .clickable { SoundEngine.play(Sfx.CLICK, 0.6f); onClick() }
            .testTag("extrasCrown"),
        contentAlignment = Alignment.Center,
    ) { Text("👑", fontSize = 24.sp) }
}

/** The menu behind the crown. */
@Composable
fun DiagnosticsPanel(onBack: () -> Unit) {
    val cfg by Extras.cfg.collectAsState()
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("diagPanel")) {
            ScreenHeader("👑 " + Lx.t(Lx.PANEL_TITLE), onBack, tint = Palette.gold)
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (cfg.anyOn) Text(Lx.t(Lx.ACTIVE_HINT, "✔"), color = Palette.gold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                MagicButton(Lx.t(Lx.ALL_OFF), color = Palette.red, height = 52.dp, modifier = Modifier.testTag("diagAllOff")) {
                    Extras.update { it.allOff() }
                }
                Row(Modifier.fillMaxWidth()) {
                    MagicButton(Lx.t(Lx.CLOSE), color = Palette.violet, height = 60.dp, sub = Lx.t(Lx.CLOSE_SUB), modifier = Modifier.testTag("diagClose")) {
                        Extras.close()
                        onBack()
                    }
                }
                VerticalSpace(24.dp)
            }
        }
    }
}
