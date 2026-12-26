// Queue and playback state on top of the audio engine.
const { EventEmitter } = require('events');

const shuffled = (a) => { a = [...a]; for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };

class Player extends EventEmitter {
  constructor(engine, library, session, history) {
    super();
    Object.assign(this, { engine, library, session, history });
    this.pos = 0;
    this.at = Date.now();
    this.listened = 0;
    this.lastPos = null;
    this.loaded = false;
    this.failures = 0;
    engine.on('time', (t) => {
      if (this.lastPos != null && t > this.lastPos && t - this.lastPos < 2) this.listened += t - this.lastPos;
      this.lastPos = t; this.pos = t; this.at = Date.now();
      if (t > 1) this.failures = 0;
      this.emit('time');
    });
    engine.on('state', () => this.push());
    engine.on('advanced', () => {
      this.flushPlay();
      if (this.q.repeat !== 'one') this.q.index = this.#nextIndex();
      this.pos = 0; this.at = Date.now();
      this.queueNext(); this.save(); this.push(); this.emit('song');
      if (this.sleep?.mode === 'track') this.fireSleep();
    });
    engine.on('ended', () => {
      this.flushPlay();
      this.loaded = false; this.pos = 0;
      if (this.sleep?.mode === 'track') this.sleep = null;
      engine.set('pause', true).catch(() => {});
      this.push();
    });
    engine.on('error-file', (why) => {
      this.emit('notice', `Couldn't play "${this.song?.title}": ${why}`);
      this.loaded = false;
      if (++this.failures < Math.min(5, this.q.items.length) && !engine.next) this.next(true); else this.push();
    });
    engine.on('key', (k) => { if (k === 'toggle') this.toggle(); else if (k === 'play') this.setPaused(false); else if (k === 'pause') this.setPaused(true); else this[k]?.(); });
  }
  get q() { return this.session.data; }
  get song() { return this.library.byId(this.q.items[this.q.index]); }
  get playing() { return this.loaded && this.engine.props.pause === false; }

  #nextIndex() { const n = this.q.index + 1; return n < this.q.items.length ? n : this.q.repeat === 'all' ? 0 : -1; }

