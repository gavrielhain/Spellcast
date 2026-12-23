# The Spellcast trailer

45 seconds, 60 fps, in two shapes: `spellcast_trailer_vertical.mp4` (1080x1920) and
`spellcast_trailer_horizontal.mp4` (1920x1080). Both are also in the release
[trailer](https://github.com/gavrielhain/Spellcast/releases/tag/trailer).

Nothing is screen-recorded: every frame is drawn by the game's own code, one 1/60 s at a time.
The fights are real fights (engine, shape recognition, effects) with scripted input, camera and speed.

    trailer/make.sh setup      # once: Python packages and the narrator's model (~340 MB)
    trailer/make.sh preview    # small pictures in trailer/build, about a minute
    trailer/make.sh all        # everything, about half an hour

| What | Where |
| --- | --- |
| Storyboard: shots, times, spells, bosses, titles | `Film` in `shared/src/androidUnitTest/.../trailer/TrailerShots.kt` |
| Camera, titles, slow motion, lens effects | `TrailerKit.kt` next to it |
| Rendering, color grade, the game's own sounds | `TrailerRender.kt` (does nothing in a normal test run) |
| Times of the music and the narration | `film.py` |
| Narrator | `voice.py`: [Kokoro](https://github.com/thewh1teagle/kokoro-onnx) (Apache 2.0), a blend of two voices, a little deeper, with some room |
| Music | `music.py`: synthesized from nothing, 120 BPM in D minor; all cuts are on its beats |
| Mix | `mix.py`: ducking under the voice and the big hits, limiter, -13 LUFS |

Combo numbers in the titles come from the game's data. The title font is Cinzel (`fonts/OFL.txt`).
