package com.spellcast.duel.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.Titles
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.GiftBook
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.SignKey
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Rarity
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.UpgradeSet
import com.spellcast.duel.game.exclusive
import com.spellcast.duel.remote.Codes
import com.spellcast.duel.remote.Gifts
import com.spellcast.duel.remote.Pack
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import com.spellcast.duel.remote.Reward
import com.spellcast.duel.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/** The gift being put together. It stays while the app is open, also when the page is left. */
internal object GiftForm {
    var pack by mutableStateOf(Pack())
    var player by mutableStateOf("")
    /** Days the code works, or null for no end. */
    var days by mutableStateOf<Int?>(null)
    var short by mutableStateOf(false)
    var word by mutableStateOf("")

    fun clear() { pack = Pack(); player = ""; days = null; short = false; word = "" }
    fun lastDay(): LocalDate? = days?.let { LocalDate.now().plusDays(it.toLong()) }
    /** The last minute it works (the end of [lastDay]). */
    fun expires(): Long? = lastDay()?.let { RemoteConfig.time(it.toString(), ZoneId.systemDefault(), end = true) }?.minus(60_000L)
}

/** The gallery's shelves. */
internal enum class Shelf(val label: () -> String, val emoji: String) {
    SKINS({ Lx.t(Lx.M_CHARACTERS) }, "🧙"),
    HATS({ GearSlot.HAT.hebrewName }, GearSlot.HAT.emoji), ROBES({ GearSlot.ROBE.hebrewName }, GearSlot.ROBE.emoji), STAFFS({ GearSlot.STAFF.hebrewName }, GearSlot.STAFF.emoji),
    AURAS({ GearSlot.AURA.hebrewName }, GearSlot.AURA.emoji), TRAILS({ GearSlot.TRAIL.hebrewName }, GearSlot.TRAIL.emoji), THEMES({ GearSlot.THEME.hebrewName }, GearSlot.THEME.emoji),
    VICTORIES({ GearSlot.VICTORY.hebrewName }, GearSlot.VICTORY.emoji), EFFECTS({ Lx.t(Lx.M_EFFECTS) }, "🌈"),
    SPELLS({ Lx.t(Lx.M_SPELLS) }, "🔥"), UPGRADES({ Lx.t(Lx.M_UPGRADES) }, "⬆"),
    CHAPTERS({ Lx.t(Lx.M_CHAPTERS) }, "🗺"), BOSSES({ Lx.t(Lx.M_BOSSES) }, "🐉"), MODES({ Lx.t(Lx.M_MODES) }, "⚔"), TITLES({ Lx.t(Lx.M_TITLES) }, "🏅");

    val things: List<Reward> by lazy {
        fun slot(s: GearSlot) = Pack.allGear.filter { it.slot == s }.map { Reward.Item(it) }
        when (this) {
            SKINS -> slot(GearSlot.SKIN) + Pack.allHeroes.flatMap { h -> h.palettes.indices.filter { (if (it == 0) h.key else h.variantKey(it)) in Pack.allHeroKeys }.map { Reward.Character(h, it) } }
            HATS -> slot(GearSlot.HAT); ROBES -> slot(GearSlot.ROBE); STAFFS -> slot(GearSlot.STAFF); AURAS -> slot(GearSlot.AURA)
            TRAILS -> slot(GearSlot.TRAIL); THEMES -> slot(GearSlot.THEME); VICTORIES -> slot(GearSlot.VICTORY)
            EFFECTS -> Pack.allEffects.map { Reward.Effect(it) } + Pack.allColors.map { Reward.Color(it) }
            SPELLS -> Spell.entries.map { Reward.SpellOpen(it) }
            UPGRADES -> Spell.entries.map { Reward.Upgrade(it, 1) }
            CHAPTERS -> Chapter.entries.map { Reward.World(it) }
            BOSSES -> (Boss.campaign + Boss.megas).map { Reward.BossOpen(it) }
            MODES -> Opened.modes.map { Reward.Mode(it) }
            TITLES -> Titles.all.map { Reward.Title(it) }
        }
    }
}

