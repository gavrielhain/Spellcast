'use strict';
// The page around the game: loading, fullscreen, the browser's Back, and working offline.
(function () {
  var he = true;
  try { he = localStorage.getItem('spellcast/prefs:spellcast_lang:lang') !== 'sen'; } catch (e) {}
  var note = document.getElementById('note');
  var bar = document.querySelector('#bar i');
  window.scProgress = function (part) { if (bar) bar.style.width = Math.round(4 + part * 96) + '%'; };
  window.scFail = function (why) {
    note.textContent = (he ? 'המשחק לא נטען. אפשר לרענן את הדף, או לנסות בדפדפן מעודכן:\nChrome 119, Firefox 120, Safari 18.2 ומעלה.' : 'The game did not load. Refresh the page, or try an up-to-date browser:\nChrome 119, Firefox 120, Safari 18.2 or newer.') + (why ? '\n(' + why + ')' : '');
  };

  // The newest kind of WebAssembly (with garbage collection) is needed: a tiny module that uses it.
  var gc = false;
  try { gc = WebAssembly.validate(new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 95, 1, 120, 0])); } catch (e) {}
  if (!gc) { window.scFail(''); return; }

  // Fullscreen: the button beside the arena on a computer; the game's settings on a phone.
  var root = document.documentElement;
  window.scCanFull = !!(root.requestFullscreen || root.webkitRequestFullscreen);
  window.scIsFull = function () { return !!(document.fullscreenElement || document.webkitFullscreenElement); };
  window.scFull = function () {
    if (window.scIsFull()) (document.exitFullscreen || document.webkitExitFullscreen).call(document);
    else { var p = (root.requestFullscreen || root.webkitRequestFullscreen).call(root); if (p && p.catch) p.catch(function () {}); }
  };
  var full = document.getElementById('full');
  if (window.scCanFull) { full.classList.add('can'); full.onclick = function () { window.scFull(); full.blur(); }; }

  document.addEventListener('contextmenu', function (e) { if (e.target.closest && e.target.closest('#game')) e.preventDefault(); });
  document.addEventListener('gesturestart', function (e) { e.preventDefault(); });

  // Sound: two workers make it (see AudioOut.kt), a worklet plays it. Browsers allow sound only
  // after the first touch, click or key.
  window.scAudio = (function () {
    var mixer = null, ctx = null, rate = 44100, hidden = false;
    function worker(name) { return new Worker('audio/worker.js', { name: name }); }
    function open() {
      if (ctx) { if (ctx.state !== 'running' && !hidden) ctx.resume(); return; }
      var AC = window.AudioContext || window.webkitAudioContext;
      if (!AC || !mixer) return;
      try { ctx = new AC({ sampleRate: rate, latencyHint: 'interactive' }); } catch (e) { return; }
      if (!ctx.audioWorklet) return;
      ctx.audioWorklet.addModule('audio-worklet.js').then(function () {
        var node = new AudioWorkletNode(ctx, 'spellcast-out', { numberOfInputs: 0, outputChannelCount: [2] });
        var ch = new MessageChannel();
        node.port.postMessage(ch.port1, [ch.port1]);
        mixer.postMessage({ out: ch.port2 }, [ch.port2]);
        node.connect(ctx.destination);
        window.scNode = node;
      }).catch(function () {});
      ctx.resume();
    }
    ['pointerdown', 'pointerup', 'touchend', 'keydown', 'click'].forEach(function (n) { window.addEventListener(n, open, true); });
    return {
      start: function (r) {
        if (mixer || !window.Worker) return;
        rate = r;
        try {
          var synth = worker('synth');
          mixer = worker('mixer');
          var ch = new MessageChannel();
          synth.postMessage({ mixer: ch.port1 }, [ch.port1]);
          mixer.postMessage({ synth: ch.port2 }, [ch.port2]);
        } catch (e) { mixer = null; }
      },
      send: function (c, a, b, x, y, once) {
        // A sound asked for while nothing can be heard is not kept for later.
        if (mixer && (!once || (ctx && ctx.state === 'running'))) mixer.postMessage({ c: c, a: a, b: b, x: x, y: y });
      },
      hide: function (h) { hidden = h; if (ctx) { if (h) ctx.suspend(); else ctx.resume(); } },
      state: function () { return ctx ? ctx.state : 'none'; }
    };
  })();
  document.addEventListener('visibilitychange', function () { window.scAudio.hide(document.visibilityState !== 'visible'); });

  // Offline play and quick starts: the files are kept by a service worker.
  // On a developer's machine only when asked (?offline), so a new build is never hidden by an old one.
  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.search === '?offline')) {
    navigator.serviceWorker.register('sw.js').then(function () { return navigator.serviceWorker.ready; }).then(function (r) {
      // Once the game is up, the rest of the files are kept too: the next visit works without internet.
      setTimeout(function () { r.active.postMessage('keep'); }, 5000);
    }).catch(function () {});
    window.scUpdate = function () {
      navigator.serviceWorker.getRegistration().then(function (r) { return r && r.update(); }).catch(function () {}).then(function () {
        return caches.keys().then(function (ks) { return Promise.all(ks.map(function (k) { return caches.delete(k); })); });
      }).catch(function () {}).then(function () { location.reload(); });
    };
  }

  window.scProgress(0.05);
  var s = document.createElement('script');
  s.src = 'spellcast.js';
  s.onerror = function () { window.scFail(''); };
  document.body.appendChild(s);
})();

