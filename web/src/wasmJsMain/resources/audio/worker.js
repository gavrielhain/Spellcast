// A sound worker (the mixer or the synth, by its name). Messages that come before the program
// has loaded wait in scEarly.
self.scEarly = [];
self.onmessage = function (e) { if (self.scOnPort) self.scOnPort(e.data); else self.scEarly.push(e.data); };
importScripts('spellcast-audio.js');