private fun rarityOf(r: Reward): Rarity? = when (r) { is Reward.Item -> r.item.rarity; is Reward.Character -> r.hero.rarity; else -> null }
/** Can't be bought in any shop. */
private fun notSold(r: Reward): Boolean = when (r) {
    is Reward.Item -> r.item.exclusive
    is Reward.Character -> (if (r.variant == 0) r.hero.unlock else r.hero.palettes[r.variant].unlock).let { it !is GearUnlock.Shop && it !is GearUnlock.Coins }
    is Reward.Effect -> r.effect.coinPrice == null
    else -> true
}

/** A boss whose whole chapter is in the gift is open with it. */
private fun Pack.byChapter(r: Reward) = r is Reward.BossOpen && !r.boss.isMega && has(Reward.World(r.boss.chapter))
private fun Pack.holds(r: Reward) = has(r) || byChapter(r)

private enum class MakerView { FORM, GALLERY, RESULT, BOOK, SHOW }

/** Putting a gift together, making its code, and the codes made before. */
@Composable
internal fun GiftMakerScreen(profile: Profile, onBack: () -> Unit) {
    var view by remember { mutableStateOf(MakerView.FORM) }
    var shelf by remember { mutableStateOf(Shelf.SKINS) }
    var result by remember { mutableStateOf<GiftBook.Made?>(null) }
    var from by remember { mutableStateOf(MakerView.FORM) }
    val back = { when (view) { MakerView.FORM -> onBack(); MakerView.RESULT -> view = from; else -> view = MakerView.FORM } }
    BackHandler { back() }
    Box(Modifier.fillMaxSize()) {
        FullScreenBox {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("🎁 " + Lx.t(Lx.M_TITLE), back, tint = Palette.gold)
                when (view) {
                    MakerView.FORM, MakerView.SHOW -> FormView(
                        onShelf = { shelf = it; view = MakerView.GALLERY },
                        onShow = { view = MakerView.SHOW },
                        onBook = { view = MakerView.BOOK },
                    ) { m -> result = m; from = MakerView.FORM; view = MakerView.RESULT }
                    MakerView.GALLERY -> GalleryView(profile, shelf, { shelf = it }) { view = MakerView.FORM }
                    MakerView.RESULT -> result?.let { ResultView(it) { GiftForm.clear(); view = MakerView.FORM } }
                    MakerView.BOOK -> BookView(
                        onShow = { m -> result = m; from = MakerView.BOOK; view = MakerView.RESULT },
                    ) { m ->
                        GiftForm.clear()
                        GiftForm.pack = m.pack; GiftForm.player = m.player; GiftForm.short = m.short
                        view = MakerView.FORM
                    }
                }
            }
        }
        // Exactly what the player will see.
        if (view == MakerView.SHOW) {
            val show = remember { GiftForm.pack.let { p -> GiftShow.Open(p, p.rewards().map { Gifts.Given(it, false) }) } }
            GiftOpening(show, profile, preview = true) { view = MakerView.FORM }
        }
    }
}

