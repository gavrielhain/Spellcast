package com.spellcast.duel.ui

import android.content.Context
import com.spellcast.duel.recognition.SpellRecognizer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.spellcast.duel.audio.Sfx
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.ProfileRepository
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Difficulty
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.GroupLink
import com.spellcast.duel.net.Links
import kotlinx.coroutines.launch
import com.spellcast.duel.update.showsDialog

/** App-wide singletons. */
object AppGraph {
    lateinit var repo: ProfileRepository
        private set
    /** Self-updater (GitHub Release "latest"). */
    lateinit var updater: com.spellcast.duel.update.Updater
        private set

    fun init(context: Context) {
        if (!::repo.isInitialized) repo = ProfileRepository(context.applicationContext)
        if (!::updater.isInitialized) updater = com.spellcast.duel.update.Updater(context.applicationContext)
        com.spellcast.duel.diag.Extras.init(context)
        com.spellcast.duel.remote.Remote.init(context)
    }

    /** Daily challenge progress made by a match (shown as a banner over any screen). */
    val dailyEvents = kotlinx.coroutines.flow.MutableSharedFlow<com.spellcast.duel.data.ProfileRepository.DailyOutcome>(extraBufferCapacity = 8)

    /** Counts a finished match toward today's challenge (outlives the screen). */
    fun report(r: com.spellcast.duel.game.MatchReport) {
        kotlinx.coroutines.MainScope().launch {
            repo.reportMatch(r)?.let { dailyEvents.tryEmit(it) }
        }
    }

    /** Whether friends meet over the internet (the default) or side by side. The lobby screens set it. */
    var online by mutableStateOf(true)
    private val onlineDuel by lazy { com.spellcast.duel.net.online.OnlineDuel() }
    private val onlineGroup by lazy { com.spellcast.duel.net.online.OnlineGroup() }

    /** The link for a duel with a friend. */
    fun duelLink(context: Context): DuelLink = if (online) onlineDuel else Links.localDuel(context)

    /** The link for group battles (3–4 devices and spectators). */
    fun groupLink(context: Context): GroupLink = (if (online) onlineGroup else Links.localGroup(context)).also { lastGroup = it }
    private var lastGroup: GroupLink? = null
    /** How each device of the room is reached (online only). */
    val groupWays get() = if (groupSession?.transport != null) lastGroup?.ways else null
    /** The lobby that uses the duel link now. */
    var lobby: Any? = null

    /** The group battle this phone is in (the room, then the battle), or null. */
    var groupSession by mutableStateOf<com.spellcast.duel.net.GroupSession?>(null)

    /** Leaves the group battle: tells the others, closes the links. */
    fun leaveGroup() {
        groupSession?.close()
        groupSession = null
        lastGroup?.stop()
    }
}

sealed class Screen {
    object Splash : Screen()
    object Menu : Screen()
    data class Hub(val hub: HubKind) : Screen()
    data class Training(val spell: com.spellcast.duel.game.Spell? = null) : Screen()
    object Loadout : Screen()
    object Shop : Screen()
    object Wardrobe : Screen()
    object Heroes : Screen()
    data class HeroTrial(val heroId: Int, val variant: Int) : Screen()
    object SpellColors : Screen()
    object AiSelect : Screen()
    data class AiDuel(val difficulty: Difficulty) : Screen()
    /** [near]: side by side, without the internet. [code]: a room to go straight into. */
    data class Lobby(val near: Boolean = false, val code: String? = null, /** A friend (by card) to open a room for and call. */ val invite: String? = null, val visit: Int = 0) : Screen()
    object NetDuel : Screen()
    data class GroupLobby(val near: Boolean = false, val code: String? = null, val watch: Boolean = false, val visit: Int = 0) : Screen()
    object GroupBattle : Screen()
    object Spellbook : Screen()
    data class ProfileEdit(val firstTime: Boolean) : Screen()
    object Settings : Screen()
    object Extras : Screen()
    object Campaign : Screen()
    data class Bestiary(val start: Boss? = null) : Screen()
    data class BossIntro(val boss: Boss, val hard: Boolean = false) : Screen()
    data class BossRush(val short: Boolean = false, val mega: Boolean = false, val resume: String? = null) : Screen()
    object SurvivalLobby : Screen()
    object Survival : Screen()
    object Daily : Screen()
    object ArenaSelect : Screen()
    /** The guide: the topic list (null) or one topic. */
    data class Guide(val topic: String? = null) : Screen()
    data class GuideSpell(val spell: com.spellcast.duel.game.Spell) : Screen()
    /** [resume]: a fight kept with "שמור ויצא", taken out of the save to go on with. */
    data class BossFight(val boss: Boss, val difficulty: BossDifficulty = BossDifficulty.NORMAL, val resume: String? = null, val startPhase: Int = 1) : Screen()
    data class EffectsLab(val boss: Boss? = null) : Screen()
    /** A special boss from the shared config (by its id). */
    data class SpecialBoss(val id: String) : Screen()
    /** A practice or watched fight; [replay] = an index into the recent recordings (-1 = live). */
    data class Watch(val setup: com.spellcast.duel.game.WatchSetup, val replay: Int = -1) : Screen()
}

