package com.spellcast.duel.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import com.spellcast.duel.net.NearbyDuel

/** App-wide singletons. */
object AppGraph {
    lateinit var repo: ProfileRepository
        private set
    private var nearbyInstance: NearbyDuel? = null

    fun init(context: Context) {
        if (!::repo.isInitialized) repo = ProfileRepository(context.applicationContext)
    }

    fun nearby(context: Context): NearbyDuel =
        nearbyInstance ?: NearbyDuel(context.applicationContext).also { nearbyInstance = it }
}

sealed class Screen {
    object Splash : Screen()
    object Menu : Screen()
    object Training : Screen()
    object AiSelect : Screen()
    data class AiDuel(val difficulty: Difficulty) : Screen()
    object Lobby : Screen()
    object NetDuel : Screen()
    object Spellbook : Screen()
    data class ProfileEdit(val firstTime: Boolean) : Screen()
    object Settings : Screen()
    object Campaign : Screen()
    data class BossIntro(val boss: Boss, val hard: Boolean = false) : Screen()
    object BossRush : Screen()
    object SurvivalLobby : Screen()
    object Survival : Screen()
    data class BossFight(val boss: Boss, val difficulty: BossDifficulty = BossDifficulty.NORMAL) : Screen()
}

class Navigator(initial: Screen) {
    var stack by mutableStateOf(listOf(initial))
        private set
    val current: Screen get() = stack.last()
    fun push(s: Screen) { stack = stack + s }
    fun replace(s: Screen) { stack = stack.dropLast(1) + s }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun home() { stack = listOf(Screen.Menu) }
}

@Composable
fun AppRoot() {
    val nav = remember { Navigator(Screen.Splash) }
    val profile by AppGraph.repo.profile.collectAsState(initial = Profile(created = true))

    // Keep audio / haptics in sync with settings.
    LaunchedEffect(profile.sound, profile.music, profile.haptics) {
        SoundEngine.soundOn = profile.sound
        SoundEngine.musicOn = profile.music
        Haptics.enabled = profile.haptics
    }

    BackHandler(enabled = nav.stack.size > 1) { nav.back() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SpellcastTheme {
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "nav",
            ) { screen ->
                when (screen) {
                    Screen.Splash -> SplashScreen {
                        nav.replace(Screen.Menu)
                        if (!profile.created) nav.push(Screen.ProfileEdit(firstTime = true))
                    }
                    Screen.Menu -> MenuScreen(profile, nav)
                    Screen.Training -> TrainingScreen(profile) { nav.back() }
                    Screen.AiSelect -> AiSelectScreen(profile, onBack = { nav.back() }) { nav.push(Screen.AiDuel(it)) }
                    is Screen.AiDuel -> AiDuelScreen(profile, screen.difficulty, onExit = { nav.home() })
                    Screen.Lobby -> LobbyScreen(profile, onBack = { nav.back() }, onStart = { nav.push(Screen.NetDuel) })
                    Screen.NetDuel -> NetDuelScreen(profile, onExit = { nav.home() })
                    Screen.Spellbook -> SpellbookScreen(profile) { nav.back() }
                    is Screen.ProfileEdit -> ProfileScreen(profile, screen.firstTime) { nav.back() }
                    Screen.Settings -> SettingsScreen(profile) { nav.back() }
                    Screen.Campaign -> CampaignMapScreen(profile, onBack = { nav.back() }, onRush = { nav.push(Screen.BossRush) }) { b, hard ->
                        nav.push(Screen.BossIntro(b, hard))
                    }
                    is Screen.BossIntro -> BossIntroScreen(profile, screen.boss, screen.hard, onBack = { nav.back() }) { d -> nav.replace(Screen.BossFight(screen.boss, d)) }
                    Screen.BossRush -> BossRushScreen(profile, onExit = { nav.back() })
                    Screen.SurvivalLobby -> SurvivalLobbyScreen(profile, onBack = { nav.back() }, onStart = { nav.push(Screen.Survival) })
                    Screen.Survival -> SurvivalScreen(profile, onExit = { nav.back() })
                    is Screen.BossFight -> BossFightScreen(
                        profile, screen.boss, screen.difficulty,
                        onExit = { nav.back() },
                        onRetryEasy = { nav.replace(Screen.BossFight(screen.boss, BossDifficulty.EASY)) },
                    )
                }
            }
        }
    }
}
