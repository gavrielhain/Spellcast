// Hands the mixer's blocks of sound (interleaved left and right) to the speakers.
class SpellcastOut extends AudioWorkletProcessor {
  constructor() {
    super();
    this.queue = []; this.pos = 0; this.asked = 0;
    this.ahead = 4; // Blocks kept ready; grows when the computer is too busy to keep up.
    this.dry = 0;
    this.port.onmessage = (e) => {
      this.mixer = e.data;
      this.mixer.onmessage = (m) => { this.queue.push(m.data); this.asked--; };
    };
  }
  process(inputs, outputs) {
    const l = outputs[0][0], r = outputs[0][1] || l;
    let i = 0;
    while (i < l.length && this.queue.length) {
      const b = this.queue[0];
      while (i < l.length && this.pos < b.length) { l[i] = b[this.pos]; r[i++] = b[this.pos + 1]; this.pos += 2; }
      if (this.pos >= b.length) { this.queue.shift(); this.pos = 0; }
    }
    if (this.mixer) {
      if (i < l.length && ++this.dry % 8 === 0 && this.ahead < 12) this.ahead++;
      const need = this.ahead - this.queue.length - this.asked;
      if (need > 0) { this.asked += need; this.mixer.postMessage(need); }
    }
    return true;
  }
}
registerProcessor('spellcast-out', SpellcastOut);
