package com.spellcast.duel.trailer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.Lang
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.fx.SpellTex
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Renders the trailer from the game's own drawing code, frame by frame. It is a tool, not a test:
 * without `-Dtrailer.mode` nothing happens. See trailer/README.md; trailer/make.sh runs it all.
 *
 * - `preview`: a small picture every `trailer.every` frames, to look at.
 * - `video`: every shot as a graded 60 fps clip. Several copies of this class share the work.
 * - `sound`: the game's sound effects of every shot (its real mixer, in step with the film).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-w411dp-h891dp-xxhdpi")
abstract class TrailerRender {
    private val mode = System.getProperty("trailer.mode") ?: ""
    private val out = File(System.getProperty("trailer.out") ?: "build/trailer")
    private val only = System.getProperty("trailer.only")?.split(',')?.toSet()
    /** Names this run, so that its claims are not mixed up with an older run's. */
    private val run = System.getProperty("trailer.run") ?: "0"

    @Test
    fun render() {
        assumeTrue("only with -Dtrailer.mode", mode.isNotEmpty())
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Lang.setForTest(ctx, Lang.Code.EN)
        out.mkdirs()
        withSound = mode == "sound"
        SpellTex.warm()
        val kit = Kit(ctx, Fmt.of(System.getProperty("trailer.format") ?: "vertical"))
        if (withSound) {
            for (job in listOf(SoundEngine.Job.BASIC, SoundEngine.Job.REST)) SoundEngine.make(job, 0) { k, i, p -> SoundEngine.accept(k, i, p) }
            SoundEngine.setVolumes(0f, 1f, 1f, 1f)
        }
        for (shot in Film.shots().sortedByDescending { it.len }) {
            if (only != null && shot.id !in only) continue
            // Whoever creates the claim renders the shot.
            if (!File(out, "${shot.id}.$run.claim").createNewFile()) continue
            shot.kit = kit
            val t0 = System.nanoTime()
            when (mode) {
                "sound" -> sound(shot)
                "video" -> video(shot, kit)
                else -> preview(shot, kit)
            }
            println("trailer: ${shot.id} ${"%.1f".format((System.nanoTime() - t0) / 1e9)} s")
        }
    }

    private fun frames(shot: Shot) = Math.round(shot.len * FPS)

    /** Runs [shot], calling [each] with every finished frame. */
    private inline fun play(shot: Shot, kit: Kit, wanted: (Int) -> Boolean, each: (Int, Bitmap) -> Unit) {
        val f = kit.f
        val a = Bitmap.createBitmap(f.w, f.h, Bitmap.Config.ARGB_8888); val ca = Canvas(a)
        val b = Bitmap.createBitmap(f.w, f.h, Bitmap.Config.ARGB_8888); val cb = Canvas(b)
        val lens = Lens(f.w, f.h)
        shot.start()
        for (i in 0 until frames(shot)) {
            val t = i / FPS
            shot.step(t, 1f / FPS)
            if (!wanted(i)) continue
            ca.drawColor(0xFF000000.toInt())
            shot.blur = 0f; shot.split = 0f
            shot.draw(ca, t)
            if (shot.blur > 0.002f || shot.split > 0.0005f) { lens.apply(a, cb, shot.blur, shot.split); each(i, b) } else each(i, a)
        }
        a.recycle(); b.recycle()
    }

    private fun preview(shot: Shot, kit: Kit) {
        val every = (System.getProperty("trailer.every") ?: "10").toInt()
        val k = 360f / minOf(kit.f.w, kit.f.h)
        play(shot, kit, { it % every == 0 }) { i, bmp ->
            val s = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true)
            val at = Math.round((shot.from + i / FPS) * 1000)
            File(out, "%05d_%s.jpg".format(at, shot.id)).outputStream().use { s.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        }
    }

    private fun video(shot: Shot, kit: Kit) {
        val f = kit.f
        // The same grade on every shot: a soft bloom, deeper blacks, a little more color, a vignette.
        val grade = "format=gbrp,split[a][b];[b]scale=${f.w / 4}:${f.h / 4},colorlevels=rimin=0.42:gimin=0.42:bimin=0.42,gblur=sigma=11,scale=${f.w}:${f.h}:flags=bicubic[g];" +
            "[a][g]blend=all_mode=screen:all_opacity=0.5,eq=contrast=1.05:saturation=1.10:brightness=-0.008,vignette=angle=PI/8,format=yuv420p"
        // The order of the color bytes depends on the machine: ask with one red pixel.
        val one = ByteBuffer.allocate(4)
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFFF0000.toInt()); copyPixelsToBuffer(one) }
        val order = if (one.get(0).toInt() != 0) "rgba" else "bgra"
        val log = File(out, "${shot.id}.log")
        val p = ProcessBuilder(
            "ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", order, "-s", "${f.w}x${f.h}", "-r", "60", "-i", "-",
            "-filter_complex", grade, "-threads", "2", "-c:v", "libx264", "-preset", "veryfast", "-crf", "12", File(out, "${shot.id}.mp4").path,
        ).redirectErrorStream(true).redirectOutput(log).start()
        val buf = ByteBuffer.allocate(f.w * f.h * 4)
        p.outputStream.use { o -> play(shot, kit, { true }) { _, bmp -> buf.rewind(); bmp.copyPixelsToBuffer(buf); o.write(buf.array()) } }
        check(p.waitFor() == 0) { log.readText() }
    }

    /** The mixer runs exactly one film frame of sound per frame; the last sounds ring out for [TAIL] s. */
    private fun sound(shot: Shot) {
        shot.start()
        SoundEngine.clearForTest(); SoundEngine.setPen(false)
        val per = SoundEngine.RATE / FPS.toInt()
        val block = FloatArray(per * 2)
        repeat(60) { SoundEngine.mix(block) } // whatever the last shot left in the reverb
        val n = frames(shot); val tail = (TAIL * FPS).toInt()
        val bb = ByteBuffer.allocate((n + tail) * per * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until n + tail) {
            if (i < n) shot.step(i / FPS, 1f / FPS) else SoundEngine.setPen(false)
            SoundEngine.mix(block)
            for (v in block) bb.putFloat(v)
        }
        File(out, "${shot.id}.f32").writeBytes(bb.array())
        File(out, "${shot.id}.at").writeText("${shot.from}")
    }

    companion object {
        const val FPS = 60f
        const val TAIL = 2.5f
        var withSound = false
    }
}

class TrailerRender1 : TrailerRender()
class TrailerRender2 : TrailerRender()
class TrailerRender3 : TrailerRender()