@Composable
private fun FormView(onShelf: (Shelf) -> Unit, onShow: () -> Unit, onBook: () -> Unit, onMade: (GiftBook.Made) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val f = GiftForm
    val p = f.pack
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    val made by GiftBook.made.collectAsState()

    fun create(secret: String?) {
        if (busy) return
        note = when {
            f.pack.isEmpty -> Lx.t(Lx.M_EMPTY)
            f.short && Remote.normalize(f.word).length < 4 -> Lx.t(Lx.M_BAD_WORD)
            else -> null
        }
        if (note != null) return
        if (!f.short && !SignKey.ready && secret == null) { asking = true; return }
        busy = true
        scope.launch {
            val r = withContext(Dispatchers.Default) { make(secret) }
            busy = false
            if (r.made != null) { asking = false; SoundEngine.play(Sfx.LEVEL_UP, 0.6f); GiftBook.add(r.made); onMade(r.made) } else note = r.problem
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).testTag("makerForm"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MagicButton(Lx.t(Lx.M_HISTORY, ltr("${made.size}")), color = Palette.violet, height = 48.dp, modifier = Modifier.testTag("mBook")) { onBook() }
        Patterns()
        Section("💰 " + Lx.t(Lx.M_AMOUNTS)) {
            fun show(n: Long) = if (n == 0L) "" else "$n"
            NumberField(Lx.t(Lx.S_COINS), show(p.coins), "mCoins", BALANCE_DIGITS) { f.pack = p.copy(coins = amountOf(it) ?: 0) }
            NumberField(Lx.t(Lx.S_POINTS), show(p.points), "mPoints", BALANCE_DIGITS) { f.pack = p.copy(points = amountOf(it) ?: 0) }
            NumberField(Lx.t(Lx.S_XP), show(p.xp), "mXp", BALANCE_DIGITS) { f.pack = p.copy(xp = amountOf(it) ?: 0) }
            NumberField(Lx.t(Lx.M_ADD_LEVELS), show(p.addLevels.toLong()), "mAddLevels") { f.pack = p.copy(addLevels = it.toIntOrNull() ?: 0) }
            NumberField(Lx.t(Lx.M_TO_LEVEL), show(p.toLevel.toLong()), "mToLevel") { f.pack = p.copy(toLevel = it.toIntOrNull() ?: 0) }
        }
        Section("🎒 " + Lx.t(Lx.M_ITEMS)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                XChip("👑 " + Lx.t(Lx.M_ALL_SKINS), Palette.gold, "mAllSkins") { f.pack = f.pack + Pack.skins }
                XChip("🔥 " + Lx.t(Lx.M_ALL_SPELLS), Palette.gold, "mAllSpells") { f.pack = f.pack + Pack.spells }
                XChip("🌟 " + Lx.t(Lx.M_EVERYTHING), Palette.gold, "mEverything") { f.pack = f.pack + Pack.everything }
                XChip("✕ " + Lx.t(Lx.M_CLEAR), Palette.red, "mClear") { f.pack = f.pack.copy(items = emptySet(), colors = emptySet(), opened = emptySet(), upgrades = emptyMap()) }
            }
            VerticalSpace(8.dp)
            for (s in Shelf.entries) {
                val n = s.things.count { p.holds(it) }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(Color(if (n > 0) 0x33FFD54A else 0x22FFFFFF))
                        .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); onShelf(s) }.padding(horizontal = 12.dp, vertical = 11.dp).testTag("mShelf_${s.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(s.emoji + " " + s.label(), color = Palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(ltr("$n / ${s.things.size}"), color = if (n > 0) Palette.gold else Palette.dim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Section("✉ " + Lx.t(Lx.M_OPTIONS)) {
            MakerField(Lx.t(Lx.M_MESSAGE), p.message, "mMessage", lines = 2, max = Pack.MAX_MESSAGE) { f.pack = p.copy(message = it) }
            MakerField(Lx.t(Lx.M_PLAYER), f.player, "mPlayer") { f.player = it }
            NumberField(Lx.t(Lx.M_DAYS), f.days?.toString() ?: "", "mDays", 4) { f.days = it.toIntOrNull() }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (d in listOf(null, 1, 7, 30)) XChip(d?.let { ltr("$it") } ?: "∞", if (f.days == d) Palette.gold else Palette.violet, "mDays_${d ?: 0}") { f.days = d }
                Text(f.lastDay()?.let { Lx.t(Lx.M_UNTIL, ltr("$it")) } ?: Lx.t(Lx.M_NO_END), color = Palette.dim, fontSize = 13.sp)
            }
        }
        Section("🎟 " + Lx.t(Lx.M_KIND)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                XChip(Lx.t(Lx.M_INSTANT), if (!f.short) Palette.gold else Palette.violet, "mInstant") { f.short = false }
                XChip(Lx.t(Lx.M_SHORT), if (f.short) Palette.gold else Palette.violet, "mShort") { f.short = true }
            }
            VerticalSpace(6.dp)
            Text(Lx.t(if (f.short) Lx.M_SHORT_SUB else Lx.M_INSTANT_SUB), color = Palette.dim, fontSize = 13.sp)
            if (f.short) MakerField(Lx.t(Lx.M_WORD), f.word, "mWord", max = 40) { f.word = it.uppercase() }
        }
        MagicButton(Lx.t(Lx.M_PREVIEW), color = Palette.cyan, height = 50.dp, enabled = !p.isEmpty, modifier = Modifier.testTag("mShow")) { onShow() }
        if (asking && !f.short) KeyField(busy) { create(it) }
        else MagicButton(Lx.t(if (busy) Lx.M_SIGNING else Lx.M_CREATE), color = Palette.gold, height = 58.dp, enabled = !busy, modifier = Modifier.testTag("mCreate")) { create(null) }
        note?.let { Text(it, color = Palette.red, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("mNote")) }
        VerticalSpace(24.dp)
    }
}

