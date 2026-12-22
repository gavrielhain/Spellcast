package com.spellcast.duel.audio

import org.khronos.webgl.Float32Array
import org.khronos.webgl.Int16Array
import org.khronos.webgl.get
import org.khronos.webgl.set

/*
 * The browser's sound has four parts, so that it never waits for the game or the other way around:
 *   the page        sends commands ("play this sound") and does no sound work itself;
 *   a mixer worker  runs SoundEngine and makes blocks of sound a moment before they are heard;
 *   a synth worker  makes the sounds, music and voices, and gives them to the mixer;
 *   a worklet       (audio-worklet.js) hands the blocks to the speakers.
 * Both workers run the small program of :webaudio, which calls [AudioWorker.start].
 */
internal object AudioOut {
    enum class Role { PAGE, MIXER, SYNTH }
    var role = Role.PAGE

    private val last = arrayOfNulls<FloatArray>(SoundEngine.Cmd.entries.size)

    /** Starts both workers now (making the sounds takes a few seconds); sound begins at the first touch. */
    fun start() = jsStartAudio(SoundEngine.RATE)

    /** On the page: sends the command to the mixer. In a worker: false, so the engine does it. */
    fun forward(c: SoundEngine.Cmd, a: Float = 0f, b: Float = 0f, x: Float = 0f, y: Float = 0f): Boolean {
        if (role != Role.PAGE) return false
        if (!c.once) {
            // Set every frame by some screens: only changes are sent.
            val l = last[c.ordinal]
            if (l != null && l[0] == a && l[1] == b && l[2] == x && l[3] == y && c != SoundEngine.Cmd.PREVIEW) return true
            last[c.ordinal] = floatArrayOf(a, b, x, y)
            if (c == SoundEngine.Cmd.PAUSE) last[SoundEngine.Cmd.RESUME.ordinal] = null
            if (c == SoundEngine.Cmd.RESUME) last[SoundEngine.Cmd.PAUSE.ordinal] = null
            if (c == SoundEngine.Cmd.VOLUMES) last[SoundEngine.Cmd.PREVIEW.ordinal] = null
        }
        jsCommand(c.ordinal, a.toDouble(), b.toDouble(), x.toDouble(), y.toDouble(), c.once)
        return true
    }

    /** In the mixer: asks the synth worker for the sounds of [job]. */
    fun build(job: SoundEngine.Job, id: Int): Boolean {
        if (role != Role.MIXER) return false
        jsAsk(job.ordinal, id)
        return true
    }
}

private fun jsStartAudio(rate: Int): Unit = js("{ if (window.scAudio) window.scAudio.start(rate); }")
private fun jsCommand(c: Int, a: Double, b: Double, x: Double, y: Double, once: Boolean): Unit =
    js("{ if (window.scAudio) window.scAudio.send(c, a, b, x, y, once); }")
private fun jsAsk(job: Int, id: Int): Unit = js("self.scSynth.postMessage({ job: job, id: id })")

private fun jsIsMixer(): Boolean = js("self.name === 'mixer'")
private fun jsOnCommand(f: (Int, Double, Double, Double, Double) -> Unit): Unit = js("{ self.scCommand = f; }")
private fun jsOnSound(f: (String, Int, JsArray<JsAny>) -> Unit): Unit = js("{ self.scSound = f; }")
private fun jsOnNeed(f: (Int) -> Unit): Unit = js("{ self.scNeed = f; }")
private fun jsOnJob(f: (Int, Int) -> Unit): Unit = js("{ self.scJob = f; }")
private fun jsBlock(b: Float32Array): Unit = js("self.scOut.postMessage(b, [b.buffer])")
private fun jsSound(kind: String, id: Int, parts: JsArray<JsAny>): Unit =
    js("self.scMixer.postMessage({ kind: kind, id: id, parts: parts }, parts.map(function (p) { return p.buffer; }))")
/** Everything is in place: handles the messages that came while the program was loading. */
private fun jsReady(): Unit = js(
    """{
    self.scOnPort = function (d) {
        if (d.out) { self.scOut = d.out; d.out.onmessage = function (e) { self.scNeed(e.data); }; }
        else if (d.synth) { self.scSynth = d.synth; d.synth.onmessage = function (e) { self.scSound(e.data.kind, e.data.id, e.data.parts); }; self.scPortReady(); }
        else if (d.mixer) { self.scMixer = d.mixer; d.mixer.onmessage = function (e) { self.scJob(e.data.job, e.data.id); }; }
        else self.scCommand(d.c, d.a, d.b, d.x, d.y);
    };
    var early = self.scEarly || []; self.scEarly = null;
    early.forEach(function (d) { self.scOnPort(d); });
    }"""
)
private fun jsPortReady(f: () -> Unit): Unit = js("{ self.scPortReady = f; }")
private fun jsLog(s: String): Unit = js("console.warn(s)")

private fun isFloats(a: JsAny): Boolean = js("a instanceof Float32Array")

/** The program of the two sound workers. */
object AudioWorker {
    fun start() {
        if (jsIsMixer()) mixer() else synth()
        jsReady()
    }

    private fun mixer() {
        AudioOut.role = AudioOut.Role.MIXER
        jsOnCommand { c, a, b, x, y ->
            runCatching { SoundEngine.run(SoundEngine.Cmd.entries[c], a.toFloat(), b.toFloat(), x.toFloat(), y.toFloat()) }.onFailure { jsLog(it.toString()) }
        }
        jsOnSound { kind, id, parts ->
            val list = List(parts.length) { i ->
                val p = parts[i]!!
                if (isFloats(p)) { val f = p.unsafeCast<Float32Array>(); FloatArray(f.length) { f[it] } }
                else { val s = p.unsafeCast<Int16Array>(); ShortArray(s.length) { s[it] } }
            }
            runCatching { SoundEngine.accept(kind, id, list) }.onFailure { jsLog("$kind $id $it") }
        }
        val out = FloatArray(SoundEngine.BLOCK * 2)
        jsOnNeed { blocks ->
            repeat(blocks) {
                SoundEngine.nextBlock(out)
                val b = Float32Array(out.size)
                for (i in out.indices) b[i] = out[i]
                jsBlock(b)
            }
        }
        jsPortReady {
            AudioOut.build(SoundEngine.Job.BASIC, 0)
            AudioOut.build(SoundEngine.Job.REST, 0)
        }
    }

    private fun synth() {
        AudioOut.role = AudioOut.Role.SYNTH
        jsOnJob { job, id ->
            runCatching {
                SoundEngine.make(SoundEngine.Job.entries[job], id) { kind, n, parts ->
                    val a = JsArray<JsAny>()
                    for ((i, p) in parts.withIndex()) a[i] = when (p) {
                        is FloatArray -> Float32Array(p.size).also { f -> for (k in p.indices) f[k] = p[k] }
                        else -> (p as ShortArray).let { s -> Int16Array(s.size).also { f -> for (k in s.indices) f[k] = s[k] } }
                    }
                    jsSound(kind, n, a)
                }
            }.onFailure { jsLog("synth $job $id $it") }
        }
    }
}