  queueNext() {
    let song = null;
    if (this.sleep?.mode !== 'track') {
      if (this.q.repeat === 'one') song = this.song;
      else { const i = this.#nextIndex(); if (i >= 0) song = this.library.byId(this.q.items[i]); }
    }
    if (this.loaded) this.engine.setNext(null).then(() => song && this.engine.setNext(song.file)).catch(() => {});
  }

  async start(index, { paused = false, start = 0 } = {}) {
    this.flushPlay();
    this.q.index = index;
    const s = this.song;
    if (!s) return this.push();
    this.pos = start; this.at = Date.now(); this.lastPos = null;
    this.loaded = true;
    this.emit('song');
    await this.engine.load(s.file, { paused, start });
    this.queueNext(); this.save(); this.push();
  }

  play(ids, index = 0, shuffle) {
    ids = ids.filter((id) => this.library.byId(id));
    if (!ids.length) return;
    if (shuffle != null) this.q.shuffle = shuffle;
    this.q.original = [...ids];
    if (this.q.shuffle) {
      const first = shuffle && !index ? null : ids[index];
      const rest = shuffled(first ? ids.filter((_, i) => i !== index) : ids);
      this.q.items = first ? [first, ...rest] : rest;
      index = 0;
    } else this.q.items = [...ids];
    return this.start(index);
  }
  next(auto) {
    let i = this.#nextIndex();
    if (i < 0) { if (auto || !this.q.items.length) { this.loaded = false; return this.push(); } i = 0; }
    return this.start(i);
  }
  prev() {
    if (this.pos > 4 || this.q.index <= 0) return this.seek(0);
    return this.start(this.q.index - 1);
  }
  async setPaused(p) {
    if (!this.loaded) { if (!p && this.song) await this.start(this.q.index, { start: this.pos }); return; }
    await this.engine.pause(p);
    this.at = Date.now(); this.save();
  }
  toggle() { return this.setPaused(this.playing); }
  async seek(t) {
    this.pos = t; this.at = Date.now(); this.lastPos = null;
    if (this.loaded) await this.engine.seek(t).catch(() => {});
    this.push();
  }

  add(ids, playNext) {
    if (!this.q.items.length) return this.play(ids);
    this.q.items.splice(playNext ? this.q.index + 1 : this.q.items.length, 0, ...ids);
    this.q.original.push(...ids);
    this.#changed();
  }
  move(from, to) {
    const cur = this.q.index;
    const [x] = this.q.items.splice(from, 1);
    this.q.items.splice(to, 0, x);
    this.q.index = from === cur ? to : from < cur && to >= cur ? cur - 1 : from > cur && to <= cur ? cur + 1 : cur;
    this.#changed();
  }
  remove(i) {
    if (i === this.q.index) return;
    const [x] = this.q.items.splice(i, 1);
    const o = this.q.original.indexOf(x);
    if (o >= 0) this.q.original.splice(o, 1);
    if (i < this.q.index) this.q.index--;
    this.#changed();
  }
  clear() { this.q.items = this.song ? [this.song.id] : []; this.q.original = [...this.q.items]; this.q.index = 0; this.#changed(); }
  setShuffle(on) {
    const cur = this.q.items[this.q.index];
    this.q.shuffle = on;
    if (this.q.items.length) {
      if (on) { this.q.items = [cur, ...shuffled(this.q.items.filter((_, i) => i !== this.q.index))]; this.q.index = 0; }
      else { this.q.items = [...this.q.original]; this.q.index = Math.max(0, this.q.items.indexOf(cur)); }
    }
    this.#changed();
  }
  setRepeat(r) { this.q.repeat = r; this.#changed(); }
  #changed() { this.queueNext(); this.save(); this.push(); }

  // After a rescan some songs may be gone.
  prune() {
    const cur = this.q.items[this.q.index];
    this.q.items = this.q.items.filter((id) => this.library.byId(id));
    this.q.original = this.q.original.filter((id) => this.library.byId(id));
    this.q.index = Math.max(0, this.q.items.indexOf(cur));
    this.#changed();
  }

  setSleep(s) {
    clearTimeout(this.sleepT);
    this.sleep = s && (s.mode === 'track' ? { mode: 'track' } : { mode: 'time', until: Date.now() + s.minutes * 60000 });
    if (this.sleep?.mode === 'time') this.sleepT = setTimeout(() => this.fireSleep(), s.minutes * 60000);
    this.queueNext(); this.push();
  }
  async fireSleep() {
    this.sleep = null;
    const v = this.engine.props.volume ?? 100;
    if (this.playing) { // gentle fade out
      const from = await this.engine.get('volume').catch(() => v);
      for (let i = 9; i >= 0; i--) { await this.engine.set('volume', from * i / 10).catch(() => {}); await new Promise((r) => setTimeout(r, 250)); }
      await this.setPaused(true);
      await this.engine.set('volume', from).catch(() => {});
    }
    this.push();
  }

  flushPlay() {
    const s = this.song;
    if (s && this.listened >= 10) { this.history.data.push([s.id, Date.now(), Math.round(this.listened)]); this.history.save(); this.emit('history'); }
    this.listened = 0; this.lastPos = null;
  }
  save() { this.q.pos = this.pos; this.session.save(); }
  snapshot() {
    const { items, index, shuffle, repeat } = this.q;
    return { items, index, shuffle, repeat, playing: this.playing, pos: this.pos, at: this.at, speed: this.engine.processing?.speed ? this.speed || 1 : 1, signal: this.engine.signal(), sleep: this.sleep || null };
  }
  push() { clearTimeout(this.pushT); this.pushT = setTimeout(() => this.emit('push'), 25); }
}
module.exports = { Player };
