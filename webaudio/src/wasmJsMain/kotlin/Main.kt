import com.spellcast.duel.audio.AudioWorker

/** Runs inside a Web Worker (see page.js), never in the page. */
fun main() = AudioWorker.start()
