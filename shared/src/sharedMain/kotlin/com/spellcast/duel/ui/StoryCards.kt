package com.spellcast.duel.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossStory
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Story keys: the prologue, then one per chapter. */
object StoryKeys {
    const val PROLOGUE = "prologue"
    fun of(c: Chapter) = "ch_" + c.name
}

/** Where the boss came from and why it has to be beaten (boss intro and bestiary). */
@Composable
fun StoryPanel(boss: Boss, theme: Color, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth().testTag("storyPanel"), border = theme.copy(alpha = 0.7f)) {
        Text("📜 " + tr(R.string.story_backstory), style = glowStyle(theme, 17, FontWeight.Bold).copy(textAlign = TextAlign.Start))
        Text(BossStory.backstory(boss), color = Palette.text, fontSize = 15.sp, lineHeight = 22.sp)
        VerticalSpace(8.dp)
        Text("⚔ " + tr(R.string.story_why_fight), style = glowStyle(Palette.gold, 17, FontWeight.Bold).copy(textAlign = TextAlign.Start))
        Text(BossStory.reason(boss), color = Palette.cyan, fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic)
    }
}

/**
 * A full-screen story card: the prologue (the shattered Prism) when [chapter] is null, otherwise
 * the opening of a world. Taps don't reach the map underneath.
 */
@Composable
fun WorldStoryCard(chapter: Chapter?, onContinue: () -> Unit) {
    val theme = if (chapter != null) Color(chapter.theme) else Palette.violet
    val top = if (chapter != null) Color(chapter.skyTop) else Color(0xFF0A0618)
    val bottom = if (chapter != null) Color(chapter.skyBottom) else Color(0xFF241046)
    val appear = remember(chapter) { Animatable(0f) }
    LaunchedEffect(chapter) {
        SoundEngine.play(Sfx.GONG, 0.5f)
        appear.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 120f))
    }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(top.copy(alpha = 0.97f), bottom.copy(alpha = 0.97f), Color(0xF8050208))))
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("worldStory"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
                .graphicsLayer { alpha = appear.value.coerceIn(0f, 1f); translationY = (1f - appear.value) * 40.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (chapter == null) {
                PrismArt(Modifier.fillMaxWidth().height(190.dp))
                TitleText(tr(R.string.story_prologue_title), Palette.gold, 30)
            } else {
                Text(chapter.emoji, fontSize = 64.sp)
                Text(tr(R.string.story_chapter_x, chapter.number), color = Palette.dim, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                TitleText(chapter.hebrewName, theme, 32)
                Text(chapter.subtitle, color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            VerticalSpace(16.dp)
            Column(Modifier.fillMaxWidth().ornateFrame(theme, 20.dp, glow = 0.5f, fill = Color(0xE0100820)).padding(18.dp)) {
                Text(
                    if (chapter == null) BossStory.prologue else BossStory.chapter(chapter),
                    color = Palette.text, fontSize = 17.sp, lineHeight = 27.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            VerticalSpace(20.dp)
            MagicButton(tr(R.string.story_continue), Modifier.testTag("storyContinue"), color = theme, height = 56.dp, onClick = onContinue)
        }
    }
}

/** The Prism of Ages: a glowing crystal broken into drifting shards. */
@Composable
private fun PrismArt(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "prism").animateFloat(
        0f, 1000f, infiniteRepeatable(tween(1_000_000, easing = LinearEasing)), label = "t",
    )
    val colors = listOf(Color(0xFFFF7A1A), Color(0xFFA05CFF), Color(0xFF7FE0FF), Color(0xFFFFC85A), Color(0xFFFF2A6A),
        Color(0xFF5CE08A), Color(0xFF3AA8FF), Color(0xFFFFE08A), Color(0xFFB08CFF))
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        drawCircle(Brush.radialGradient(listOf(Color(0x88FFFFFF), Color(0x00FFFFFF)), Offset(cx, cy), r), r, Offset(cx, cy))
        // Shards drifting away from the empty center, each glowing in its world's color.
        for ((i, c) in colors.withIndex()) {
            val a = i * 2f * PI.toFloat() / colors.size + t * 0.15f
            val d = r * (0.55f + 0.08f * sin(t * 1.3f + i))
            val x = cx + cos(a) * d
            val y = cy + sin(a) * d * 0.7f
            val s = r * 0.16f
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.6f), c.copy(alpha = 0f)), Offset(x, y), s * 2.2f), s * 2.2f, Offset(x, y))
            rotate(a * 57.3f + t * 20f, Offset(x, y)) {
                val p = Path().apply {
                    moveTo(x, y - s); lineTo(x + s * 0.55f, y); lineTo(x, y + s * 0.8f); lineTo(x - s * 0.5f, y + s * 0.1f); close()
                }
                drawPath(p, Brush.linearGradient(listOf(Color.White, c), Offset(x, y - s), Offset(x, y + s)))
            }
        }
        // The cracked heart of the Prism.
        val p = Path().apply {
            moveTo(cx, cy - r * 0.3f); lineTo(cx + r * 0.18f, cy); lineTo(cx, cy + r * 0.3f); lineTo(cx - r * 0.18f, cy); close()
        }
        drawPath(p, Brush.linearGradient(listOf(Color.White, Color(0xFFB8A0FF), Color(0xFF4A2A8A)), Offset(cx, cy - r * 0.3f), Offset(cx, cy + r * 0.3f)), alpha = 0.55f)
    }
}
