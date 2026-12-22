package com.spellcast.duel.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.data.ProfileRepository.SaveFile
import com.spellcast.duel.diag.SaveKeep
import com.spellcast.duel.tr
import kotlinx.coroutines.launch

/**
 * "קובץ שמירה": the whole progress as a file, the same on the phone and in the browser, so it can
 * move between them. Loading one asks first, and what was here before is kept as a copy.
 */
@Composable
internal fun SaveFilePanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var offered by remember { mutableStateOf<Pair<String, SaveFile.Good>?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    fun toast(id: Int) = Toast.makeText(context, tr(id), Toast.LENGTH_LONG).show()
    val files = rememberSaveFiles(
        onSaved = { ok -> if (ok) toast(R.string.savefile_exported) },
        onOpened = { text ->
            problem = null
            when (val f = AppGraph.repo.peek(text)) {
                is SaveFile.Good -> offered = text to f
                SaveFile.Newer -> problem = tr(R.string.savefile_newer)
                SaveFile.Bad -> problem = tr(R.string.savefile_bad)
            }
        },
    )
    Panel(Modifier.fillMaxWidth()) {
        Text("💾 " + tr(R.string.savefile_title), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        VerticalSpace(4.dp)
        Text(tr(R.string.savefile_body), color = Palette.dim, fontSize = 13.sp)
        if (Platform.WEB) Text(tr(R.string.savefile_web_note), color = Palette.dim, fontSize = 12.sp)
        VerticalSpace(10.dp)
        val o = offered
        if (o == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MagicButton(tr(R.string.savefile_export), color = Palette.cyan, height = 54.dp, modifier = Modifier.weight(1f).testTag("saveExport")) {
                    scope.launch { files.save(saveFileName(), AppGraph.repo.exportSave()) }
                }
                MagicButton(tr(R.string.savefile_import), color = Palette.violet, height = 54.dp, modifier = Modifier.weight(1f).testTag("saveImport")) { files.open() }
            }
            problem?.let { VerticalSpace(6.dp); Text(it, color = Palette.red, fontSize = 14.sp, modifier = Modifier.testTag("saveProblem")) }
        } else {
            Text(tr(R.string.savefile_sure, o.second.profile.name, ltr("${o.second.profile.level}")), color = Palette.gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("saveSure"))
            Text(tr(R.string.savefile_sure_note), color = Palette.text, fontSize = 13.sp)
            VerticalSpace(8.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MagicButton(tr(R.string.savefile_yes), color = Palette.green, height = 50.dp, modifier = Modifier.weight(1f).testTag("saveYes")) {
                    offered = null
                    scope.launch {
                        runCatching { SaveKeep.add(context, AppGraph.repo.exportSave()) }
                        if (AppGraph.repo.importSave(o.first)) toast(R.string.savefile_loaded) else problem = tr(R.string.savefile_bad)
                    }
                }
                MagicButton(tr(R.string.grouplobbyscreen_cancel), color = Palette.violet, height = 50.dp, modifier = Modifier.weight(1f)) { offered = null }
            }
        }
    }
}

private fun saveFileName() =
    "spellcast-save-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date()) + ".json"

/** Asks where to keep a file, or which one to open (made by [rememberSaveFiles] of each platform). */
internal class SaveFiles(val save: (name: String, text: String) -> Unit, val open: () -> Unit)
