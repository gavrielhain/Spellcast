package com.spellcast.duel.game

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** On a slow device a frame can take a tenth of a second: a hit must not throw the opponent off the screen. */
@RunWith(RobolectricTestRunner::class)
class SlowFramesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun theOpponentComesBackAfterAHitWhateverTheFrameRate() {
        for (dt in listOf(1f / 120f, 1f / 60f, 0.05f, 0.07f, 0.1f, 0.2f)) {
            val engine = DuelEngine(Wizard("A", 0, 0, 10), Wizard("B", 0, 0, 10))
            val scene = DuelScene(context, engine, null, CastingSetup(null, InputMode.TOUCH), 10, false, {})
            while (engine.phase.value != Phase.FIGHT) scene.update(0.05f, 1080, 1920)
            val before = engine.foe.hp
            engine.castLocal(Spell.FIREBALL, true)
            var far = 0f
            var t = 0f
            while (t < 6f) { scene.update(dt, 1080, 1920); far = maxOf(far, abs(scene.foeRecoil)); t += dt }
            assertTrue("the spell hit (dt $dt)", engine.foe.hp < before)
            assertTrue("pushed a little, not away: $far (dt $dt)", far in 1f..150f)
            assertTrue("back in place: ${scene.foeRecoil} (dt $dt)", abs(scene.foeRecoil) < 1f)
        }
    }
}
