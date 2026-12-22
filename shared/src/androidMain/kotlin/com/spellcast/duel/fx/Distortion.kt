package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Heat haze and shockwave distortion on the GPU (graphics quality Ultra, Android 13+): the frame is
 * recorded once, then drawn through a small shader that bends it around hot spots (fire shots,
 * fresh explosions) and pushes it outwards along expanding shockwave rings.
 *
 * Anything that goes wrong (an old driver, a shader that will not compile) turns it off for good,
 * and the frame is simply drawn as is.
 */
class Distortion {
    private val impl: Any? = if (Build.VERSION.SDK_INT >= 33) runCatching { Impl() }.getOrNull() else null
    private var broken = false

    private val spots = FloatArray(MAX_SPOTS * 4)
    private val waves = FloatArray(MAX_WAVES * 4)
    private var nSpots = 0
    private var nWaves = 0

    /** Clears this frame's hot spots and waves. */
    fun reset() { nSpots = 0; nWaves = 0 }

    /** A hot spot at ([x], [y]) bending the picture within [radius] by up to [strength] pixels. */
    fun spot(x: Float, y: Float, radius: Float, strength: Float) {
        if (nSpots >= MAX_SPOTS || strength <= 0f) return
        val i = nSpots++ * 4
        spots[i] = x; spots[i + 1] = y; spots[i + 2] = radius; spots[i + 3] = strength
    }

    /** A shockwave ring of [radius] around ([x], [y]) pushing the picture out by up to [strength] pixels. */
    fun wave(x: Float, y: Float, radius: Float, strength: Float) {
        if (nWaves >= MAX_WAVES || strength <= 0f) return
        val i = nWaves++ * 4
        waves[i] = x; waves[i + 1] = y; waves[i + 2] = radius; waves[i + 3] = strength
    }

    val pending: Int get() = nSpots + nWaves

    /** True if this phone can bend the picture on [canvas]. */
    fun available(canvas: Canvas): Boolean = impl != null && !broken && canvas.isHardwareAccelerated

    /** Starts recording the frame when there is something to bend; null = draw straight to [canvas]. */
    fun begin(canvas: Canvas, w: Int, h: Int): Canvas? {
        if (pending == 0 || !available(canvas) || w <= 0 || h <= 0) return null
        return try {
            (impl as Impl).begin(w, h)
        } catch (e: Throwable) {
            broken = true; null
        }
    }

    /** Ends the recording and draws it bent onto [canvas]. */
    fun end(canvas: Canvas, time: Float) {
        for (i in nSpots * 4 until spots.size) spots[i] = 0f
        for (i in nWaves * 4 until waves.size) waves[i] = 0f
        try {
            (impl as Impl).end(canvas, spots, waves, time)
        } catch (e: Throwable) {
            broken = true
            com.spellcast.duel.diag.ErrorLog.recovered("distortion", e)
        }
    }

    @RequiresApi(33)
    private class Impl {
        private val node = RenderNode("distort")
        private val shader = RuntimeShader(SHADER)
        private var lastW = -1
        private var lastH = -1
        private val one = FloatArray(4)

        fun begin(w: Int, h: Int): Canvas {
            if (w != lastW || h != lastH) {
                lastW = w; lastH = h
                node.setPosition(0, 0, w, h)
            }
            return node.beginRecording(w, h)
        }

        fun end(canvas: Canvas, spots: FloatArray, waves: FloatArray, time: Float) {
            node.endRecording()
            for (i in 0 until MAX_SPOTS) {
                System.arraycopy(spots, i * 4, one, 0, 4)
                shader.setFloatUniform("s$i", one)
            }
            for (i in 0 until MAX_WAVES) {
                System.arraycopy(waves, i * 4, one, 0, 4)
                shader.setFloatUniform("w$i", one)
            }
            shader.setFloatUniform("time", time % 100f)
            node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
            canvas.drawRenderNode(node)
        }
    }

    companion object {
        const val MAX_SPOTS = 6
        const val MAX_WAVES = 3

        /** AGSL: each spot wobbles the picture with a little moving noise; each wave pushes it outwards along its ring. */
        val SHADER: String = buildString {
            append("uniform shader content;\nuniform float time;\n")
            for (i in 0 until MAX_SPOTS) append("uniform float4 s$i;\n")
            for (i in 0 until MAX_WAVES) append("uniform float4 w$i;\n")
            append(
                """
                float2 haze(float2 p, float4 s) {
                    if (s.w <= 0.0) return float2(0.0);
                    float d = distance(p, s.xy);
                    float f = 1.0 - smoothstep(0.0, s.z, d);
                    return float2(sin(p.y * 0.075 + time * 13.0), cos(p.x * 0.07 + time * 10.0 + p.y * 0.02)) * s.w * f;
                }
                float2 push(float2 p, float4 w) {
                    if (w.w <= 0.0) return float2(0.0);
                    float2 v = p - w.xy;
                    float d = length(v);
                    if (d < 0.001) return float2(0.0);
                    float band = 1.0 - smoothstep(0.0, 46.0, abs(d - w.z));
                    return v / d * band * w.w;
                }
                half4 main(float2 p) {
                    float2 off = float2(0.0);
                """.trimIndent(),
            )
            append("\n")
            for (i in 0 until MAX_SPOTS) append("    off += haze(p, s$i);\n")
            for (i in 0 until MAX_WAVES) append("    off -= push(p, w$i);\n")
            append("    return content.eval(p + off);\n}\n")
        }
    }
}