// The arithmetic that keeps online rooms private (used by net/online/Crypto.kt), by the browser's
// own WebCrypto. Answers to gcm() come in the order the calls were made.
window.scSeal = (function () {
  var S = window.crypto && crypto.subtle, keys = new Map(), tail = Promise.resolve();
  function quiet(p) { return p.catch(function () { return null; }); }
  function aes(raw) {
    var id = String.fromCharCode.apply(null, new Uint8Array(raw.buffer, raw.byteOffset, raw.length));
    var k = keys.get(id);
    if (!k) {
      if (keys.size > 64) keys.clear();
      k = S.importKey('raw', raw, 'AES-GCM', false, ['encrypt', 'decrypt']);
      keys.set(id, k);
    }
    return k;
  }
  return {
    pbkdf2: function (pass, salt, rounds, bytes, done) {
      quiet(S.importKey('raw', pass, 'PBKDF2', false, ['deriveBits']).then(function (k) {
        return S.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: salt, iterations: rounds }, k, bytes * 8);
      })).then(done);
    },
    pair: function (done) {
      S.generateKey({ name: 'ECDH', namedCurve: 'P-256' }, false, ['deriveBits']).then(function (p) {
        return S.exportKey('raw', p.publicKey).then(function (pub) { done(p, pub); });
      });
    },
    agree: function (pair, theirs, salt, info, bytes, done) {
      quiet(S.importKey('raw', theirs, { name: 'ECDH', namedCurve: 'P-256' }, false, []).then(function (pub) {
        return S.deriveBits({ name: 'ECDH', public: pub }, pair.privateKey, 256);
      }).then(function (secret) { return S.importKey('raw', secret, 'HKDF', false, ['deriveBits']); }).then(function (k) {
        return S.deriveBits({ name: 'HKDF', hash: 'SHA-256', salt: salt, info: info }, k, bytes * 8);
      })).then(done);
    },
    gcm: function (seal, key, nonce, about, data, done) {
      var how = { name: 'AES-GCM', iv: nonce, additionalData: about, tagLength: 128 };
      var work = quiet(aes(key).then(function (k) { return seal ? S.encrypt(how, k, data) : S.decrypt(how, k, data); }));
      tail = tail.then(function () { return work; }).then(function (r) {
        try { done(r); } catch (e) { setTimeout(function () { throw e; }); }
      });
    }
  };
})();

// A connection straight to another player's device (used by net/online/Rtc.kt), by the browser's own
// WebRTC. The other side may be a browser or the app: the same two channels, the same three signals.
window.scRtc = function (offers, stun, signal, opened, bytes, closed) {
  if (!window.RTCPeerConnection) return null;
  var pc;
  try {
    pc = new RTCPeerConnection({ iceServers: stun.split(' ').map(function (u) { return { urls: u }; }), bundlePolicy: 'max-bundle' });
  } catch (e) { return null; }
  var dead = false, early = [], described = false, chain = Promise.resolve();
  function fail(why) { if (!dead) closed(String(why)); }
  function later(f) { chain = chain.then(function () { if (!dead) return f(); }).catch(function (e) { fail(e && e.name || 'error'); }); }
  var ordered = pc.createDataChannel('r', { negotiated: true, id: 0, ordered: true });
  var fast = pc.createDataChannel('f', { negotiated: true, id: 1, ordered: false, maxRetransmits: 0 });
  [ordered, fast].forEach(function (c) {
    c.binaryType = 'arraybuffer';
    c.onopen = function () { if (!dead && ordered.readyState === 'open' && fast.readyState === 'open') opened(); };
    c.onmessage = function (e) { if (!dead && typeof e.data !== 'string') bytes(new Int8Array(e.data)); };
    c.onclose = function () { fail('closed'); };
  });
  pc.onicecandidate = function (e) {
    var c = e.candidate;
    if (!dead && c && c.candidate && !/ tcp /i.test(c.candidate)) signal('c\n' + (c.sdpMid || '0') + '\n' + (c.sdpMLineIndex || 0) + '\n' + c.candidate);
  };
  pc.onconnectionstatechange = function () { if (pc.connectionState === 'failed') fail('no way through'); };
  function describe(d) {
    return pc.setLocalDescription(d).then(function () { if (!dead) signal((d.type === 'offer' ? 'o' : 'a') + '\n' + d.sdp); });
  }
  if (offers) later(function () { return pc.createOffer().then(describe); });
  return {
    signal: function (text) {
      var at = text.indexOf('\n'), kind = text.slice(0, at), rest = text.slice(at + 1);
      later(function () {
        if (kind === 'c') {
          var p = rest.split('\n'), ice = { sdpMid: p[0], sdpMLineIndex: +p[1], candidate: p[2] };
          // An address this browser cannot use is no reason to give up on the others.
          if (described) return pc.addIceCandidate(ice).catch(function () {});
          early.push(ice);
          return;
        }
        return pc.setRemoteDescription({ type: kind === 'o' ? 'offer' : 'answer', sdp: rest }).then(function () {
          described = true;
          early.forEach(function (i) { pc.addIceCandidate(i).catch(function () {}); });
          early = [];
          if (kind === 'o') return pc.createAnswer().then(describe);
        });
      });
    },
    send: function (b, quick) {
      var c = quick ? fast : ordered;
      // Old news is not worth a queue.
      if (dead || c.readyState !== 'open' || (quick && c.bufferedAmount > 4096)) return;
      try { c.send(b); } catch (e) { }
    },
    close: function () { if (dead) return; dead = true; try { pc.close(); } catch (e) { } }
  };
};