private class MadeOrNot(val made: GiftBook.Made?, val problem: String? = null)

/** Makes the code of [GiftForm] (slow). [secret] opens the signing key when it isn't open yet. */
private suspend fun make(secret: String?): MadeOrNot {
    val f = GiftForm
    val body = Codes.body(f.pack.copy(message = f.pack.message.trim()), f.expires(), f.player)
    if (f.short) {
        // The new file starts from the published one: without it, publishing would erase everything else.
        if (Extras.draft.value == null && !Remote.refresh() && !Remote.everLoaded) return MadeOrNot(null, Lx.t(Lx.M_NEED_NET))
        val word = Remote.normalize(f.word)
        val gifts = Draft.array("gifts")
        if (gifts.length() >= RemoteConfig.MAX_GIFTS) return MadeOrNot(null, Lx.t(Lx.M_FULL))
        val salt = ConfigDraft.newSalt()
        Draft.put("gifts", gifts.put(JSONObject().put("salt", salt).put("hash", Remote.giftHash(salt, word)).put("pack", Codes.encode(Codes.bytes(body)))))
        return MadeOrNot(GiftBook.Made(word, true, System.currentTimeMillis(), body.expires, f.player.trim(), body.pack))
    }
    if (!SignKey.ready) when (SignKey.open(secret ?: "")) {
        Extras.Result.OPENED -> Unit
        Extras.Result.WRONG -> return MadeOrNot(null, Lx.t(Lx.CODE_WRONG, ltr("${Extras.triesLeft()}")))
        Extras.Result.LOCKED -> return MadeOrNot(null, Lx.t(Lx.CODE_LOCKED, ltr("${((Extras.lockedFor() + 59_999) / 60_000).coerceAtLeast(1)}")))
    }
    val text = SignKey.sign(body) ?: return MadeOrNot(null, Lx.t(Lx.E_INVALID))
    return MadeOrNot(GiftBook.Made(text, false, System.currentTimeMillis(), body.expires, f.player.trim(), body.pack))
}

/** The access code, asked once after each start; it isn't kept. */
@Composable
private fun KeyField(busy: Boolean, onCode: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Section("🔐 " + Lx.t(Lx.CODE_LABEL)) {
        Text(Lx.t(Lx.M_KEY), color = Palette.dim, fontSize = 13.sp)
        OutlinedTextField(
            value = text, onValueChange = { text = it.take(64) }, singleLine = true, enabled = !busy,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth().testTag("mKey"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder, focusedTextColor = Palette.text, unfocusedTextColor = Palette.text),
        )
        VerticalSpace(8.dp)
        MagicButton(Lx.t(if (busy) Lx.M_SIGNING else Lx.M_CREATE), color = Palette.gold, height = 54.dp, enabled = !busy && text.isNotEmpty(), modifier = Modifier.testTag("mSign")) { val t = text; text = ""; onCode(t) }
    }
}

@Composable
private fun MakerField(label: String, value: String, tag: String, lines: Int = 1, max: Int = 60, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.take(max)) }, label = { Text(label, fontSize = 13.sp) }, singleLine = lines == 1, minLines = lines,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder, focusedTextColor = Palette.text, unfocusedTextColor = Palette.text),
    )
}