class Navigator(initial: Screen) {
    var stack by mutableStateOf(listOf(initial))
        private set
    val current: Screen get() = stack.last()
    /** Whether the last move went deeper (push) or back; screen transitions slide accordingly. */
    var forward = true
        private set
    fun push(s: Screen) { forward = true; stack = stack + s }
    fun replace(s: Screen) { forward = true; stack = stack.dropLast(1) + s }
    fun back() { if (stack.size > 1) { forward = false; stack = stack.dropLast(1) } }
    /** Where a room code leads. */
    fun room(code: String) = if (com.spellcast.duel.net.online.Seal.isGroup(code)) Screen.GroupLobby(code = code) else Screen.Lobby(code = code)
    private var visits = 0
    /** Goes to the room [code] from any menu: a tapped link, or a friend's call. */
    fun enterRoom(code: String) {
        // The same code again is a new visit.
        visits++
        val s = room(code).let { if (it is Screen.Lobby) it.copy(visit = visits) else (it as Screen.GroupLobby).copy(visit = visits) }
        if (current is Screen.Lobby || current is Screen.GroupLobby) replace(s) else push(s)
    }
    fun home() { forward = false; stack = listOf(Screen.Menu) }
}

@Composable
fun AppRoot() {
    val nav = remember { Navigator(Screen.Splash) }
    val rootScope = rememberCoroutineScope()
    val profile by AppGraph.repo.profile.collectAsState(initial = Profile(created = true))
    // Games with friends see the real save unless "unlock everything" is also marked for them.
    val saved by AppGraph.repo.savedProfile.collectAsState(initial = Profile(created = true))
    val tools by com.spellcast.duel.diag.Extras.cfg.collectAsState()
    val toolsOn by com.spellcast.duel.diag.Extras.active.collectAsState()
    val friendsProfile = if (toolsOn && tools.allOpen.on && !tools.allOpen.shared) saved else profile

    // Keep audio / haptics in sync with settings.
    // Recognition settings: precision and the player's own drawings ("למד את הצורות שלי").
    SpellRecognizer.precision = profile.precision
    SpellRecognizer.setPersonal(profile.customShapes)
    // The scenery: its quality, and whether it follows the phone's tilt.
    val context = androidx.compose.ui.platform.LocalContext.current
    Backdrops.quality = profile.graphics
    LaunchedEffect(profile.tilt) { com.spellcast.duel.fx.Tilt.init(context); com.spellcast.duel.fx.Tilt.enabled = profile.tilt }
    LaunchedEffect(profile.sfxVolume, profile.musicVolume, profile.voiceVolume, profile.uiVolume, profile.haptics) {
        SoundEngine.setVolumes(profile.musicVolume, profile.sfxVolume, profile.voiceVolume, profile.uiVolume)
        Haptics.enabled = profile.haptics
    }

    BackHandler(enabled = nav.stack.size > 1) { nav.back() }
    // Crash reports say which screen was open.
    com.spellcast.duel.diag.ErrorLog.screen = nav.current.toString().take(80)

    // Updates: checked on start and when the app comes back (at most once every few hours),
    // and continued after the player allows "install unknown apps" in Android's settings.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var onScreen by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) onScreen = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) onScreen = false
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) com.spellcast.duel.fx.Tilt.awake(false)
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                com.spellcast.duel.fx.Tilt.awake(true)
                AppGraph.updater.onResume()
                com.spellcast.duel.remote.Remote.refreshIfDue()
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val update by AppGraph.updater.state.collectAsState()
    // Spell-lab numbers only count on the practice screen opened from the lab.
    LaunchedEffect(nav.current) { if (nav.current !is Screen.Training && nav.current !is Screen.Watch) com.spellcast.duel.diag.Bench.tuning = false }

    CompositionLocalProvider(LocalLayoutDirection provides if (com.spellcast.duel.Lang.isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        CompositionLocalProvider(LocalGuide provides { topic -> nav.push(Screen.Guide(topic)) }) {
        SpellcastTheme {
          Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = {
                    // Between menus the new screen also grows in slightly (a soft "zoom" into it); screens with
                    // a camera or a game surface only fade, since scaling a live surface can stutter.
                    if (initialState.isMenu() && targetState.isMenu()) {
                        // Deeper screens slide in from the reading direction's end, going back slides the other way.
                        val sign = (if (nav.forward) 1 else -1) * (if (com.spellcast.duel.Lang.isHebrew) -1 else 1)
                        val ease = androidx.compose.animation.core.FastOutSlowInEasing
                        (fadeIn(tween(300)) +
                            androidx.compose.animation.slideInHorizontally(tween(360, easing = ease)) { w -> sign * w / 5 } +
                            androidx.compose.animation.scaleIn(tween(360, easing = ease), initialScale = 0.97f)) togetherWith
                            (fadeOut(tween(220)) +
                                androidx.compose.animation.slideOutHorizontally(tween(300, easing = ease)) { w -> -sign * w / 6 } +
                                androidx.compose.animation.scaleOut(tween(300), targetScale = 0.98f))
                    } else {
                        fadeIn(tween(350)) togetherWith fadeOut(tween(250))
                    }
                },
                label = "nav",
            ) { screen ->
                when (screen) {
                    Screen.Splash -> SplashScreen {
                        nav.replace(Screen.Menu)
                        if (!profile.created) nav.push(Screen.ProfileEdit(firstTime = true))
                    }
                    Screen.Menu -> MenuScreen(profile, nav)
                    is Screen.Hub -> HubScreen(screen.hub, profile, nav)
                    is Screen.Training -> TrainingScreen(profile, screen.spell) { nav.back() }
                    Screen.Loadout -> LoadoutScreen(profile) { nav.back() }
                    Screen.Shop -> ShopScreen(profile, onTrial = { h, v -> nav.push(Screen.HeroTrial(h.id, v)) }) { nav.back() }
                    Screen.Heroes -> HeroesScreen(profile, onTrial = { h, v -> nav.push(Screen.HeroTrial(h.id, v)) }) { nav.back() }
                    is Screen.HeroTrial -> HeroTrialScreen(profile, com.spellcast.duel.game.Hero.byId(screen.heroId), screen.variant) { nav.back() }
                    Screen.Wardrobe -> WardrobeScreen(profile, onColors = { nav.push(Screen.SpellColors) }) { nav.back() }
                    Screen.SpellColors -> SpellColorsScreen(profile) { nav.back() }
                    Screen.AiSelect -> AiSelectScreen(profile, onBack = { nav.back() }, onArena = { nav.push(Screen.ArenaSelect) }, onLoadout = { nav.push(Screen.Loadout) }) { nav.push(Screen.AiDuel(it)) }
                    Screen.ArenaSelect -> ArenaSelectScreen(profile) { nav.back() }
                    is Screen.AiDuel -> AiDuelScreen(profile, screen.difficulty, onExit = { nav.home() })
                    is Screen.Lobby -> LobbyScreen(friendsProfile, near = screen.near, code = screen.code, invite = screen.invite, onNear = { nav.replace(Screen.Lobby(near = it)) }, onCode = { nav.replace(nav.room(it)) }, onBack = { nav.back() }, onStart = { nav.push(Screen.NetDuel) }, onArena = { nav.push(Screen.ArenaSelect) }, onLoadout = { nav.push(Screen.Loadout) })
                    Screen.NetDuel -> NetDuelScreen(friendsProfile, onExit = { nav.home() })
                    is Screen.GroupLobby -> GroupLobbyScreen(friendsProfile, near = screen.near, code = screen.code, watch = screen.watch, onNear = { nav.replace(Screen.GroupLobby(near = it)) }, onCode = { nav.replace(nav.room(it)) }, onBack = { nav.back() }, onArena = { nav.push(Screen.ArenaSelect) }, onBattle = { nav.push(Screen.GroupBattle) })
                    Screen.GroupBattle -> GroupBattleScreen(friendsProfile, onRoom = { nav.back() }, onExit = { AppGraph.leaveGroup(); nav.home() })
                    Screen.Spellbook -> SpellbookScreen(profile) { nav.back() }
                    is Screen.ProfileEdit -> ProfileScreen(profile, screen.firstTime, onWardrobe = { nav.push(Screen.Wardrobe) }) { nav.back() }
                    Screen.Extras -> DiagnosticsPanel(
                        onBack = { nav.back() },
                        onBoss = { b, ph -> nav.push(Screen.BossFight(b, startPhase = ph)) },
                        onEffects = { nav.push(Screen.EffectsLab()) },
                        profile = profile,
                        open = { nav.push(it) },
                    )
                    is Screen.SpecialBoss -> SpecialBossScreen(profile, screen.id) { nav.back() }
                    is Screen.Watch -> WatchScreen(profile, screen.setup, screen.replay, onExit = { nav.back() }) { s, r -> nav.replace(Screen.Watch(s, r)) }
                    is Screen.EffectsLab -> EffectsLabScreen(profile, screen.boss, onExit = { nav.back() }) { b -> nav.replace(Screen.EffectsLab(b)) }
                    Screen.Settings -> SettingsScreen(profile, update, onLoadout = { nav.push(Screen.Loadout) }) { nav.back() }
                    Screen.Campaign -> CampaignMapScreen(profile, onBack = { nav.back() }, onRush = { short -> if (com.spellcast.duel.remote.Remote.feature(com.spellcast.duel.remote.Feature.BOSS_RUSH)) nav.push(Screen.BossRush(short)) }, onMegaRush = { if (com.spellcast.duel.remote.Remote.feature(com.spellcast.duel.remote.Feature.BOSS_RUSH)) nav.push(Screen.BossRush(mega = true)) }, onBestiary = { nav.push(Screen.Bestiary()) }, onContinue = {
                        rootScope.launch {
                            val json = AppGraph.repo.takeSavedFight()
                            val s = com.spellcast.duel.game.FightSave.summary(json)
                            if (json != null && s != null) nav.push(Screen.BossFight(s.boss, s.difficulty, json))
                        }
                    }, onContinueRush = { m ->
                        rootScope.launch {
                            // The run leaves its slot as it goes on; "שמור ויצא" puts it back.
                            val json = AppGraph.repo.takeRushSave(m)
                            if (json != null && com.spellcast.duel.game.RushSave.parse(json) != null) nav.push(Screen.BossRush(m.short, m.mega, json))
                        }
                    }) { b, hard ->
                        nav.push(Screen.BossIntro(b, hard))
                    }
                    is Screen.BossIntro -> BossIntroScreen(profile, screen.boss, screen.hard, onBack = { nav.back() }, onLoadout = { nav.push(Screen.Loadout) }) { d -> nav.replace(Screen.BossFight(screen.boss, d)) }
                    is Screen.Guide -> GuideScreen(profile, screen.topic, open = { nav.push(it) }) { nav.back() }
                    is Screen.GuideSpell -> GuideSpellScreen(profile, screen.spell, open = { nav.push(it) }) { nav.back() }
                    is Screen.Bestiary -> BestiaryScreen(profile, screen.start) { nav.back() }
                    is Screen.BossRush -> BossRushScreen(profile, screen.short, onExit = { nav.back() }, mega = screen.mega, resume = screen.resume)
                    Screen.SurvivalLobby -> SurvivalLobbyScreen(profile, onBack = { nav.back() }, onLoadout = { nav.push(Screen.Loadout) }, onStart = { nav.push(Screen.Survival) })
                    Screen.Survival -> SurvivalScreen(profile, onExit = { nav.back() })
                    Screen.Daily -> DailyScreen(profile, onBack = { nav.back() }, onLoadout = { nav.push(Screen.Loadout) }) { goal ->
                        nav.push(
                            when (goal) {
                                com.spellcast.duel.game.ChallengeGoal.SURVIVAL -> Screen.SurvivalLobby
                                com.spellcast.duel.game.ChallengeGoal.CAMPAIGN -> Screen.Campaign
                                else -> Screen.AiSelect
                            }
                        )
                    }
                    is Screen.BossFight -> BossFightScreen(
                        profile, screen.boss, screen.difficulty,
                        onExit = { nav.back() }, resume = screen.resume, startPhase = screen.startPhase,
                        onRetryEasy = { nav.replace(Screen.BossFight(screen.boss, BossDifficulty.EASY)) },
                    )
                }
            }
            // An opened gift covers everything; its sparks fly above it.
            GiftShow.now?.let { GiftOpening(it, profile) { GiftShow.now = null } }
            RewardLayer()
            DailyToast()
            // Newly unlocked spells are introduced one by one on the main menu.
            val fresh = profile.newSpells
            val newSpellShown = nav.current == Screen.Menu && profile.created && fresh.isNotEmpty() && GiftShow.now == null
            if (newSpellShown) {
                val sp = fresh.first()
                val scope = rememberCoroutineScope()
                NewSpellOverlay(
                    sp, fresh.size - 1,
                    onTrain = { scope.launch { AppGraph.repo.markSpellsSeen(listOf(sp)) }; nav.push(Screen.Training(sp)) },
                    onDone = { SoundEngine.play(Sfx.CLICK, 0.5f); scope.launch { AppGraph.repo.markSpellsSeen(listOf(sp)) } },
                )
            }
            // Rooms: a link that was tapped, and friends who call. Never in the middle of a fight.
            val free = profile.created && (nav.current.isMenu() || nav.current is Screen.Lobby || nav.current is Screen.GroupLobby)
            val linked by com.spellcast.duel.net.online.RoomLink.pending.collectAsState()
            val goTo = { code: String -> AppGraph.leaveGroup(); AppGraph.duelLink(context).stop(); nav.enterRoom(code) }
            val meeting = nav.current.let { it is Screen.Hub && it.hub == HubKind.MULTI || it is Screen.Lobby || it is Screen.GroupLobby }
            val card = friendsProfile.friendCard
            LaunchedEffect(linked, free, meeting, card) {
                val code = linked
                if (profile.created && card.isEmpty() && (meeting || code != null)) AppGraph.repo.makeFriendCard() // and comes back here with it
                else if (code != null && free) { com.spellcast.duel.net.online.RoomLink.pending.value = null; goTo(code) }
            }
            LaunchedEffect(free, onScreen, friendsProfile.friendCard, friendsProfile.name, friendsProfile.friends) {
                if (free && onScreen) com.spellcast.duel.net.online.Invites.listen(friendsProfile.friendCard, friendsProfile.name, friendsProfile.friends)
                else com.spellcast.duel.net.online.Invites.silence()
            }
            if (free) InviteBanner(goTo)
            // "גרסה חדשה זמינה!" waits for a menu: it never interrupts a duel, a lobby or training.
            val remoteCfg by com.spellcast.duel.remote.Remote.config.collectAsState()
            if (nav.current.isMenu() && remoteCfg.minVersion > com.spellcast.duel.BuildConfig.VERSION_CODE) UpdateRequiredOverlay()
            // After the app closed by a crash: the report is offered once, on a menu.
            if (nav.current.isMenu()) PendingCrashDialog()
            if (nav.current.isMenu() && !newSpellShown && update.showsDialog) {
                UpdateDialog(update, AppGraph.updater)
            }
          }
        }
        }
    }
}
