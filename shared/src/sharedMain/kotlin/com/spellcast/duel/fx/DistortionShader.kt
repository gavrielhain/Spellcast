package com.spellcast.duel.fx

/** The bending shader (AGSL on the phone, the same SkSL in the browser): each spot wobbles the picture with a little moving noise; each wave pushes it outwards along its ring. */
internal val DISTORTION_SHADER: String = buildString {
    append("uniform shader content;\nuniform float time;\n")
    for (i in 0 until Distortion.MAX_SPOTS) append("uniform float4 s$i;\n")
    for (i in 0 until Distortion.MAX_WAVES) append("uniform float4 w$i;\n")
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
    for (i in 0 until Distortion.MAX_SPOTS) append("    off += haze(p, s$i);\n")
    for (i in 0 until Distortion.MAX_WAVES) append("    off -= push(p, w$i);\n")
    append("    return content.eval(p + off);\n}\n")
}