/** Saved patterns: a tap fills the form with one. */
@Composable
private fun Patterns() {
    val all by GiftBook.patterns.collectAsState()
    var name by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    Section("💾 " + Lx.t(Lx.M_TEMPLATES)) {
        if (all.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (t in all) if (editing) XChip("✕ " + t.name, Palette.red, "mPatternDrop_${t.name}") { GiftBook.remove(t) } else XChip(t.name, Palette.gold, "mPattern_${t.name}") { GiftForm.pack = t.pack }
            XChip(if (editing) Lx.t(Lx.M_DONE) else "✏", Palette.violet, "mPatternEdit") { editing = !editing }
        }
        MakerField(Lx.t(Lx.M_TEMPLATE_NAME), name, "mPatternName", max = 30) { name = it }
        VerticalSpace(6.dp)
        XChip(Lx.t(Lx.M_TEMPLATE_SAVE), if (name.isBlank() || GiftForm.pack.isEmpty) Palette.panelBorder else Palette.cyan, "mPatternSave") {
            if (name.isNotBlank() && !GiftForm.pack.isEmpty) { GiftBook.keep(GiftBook.Pattern(name.trim(), GiftForm.pack)); name = "" }
        }
    }
}

// ---------------------------------------------------------------- the gallery

@Composable
private fun GalleryView(profile: Profile, shelf: Shelf, onShelf: (Shelf) -> Unit, onDone: () -> Unit) {
    val f = GiftForm
    var search by remember { mutableStateOf("") }
    var rarity by remember { mutableStateOf<Rarity?>(null) }
    var onlyChosen by remember { mutableStateOf(false) }
    var onlyNotSold by remember { mutableStateOf(false) }
    var levels by remember { mutableIntStateOf(5) }
    val words = search.trim()
    // A search looks on every shelf.
    val pool = if (words.isEmpty()) shelf.things else Shelf.entries.flatMap { it.things }
    val list = pool.filter { r ->
        (words.isEmpty() || rewardName(r).contains(words, ignoreCase = true)) && (rarity == null || rarityOf(r) == rarity) &&
            (!onlyNotSold || notSold(r)) && (!onlyChosen || f.pack.holds(r))
    }
    fun real(r: Reward) = if (r is Reward.Upgrade) Reward.Upgrade(r.spell, levels) else r
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        MakerField("🔎 " + Lx.t(Lx.M_SEARCH), search, "mSearch") { search = it }
        VerticalSpace(6.dp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in Shelf.entries) XChip(s.emoji + " " + s.label(), if (s == shelf && words.isEmpty()) Palette.gold else Palette.violet, "mTab_${s.name}") { search = ""; onShelf(s) }
        }
        VerticalSpace(6.dp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            XChip(Lx.t(Lx.M_ONLY_CHOSEN), if (onlyChosen) Palette.gold else Palette.panelBorder, "mOnlyChosen") { onlyChosen = !onlyChosen }
            XChip(Lx.t(Lx.M_NOT_SOLD), if (onlyNotSold) Palette.gold else Palette.panelBorder, "mNotSold") { onlyNotSold = !onlyNotSold }
            if (pool.any { rarityOf(it) != null }) for (q in Rarity.entries) XChip(q.hebrewName, if (q == rarity) Color(q.color) else Palette.panelBorder, "mRarity_${q.name}") { rarity = if (rarity == q) null else q }
        }
        if (list.any { it is Reward.Upgrade }) Stepper(Lx.t(Lx.M_UP_LEVELS), null, levels, "+$levels", "mLevels", 1..UpgradeSet.MAX_LEVEL) { levels = it }
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            XChip("✔ " + Lx.t(Lx.M_PICK_SHOWN), Palette.green, "mPickAll") { f.pack = list.fold(f.pack) { p, r -> p.with(real(r), true) } }
            XChip("✕ " + Lx.t(Lx.M_DROP_SHOWN), Palette.red, "mDropAll") { f.pack = list.fold(f.pack) { p, r -> p.with(r, false) } }
        }
        // Another shelf or search starts from its top.
        val grid = remember(shelf, words) { LazyGridState() }
        LazyVerticalGrid(GridCells.Adaptive(100.dp), state = grid, modifier = Modifier.weight(1f).testTag("mGrid"), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { keyFor(it) }) { r ->
                val chapter = f.pack.byChapter(r)
                val on = chapter || f.pack.has(r)
                val tint = rarityOf(r)?.let { Color(it.color) } ?: Palette.violet
                Column(
                    Modifier.fillMaxWidth().height(134.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0x44FFD54A) else Color(0x44000000))
                        .border(if (on) 2.5.dp else 1.dp, if (on) Palette.gold else tint.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable {
                            SoundEngine.play(Sfx.CLICK, 0.5f)
                            // A tap on a spell with another number of levels changes the number.
                            val off = f.pack.has(r) && (r !is Reward.Upgrade || f.pack.upgrades[r.spell] == levels)
                            f.pack = f.pack.with(real(r), !off)
                        }.padding(5.dp).testTag("m_" + keyFor(r)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        RewardPicture(r, profile, Modifier.size(80.dp))
                        if (on) Text(if (r is Reward.Upgrade) ltr("+${f.pack.upgrades[r.spell]}") else if (chapter) "🗺" else "✔", color = Palette.gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(rewardName(r), color = Palette.text, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(rarityOf(r)?.hebrewName ?: rewardKind(r), color = tint, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
        MagicButton(Lx.t(Lx.M_DONE), sub = Lx.t(Lx.M_CHOSEN, ltr("${Shelf.entries.sumOf { s -> s.things.count { f.pack.holds(it) } }}")), color = Palette.gold, height = 56.dp, modifier = Modifier.padding(vertical = 10.dp).testTag("mGalleryDone")) { onDone() }
    }
}

private fun keyFor(r: Reward): String = when (r) {
    is Reward.Item -> r.item.key
    is Reward.Character -> r.hero.variantKey(r.variant)
    is Reward.Effect -> "e${r.effect.id}"
    is Reward.Color -> r.id
    is Reward.SpellOpen -> "spell${r.spell.id}"
    is Reward.Upgrade -> "up${r.spell.id}"
    is Reward.World -> "world${r.chapter.name}"
    is Reward.BossOpen -> "boss${r.boss.name}"
    is Reward.Mode -> r.id
    is Reward.Title -> "title${r.title.id}"
    else -> r.toString()
}

// ---------------------------------------------------------------- a made code

/** What a friend gets in the message: the code and what to do with it. */
internal fun giftMessage(m: GiftBook.Made): String = tr(R.string.gift_share_text, m.text)

/** One line about a gift: its first things and how many more. */
private fun summary(p: Pack): String {
    val all = p.rewards()
    fun one(r: Reward) = when (r) {
        is Reward.Coins -> Num.compact(r.amount) + " " + rewardName(r)
        is Reward.Points -> Num.compact(r.amount) + " " + rewardName(r)
        is Reward.Xp -> Num.compact(r.amount) + " XP"
        is Reward.AddLevels -> ltr("+${r.levels}") + " " + rewardName(r)
        is Reward.ToLevel -> rewardName(r) + " " + ltr("${r.level}")
        is Reward.Upgrade -> rewardName(r) + " " + ltr("+${r.levels}")
        else -> rewardName(r)
    }
    return all.take(3).joinToString(", ") { one(it) } + if (all.size > 3) Lx.t(Lx.M_AND_MORE, ltr("${all.size - 3}")) else ""
}

private fun share(context: Context, m: GiftBook.Made) {
    if (!CodeTools.shareText(context, giftMessage(m))) { copy(context, giftMessage(m)); toast(context, Lx.t(Lx.M_NO_SHARE)) }
}

@Composable
private fun ResultView(m: GiftBook.Made, onNew: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val grid = remember(m) { CodeTools.qr(m.text) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).testTag("makerResult"),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(Lx.t(Lx.M_READY), style = glowStyle(Palette.gold, 26))
        About(m)
        if (m.short) {
            Text(ltr(m.text), style = glowStyle(Palette.cyan, 30), modifier = Modifier.testTag("mWordShown"))
            Panel(Modifier.fillMaxWidth(), border = Palette.gold) {
                Text(Lx.t(Lx.M_STEPS), color = Palette.text, fontSize = 15.sp, lineHeight = 22.sp)
                VerticalSpace(8.dp)
                MagicButton(Lx.t(Lx.M_COPY_FILE), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("mCopyFile")) { copy(context, Draft.text()) }
                VerticalSpace(8.dp)
                MagicButton(Lx.t(Lx.M_OPEN_SITE), color = Palette.violet, height = 52.dp, modifier = Modifier.testTag("mOpenSite")) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Remote.EDIT_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        } else if (grid != null) QrImage(grid, Modifier.widthIn(max = 340.dp).fillMaxWidth().testTag("mQr"))
        MagicButton(Lx.t(Lx.M_SHARE), color = Palette.green, height = 56.dp, modifier = Modifier.testTag("mShare")) { share(context, m) }
        if (grid != null && !m.short) MagicButton(Lx.t(Lx.M_SHARE_QR), color = Palette.cyan, height = 52.dp, modifier = Modifier.testTag("mShareQr")) {
            // With a long message beside the picture some apps drop one of the two: the caption is the message itself.
            scope.launch(Dispatchers.Default) { CodeTools.shareQr(context, grid, giftMessage(m)) }
        }
        MagicButton(Lx.t(Lx.M_COPY), color = Palette.violet, height = 50.dp, modifier = Modifier.testTag("mCopy")) { copy(context, giftMessage(m)) }
        if (!m.short) Text(ltr(m.text), color = Palette.dim, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        MagicButton("✨ " + Lx.t(Lx.M_NEW), color = Palette.gold, height = 50.dp, modifier = Modifier.testTag("mNew")) { onNew() }
        VerticalSpace(24.dp)
    }
}

/** What is in a made code, for whom and until when. */
@Composable
private fun About(m: GiftBook.Made) {
    Text(summary(m.pack), color = Palette.text, fontSize = 15.sp, textAlign = TextAlign.Center)
    if (m.pack.message.isNotBlank()) Text("✉ " + m.pack.message, color = Palette.dim, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    val until = if (m.expires == Long.MAX_VALUE) Lx.t(Lx.M_NO_END) else Lx.t(Lx.M_UNTIL, ltr("${java.time.Instant.ofEpochMilli(m.expires).atZone(ZoneId.systemDefault()).toLocalDate()}"))
    Text(until + if (m.player.isNotBlank()) " · " + Lx.t(Lx.M_FOR, m.player) else "", color = Palette.dim, fontSize = 13.sp)
}

/** Every code made on this device. */
@Composable
private fun BookView(onShow: (GiftBook.Made) -> Unit, onDuplicate: (GiftBook.Made) -> Unit) {
    val context = LocalContext.current
    val all by GiftBook.made.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("makerBook"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (all.isEmpty()) item { Text(Lx.t(Lx.M_NO_HISTORY), color = Palette.dim, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(30.dp)) }
        items(all) { m ->
            Panel(Modifier.fillMaxWidth(), border = if (m.short) Palette.cyan else Palette.gold) {
                Text((if (m.short) "🔤 " + ltr(m.text) else "⚡") + "  " + ltr("${java.time.Instant.ofEpochMilli(m.at).atZone(ZoneId.systemDefault()).toLocalDate()}"), color = Palette.gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                About(m)
                VerticalSpace(6.dp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    XChip(Lx.t(Lx.M_SHOW), Palette.gold, "mShowMade") { onShow(m) }
                    XChip(Lx.t(Lx.M_COPY), Palette.violet, "mCopyMade") { copy(context, giftMessage(m)) }
                    XChip(Lx.t(Lx.M_SHARE), Palette.green, "mShareMade") { share(context, m) }
                    XChip(Lx.t(Lx.M_DUPLICATE), Palette.cyan, "mDuplicate") { onDuplicate(m) }
                    XChip("✕", Palette.red, "mDropMade") { GiftBook.remove(m) }
                }
            }
        }
        item { VerticalSpace(24.dp) }
    }
}
