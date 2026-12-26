// A small MQTT broker over WebSocket for the tests that let two players meet on this computer.
const crypto = require('crypto');

/** MQTT over WebSocket, as little as the game needs. */
function broker(server, seen) {
  const lines = new Map();
  server.on('upgrade', (q, s) => {
    const accept = crypto.createHash('sha1').update(q.headers['sec-websocket-key'] + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').digest('base64');
    s.write(`HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ${accept}\r\nSec-WebSocket-Protocol: mqtt\r\n\r\n`);
    const send = (b) => { const n = b.length; if (!s.destroyed) s.write(Buffer.concat([Buffer.from(n < 126 ? [0x82, n] : [0x82, 126, n >> 8, n & 255]), b])); };
    let raw = Buffer.alloc(0), mqtt = Buffer.alloc(0);
    s.on('error', () => {}); s.on('close', () => lines.delete(send));
    s.on('data', (d) => {
      raw = Buffer.concat([raw, d]);
      while (raw.length >= 6) {
        let n = raw[1] & 127, at = 2; if (n === 126) { n = raw.readUInt16BE(2); at = 4; }
        if (raw.length < at + 4 + n) break;
        const mask = raw.subarray(at, at + 4), body = Buffer.from(raw.subarray(at + 4, at + 4 + n)).map((b, i) => b ^ mask[i & 3]), kind = raw[0] & 15;
        raw = raw.subarray(at + 4 + n);
        if (kind === 8) { s.end(); return; }
        mqtt = Buffer.concat([mqtt, body]);
      }
      for (;;) {
        let len = 0, i = 1, whole = false;
        while (i < mqtt.length) { const b = mqtt[i]; len |= (b & 127) << (7 * (i - 1)); i++; if (!(b & 128)) { whole = true; break; } }
        if (!whole || mqtt.length < i + len) return;
        const packet = mqtt.subarray(0, i + len), b = mqtt.subarray(i, i + len), type = mqtt[0] >> 4; mqtt = mqtt.subarray(i + len);
        const text = (o) => b.subarray(o + 2, o + 2 + b.readUInt16BE(o)).toString();
        if (type === 1) send(Buffer.from([0x20, 2, 0, 0]));
        else if (type === 8) { lines.set(send, text(2)); send(Buffer.from([0x90, 3, b[0], b[1], 0])); }
        else if (type === 12) send(Buffer.from([0xD0, 0]));
        else if (type === 3) { seen.push(Buffer.from(packet)); for (const [to, topic] of lines) if (topic === text(0)) to(packet); }
      }
    });
  });
}

module.exports = broker;
