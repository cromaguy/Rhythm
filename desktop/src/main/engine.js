// Audio engine: drives a bundled mpv process over its JSON IPC pipe.
// WASAPI exclusive mode bypasses the Windows mixer, so files reach the DAC at their native format.
const { spawn, execFile } = require('child_process');
const { EventEmitter } = require('events');
const net = require('net');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const EQ_BANDS = [31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000];
const OBSERVE = ['time-pos', 'duration', 'pause', 'audio-params', 'audio-out-params', 'audio-device-list', 'core-idle'];
const RELEASE_AFTER_MS = 4000;

class Engine extends EventEmitter {
  constructor(exe, pidFile) {
    super();
    this.exe = exe;
    this.pidFile = pidFile;
    this.reqId = 0;
    this.pending = new Map();
    this.props = {};
    this.exclusiveWanted = false;
    this.exclusiveNow = false;
    this.current = null;
    this.next = null;
    this.closing = false;
  }

  async start() {
    await this.#killStale();
    const pipe = `\\\\.\\pipe\\rhythm-${process.pid}-${crypto.randomBytes(8).toString('hex')}`;
    this.proc = spawn(this.exe, [
      '--no-config', '--idle=yes', '--vid=no', '--audio-display=no', '--force-window=no', '--no-terminal',
      '--ytdl=no', '--load-scripts=no', '--ao=wasapi',
      // The driver default (often 10 ms) replays stale audio when Windows is briefly busy, which sounds robotic.
      '--wasapi-exclusive-buffer=100000', '--audio-client-name=Rhythm', '--gapless-audio=weak',
      '--prefetch-playlist=yes', '--volume-max=100', '--audio-fallback-to-null=no', '--sub-auto=no', '--audio-file-auto=no',
      '--input-default-bindings=no', '--media-controls=yes', '--keep-open=no', `--input-ipc-server=${pipe}`,
    ], { windowsHide: true, stdio: 'ignore' });
    if (this.proc.pid) fs.writeFileSync(this.pidFile, String(this.proc.pid));
    this.proc.on('error', (e) => this.emit('fatal', e.message));
    this.proc.on('exit', () => { if (!this.closing) this.emit('fatal', 'The audio engine stopped.'); });
    this.sock = await this.#connect(pipe);
    let buf = '';
    this.sock.setEncoding('utf8');
    this.sock.on('data', (d) => {
      buf += d;
      let i;
      while ((i = buf.indexOf('\n')) >= 0) {
        const line = buf.slice(0, i);
        buf = buf.slice(i + 1);
        if (line.trim()) { try { this.#message(JSON.parse(line)); } catch (e) { console.error('mpv message', e); } }
      }
    });
    this.sock.on('error', () => {});
    OBSERVE.forEach((p, i) => this.cmd('observe_property', i + 1, p).catch(() => {}));
    // Hardware media keys / the Windows media overlay arrive as key presses.
    for (const [key, action] of [['NEXT', 'next'], ['PREV', 'prev'], ['PLAYPAUSE', 'toggle'], ['PLAY', 'play'], ['PAUSE', 'pause'], ['STOP', 'pause'],
      ['PLAYONLY', 'play'], ['PAUSEONLY', 'pause']]) {
      this.cmd('keybind', key, `script-message rhythm-key ${action}`).catch(() => {});
    }
  }

  // If a previous run crashed, its mpv may still be playing.
  #killStale() {
    return new Promise((resolve) => {
      let pid;
      try { pid = parseInt(fs.readFileSync(this.pidFile, 'utf8'), 10); } catch { return resolve(); }
      if (!pid) return resolve();
      const q = `$p=Get-Process -Id ${pid} -ErrorAction SilentlyContinue; if($p -and $p.Path -eq '${path.resolve(this.exe).replace(/'/g, "''")}'){Stop-Process -Id ${pid} -Force}`;
      execFile('powershell.exe', ['-NoProfile', '-Command', q], { windowsHide: true, timeout: 8000 }, () => resolve());
    });
  }

  #connect(pipe) {
    return new Promise((resolve, reject) => {
      const deadline = Date.now() + 15000;
      const attempt = () => {
        const s = net.connect(pipe);
        s.once('connect', () => { s.removeAllListeners('error'); resolve(s); });
        s.once('error', () => { if (Date.now() > deadline || this.closing) reject(new Error('Could not start the audio engine')); else setTimeout(attempt, 60); });
      };
      attempt();
    });
  }

  cmd(...command) {
    return new Promise((resolve, reject) => {
      if (!this.sock || this.sock.destroyed) return reject(new Error('Audio engine is not running'));
      const request_id = ++this.reqId;
      this.pending.set(request_id, { resolve, reject, command });
      this.sock.write(JSON.stringify({ command, request_id }) + '\n');
    });
  }
  set(name, value) { return this.cmd('set_property', name, value); }
  get(name) { return this.cmd('get_property', name); }

  #message(m) {
    if (m.request_id && this.pending.has(m.request_id)) {
      const p = this.pending.get(m.request_id);
      this.pending.delete(m.request_id);
      if (m.error === 'success') p.resolve(m.data); else p.reject(new Error(`${p.command[0]}: ${m.error}`));
      return;
    }
    if (m.event === 'property-change') {
      this.props[m.name] = m.data;
      if (m.name === 'time-pos') { if (typeof m.data === 'number' && !this.opening) this.emit('time', m.data); }
      else if (m.name === 'audio-device-list') this.emit('devices', m.data || []);
      else if (['pause', 'audio-params', 'audio-out-params', 'duration', 'core-idle'].includes(m.name)) this.emit('state');
    } else if (m.event === 'start-file') {
      this.opening = true; // position updates still in flight belong to the previous file
      if (this.nextId && m.playlist_entry_id === this.nextId) this.#advanced();
    } else if (m.event === 'file-loaded') {
      this.opening = false;
      if (this.seekTo != null) { this.seek(this.seekTo).catch(() => {}); this.seekTo = null; }
    } else if (m.event === 'end-file') {
      if (m.reason === 'error') this.opening = false;
      if (m.reason === 'error') this.#failed(m.file_error || 'Could not play this file');
      else if (m.reason === 'eof' && !this.next) this.emit('ended');
    } else if (m.event === 'client-message' && m.args?.[0] === 'rhythm-key') this.emit('key', m.args[1]);
  }

  // mpv rolled over to the queued file by itself (gapless).
  #advanced() {
    this.current = this.next;
    this.next = null;
    this.nextId = 0;
    this.cmd('playlist-remove', 0).catch(() => {});
    this.emit('advanced');
  }

  async #failed(reason) {
    // The device may refuse exclusive mode (busy, or format unsupported): fall back to shared once.
    if (/audio output/i.test(reason) && this.exclusiveNow) {
      this.exclusiveNow = false;
      this.exclusiveBlocked = true;
      this.emit('notice', 'This output refused exclusive mode, so Rhythm switched to shared mode.');
      await this.set('audio-exclusive', false).catch(() => {});
      if (this.current) await this.cmd('loadfile', this.current, 'replace').catch(() => {});
      const n = this.next;
      this.next = null;
      if (n) await this.setNext(n).catch(() => {});
      return;
    }
    this.emit('error-file', reason);
  }

  async load(file, { start = 0, paused = false } = {}) {
    this.current = file;
    this.next = null;
    this.nextId = 0;
    clearTimeout(this.releaseTimer);
    await this.#holdDevice(!paused);
    await this.set('pause', paused);
    this.opening = true;
    this.seekTo = null;
    await this.cmd('loadfile', file, 'replace', -1, start > 0 ? `start=${start}` : '');
  }

  // A seek that arrives while a file is still opening waits for it.
  async seek(t) {
    if (this.opening) this.seekTo = t;
    else await this.cmd('seek', t, 'absolute+exact');
  }

  async setNext(file) {
    if (file === this.next) return;
    this.next = null;
    this.nextId = 0;
    await this.cmd('playlist-clear').catch(() => {}); // keeps the current entry
    if (!file) return;
    this.next = file;
    const r = await this.cmd('loadfile', file, 'append');
    if (this.next === file) this.nextId = r?.playlist_entry_id || 0;
  }

  async pause(paused) {
    clearTimeout(this.releaseTimer);
    if (paused) {
      await this.set('pause', true);
      // Let other apps use the device while paused.
      if (this.exclusiveNow) this.releaseTimer = setTimeout(() => this.#holdDevice(false).catch(() => {}), RELEASE_AFTER_MS);
    } else {
      await this.#holdDevice(true);
      await this.set('pause', false);
    }
  }

  async #holdDevice(hold) {
    const on = hold && this.exclusiveWanted && !this.exclusiveBlocked;
    if (on === this.exclusiveNow) return;
    this.exclusiveNow = on;
    await this.set('audio-exclusive', on);
  }

  async setExclusive(on) {
    this.exclusiveWanted = on;
    this.exclusiveBlocked = false;
    await this.#holdDevice(on && !this.props.pause);
    this.emit('state');
  }

  async setDevice(name) {
    this.exclusiveBlocked = false;
    await this.set('audio-device', name || 'auto');
    await this.#holdDevice(this.exclusiveWanted && !this.props.pause);
  }

  // Everything here changes samples, so with all of it off the signal is untouched.
  async setProcessing({ eqOn, eq, mono, replayGain, speed, pitch, volume, gapless }) {
    const af = [];
    if (eqOn && eq.some((g) => Math.abs(g) > 0.05)) {
      const preamp = -Math.max(0, ...eq);
      af.push(`volume=${preamp.toFixed(2)}dB`);
      eq.forEach((g, i) => { if (Math.abs(g) > 0.05) af.push(`equalizer=f=${EQ_BANDS[i]}:t=o:w=1:g=${g.toFixed(2)}`); });
    }
    if (mono) af.push('pan=stereo|c0=.5*c0+.5*c1|c1=.5*c0+.5*c1');
    const afStr = af.length ? `lavfi=[${af.join(',')}]` : '';
    if (afStr !== this.afStr) { this.afStr = afStr; await this.set('af', afStr); }
    await this.set('replaygain', replayGain === 'off' ? 'no' : replayGain);
    await this.set('speed', speed);
    await this.set('pitch', pitch).catch(() => {});
    await this.set('volume', volume);
    await this.set('gapless-audio', gapless ? 'weak' : 'no');
    this.processing = { eq: !!(eqOn && eq.some((g) => Math.abs(g) > 0.05)), mono, replayGain: replayGain !== 'off', speed: speed !== 1 || pitch !== 1, volume: volume !== 100 };
    this.emit('state');
  }

  signal() {
    const src = this.props['audio-params'] || null;
    const out = this.props['audio-out-params'] || null;
    const altered = Object.entries(this.processing || {}).filter(([, v]) => v).map(([k]) => k);
    const bits = (f) => (/^s16/.test(f || '') ? 16 : /^s24/.test(f || '') ? 24 : /^s32/.test(f || '') ? 32 : 0);
    const bitPerfect = !!(src && out && this.exclusiveNow && !altered.length && src.samplerate === out.samplerate
      && src['channel-count'] === out['channel-count'] && bits(out.format));
    return { src, out, exclusive: this.exclusiveNow, blocked: !!this.exclusiveBlocked, altered, outBits: bits(out?.format), rateMatch: bitPerfect };
  }

  stop() {
    this.closing = true;
    clearTimeout(this.releaseTimer);
    try { this.sock?.write('{"command":["quit"]}\n'); } catch {}
    const p = this.proc;
    setTimeout(() => { try { p?.kill(); } catch {} }, 300);
    try { fs.unlinkSync(this.pidFile); } catch {}
  }
}
module.exports = { Engine, EQ_BANDS };
