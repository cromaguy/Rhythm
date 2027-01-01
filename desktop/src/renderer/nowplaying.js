// Mini player, full player, queue, output, sleep timer and lyrics.
import { S, $, $$, e, ms, time, art, artUrl, cur, call, liked, set, sheet, closeSheet, sheetKind, menu, toast, colors, n } from './ui.js';
import { songMenu, go, toggleLike } from './views.js';

let base = { pos: 0, at: Date.now() }, dragging = null, ly = null, lyFor = null, lineEls = [], active = -1, holdScroll = 0, phase = 0, amp = 0;
const speed = () => S.p.speed || 1;
export const now = () => {
  const d = cur()?.duration || Infinity;
  return Math.min(d, base.pos + (S.p.playing ? ((Date.now() - base.at) / 1000) * speed() : 0));
};
export function sync(t, force) {
  const mine = now(), theirs = t.pos + (S.p.playing ? ((Date.now() - t.at) / 1000) * speed() : 0);
  if (force || Math.abs(mine - theirs) > 0.05) base = { pos: t.pos, at: t.at };
}
export const isOpen = () => $('#player').classList.contains('open');
export function openPlayer(on = true) {
  if (on && !cur()) return;
  $('#player').classList.toggle('open', on);
  $('#player').inert = !on;
  for (const x of ['#view', '#rail', '#mini']) $(x).inert = on;
  if (on) { $('#p-close').focus({ focusVisible: false }); loadLyrics(); } else { fullLyrics(false); $('#mini').focus?.(); }
}
export const fullLyrics = (on) => { $('#player').classList.toggle('full', on); if (on && !S.set.showLyrics) toggleLyrics(true); const b = $('#p-full'); if (b) b.innerHTML = ms(on ? 'close_fullscreen' : 'open_in_full'); requestAnimationFrame(() => scrollTo(true)); };
export function toggleLyrics(on = !S.set.showLyrics) { set({ showLyrics: on }); $('#player').classList.toggle('showly', on); $('#p-ly').classList.toggle('on', on); if (!on) $('#player').classList.remove('full'); loadLyrics(); requestAnimationFrame(() => scrollTo(true)); }

export function initPlayer() {
  $('#mini').innerHTML = `<div class="fill"></div><span id="m-art"></span><span class="grow"><b class="el" id="m-t"></b><small class="el" id="m-a"></small></span>
    <button class="btn i" data-act="prev" aria-label="Previous">${ms('skip_previous')}</button><button class="btn i pp" data-act="toggle" aria-label="Play or pause"></button><button class="btn i" data-act="next" aria-label="Next">${ms('skip_next')}</button>`;
  $('#mini').onclick = (ev) => { if (!ev.target.closest('button')) openPlayer(); };
  $('#player').innerHTML = `<div class="bgart"></div><div class="veil"></div>
  <div class="phead"><button class="btn i" id="p-close" aria-label="Close player">${ms('keyboard_arrow_down')}</button><button class="btn i" id="p-full" aria-label="Full-screen lyrics">${ms('open_in_full')}</button></div>
  <div class="body"><div class="stage"><div class="bigart art"></div><div id="lybox"><div id="ly"></div><div id="lybar"></div></div></div>
  <div class="ctl"><div class="ttl"><h2 class="el" id="p-t"></h2><p class="el" id="p-a"></p></div>
    <div class="sig"><button id="p-sig" title="Audio output"></button></div>
    <div class="prog"><span class="t" id="p-pos"></span><div id="seek" role="slider" tabindex="0" aria-label="Seek" aria-valuemin="0"><canvas></canvas></div><span class="t" id="p-dur"></span></div>
    <div class="trans"><button data-act="prev" aria-label="Previous">${ms('skip_previous')}</button><button data-act="toggle" class="pp" aria-label="Play or pause"></button><button data-act="next" aria-label="Next">${ms('skip_next')}</button></div>
    <div class="tools"><button id="p-ly" aria-label="Lyrics">${ms('lyrics')}</button><button id="p-out">${ms('speaker', 1)}<span class="el"></span></button><button id="p-q">${ms('queue_music')}<span></span></button><button id="p-more" aria-label="More">${ms('more_vert')}</button></div>
    <div class="mods"><button class="btn i" id="p-sh" aria-label="Shuffle">${ms('shuffle')}</button><button class="btn i" id="p-rp" aria-label="Repeat"></button><button class="btn i" id="p-like" aria-label="Like"></button><button class="btn i" id="p-mute" aria-label="Mute">${ms('volume_up')}</button><input type="range" id="p-vol" min="0" max="100" aria-label="Volume"></div>
  </div></div>`;
  const on = (id, fn) => { $(id).onclick = fn; };
  on('#p-close', () => openPlayer(false)); on('#p-full', () => fullLyrics(!$('#player').classList.contains('full'))); on('#p-ly', () => toggleLyrics());
  on('#p-sig', outputSheet); on('#p-out', outputSheet); on('#p-q', queueSheet);
  on('#p-a', () => { const s = cur(); if (s) { openPlayer(false); go('artist', s.artists[0].toLowerCase()); } });
  on('#p-more', (ev) => { const r = ev.currentTarget.getBoundingClientRect(); songMenu([cur().id], r.left, r.top - 300, [
    { icon: 'lyrics', label: 'Choose lyrics version', run: lyricsSheet }, { icon: 'bedtime', label: 'Sleep timer', run: sleepSheet }, { icon: 'speed', label: 'Speed and pitch', run: speedSheet },
    { icon: 'equalizer', label: 'Equalizer', run: () => { openPlayer(false); go('eq'); } }]); });
  on('#p-sh', () => call('shuffle', !S.p.shuffle)); on('#p-rp', () => call('repeat', { off: 'all', all: 'one', one: 'off' }[S.p.repeat]));
  on('#p-like', () => toggleLike([cur().id]));
  let before = 100;
  on('#p-mute', () => { if (S.set.volume) { before = S.set.volume; setVol(0); } else setVol(before); });
  $('#p-vol').oninput = (ev) => setVol(+ev.target.value);
  const seek = $('#seek');
  const at = (ev) => { const r = seek.getBoundingClientRect(); return Math.max(0, Math.min(1, (ev.clientX - r.left - 8) / (r.width - 16))) * (cur()?.duration || 0); };
  seek.onpointerdown = (ev) => { seek.setPointerCapture(ev.pointerId); dragging = at(ev); };
  seek.onpointermove = (ev) => { if (dragging != null) dragging = at(ev); };
  seek.onpointerup = () => { if (dragging != null) seekTo(dragging); dragging = null; };
  seek.onpointercancel = () => { dragging = null; };
  seek.onkeydown = (ev) => { const d = { ArrowLeft: -5, ArrowRight: 5 }[ev.key]; if (d) { ev.preventDefault(); ev.stopPropagation(); seekTo(now() + d); } };
  $('#ly').addEventListener('wheel', () => { holdScroll = Date.now() + 3500; }, { passive: true });
  $('#ly').onclick = (ev) => { const l = ev.target.closest('[data-t]'); if (l && !getSelection().toString()) { holdScroll = 0; seekTo(Math.max(0, (+l.dataset.t - offset()) / 1000 + 0.01)); } };
  $('#lybar').onclick = (ev) => { const b = ev.target.closest('[data-ly]'); if (b) lyAct(b.dataset.ly); };
  $('#lybox').addEventListener('click', (ev) => { const b = ev.target.closest('.lynone [data-ly]'); if (b) lyAct(b.dataset.ly); });
  $('#player').classList.toggle('showly', S.set.showLyrics); $('#p-ly').classList.toggle('on', S.set.showLyrics);
  requestAnimationFrame(frame);
}
export function seekTo(t) { t = Math.max(0, Math.min(t, (cur()?.duration || t) - 0.3)); base = { pos: t, at: Date.now() }; call('seek', t); }
let volT;
export function setVol(v) { S.set.volume = v = Math.max(0, Math.min(100, Math.round(v))); drawVol(); clearTimeout(volT); volT = setTimeout(() => call('setSettings', { volume: v }), 40); }
const drawVol = () => { const r = $('#p-vol'); r.value = S.set.volume; r.style.setProperty('--v', S.set.volume + '%'); $('#p-mute').innerHTML = ms(S.set.volume ? 'volume_up' : 'volume_off'); };

export const deviceName = () => { const d = S.devices.find((x) => x.name === S.set.device); return !d || d.name === 'auto' ? 'Default output' : d.description; };
const khz = (r) => `${+(r / 1000).toFixed(1)} kHz`;
export const srcText = (s) => `${s.codec}${s.lossless && s.bits ? ` • ${s.bits}-bit` : s.bitrate ? ` • ${Math.round(s.bitrate / 1000)} kbps` : ''} • ${khz(s.rate)}`;
// "Bit-perfect" only when the device really runs at the file's rate, exclusively, with nothing altering samples.
export const perfect = () => { const g = S.p.signal, s = cur(); return !!(g?.rateMatch && s?.lossless && g.outBits >= (s.bits || 16) && (s.bits || 16) <= 24); };

let lastId;
export function renderPlayer() {
  const s = cur(), p = S.p;
  document.body.classList.toggle('playing', !!p.playing);
  $('#mini').hidden = !s;
  if (!s) { if (isOpen()) openPlayer(false); return; }
  $$('.pp').forEach((b) => { b.innerHTML = ms(p.playing ? 'pause' : 'play_arrow', 1); });
  if (s.id !== lastId) {
    lastId = s.id;
    $('#m-art').innerHTML = art(s.art, 'shape-list'); $('#m-t').textContent = $('#p-t').textContent = s.title; $('#m-a').textContent = $('#p-a').textContent = s.artist;
    $('.bigart').innerHTML = s.art ? `<img src="${artUrl(s.art, 1)}" alt="Album art" draggable="false">` : `<span class="ms" style="font-size:130px">music_note</span>`;
    $('.bgart').style.backgroundImage = s.art ? `url(${artUrl(s.art)})` : 'none';
    $('#p-dur').textContent = time(s.duration); $('#seek').setAttribute('aria-valuemax', Math.round(s.duration));
    document.title = `${s.title} • ${s.artist}`;
    $$('.row[data-song]').forEach((r) => r.classList.toggle('now', r.dataset.song === s.id));
    loadLyrics();
  }
  const g = p.signal;
  $('#p-sig').innerHTML = `${ms(s.lossless ? 'high_quality' : 'graphic_eq', 1)}${e(srcText(s))}<span class="badge${perfect() ? ' p' : ''}">${perfect() ? 'Bit-perfect' : g?.exclusive ? 'Exclusive' : s.lossless ? 'Lossless' : 'Lossy'}</span>`;
  $('#p-out span:last-child').textContent = deviceName();
  $('#p-q span:last-child').textContent = `${p.index + 1} / ${p.items.length}`;
  $('#p-sh').classList.toggle('on', p.shuffle); $('#p-rp').classList.toggle('on', p.repeat !== 'off'); $('#p-rp').innerHTML = ms(p.repeat === 'one' ? 'repeat_one' : 'repeat');
  $('#p-like').innerHTML = ms('favorite', liked(s.id)); $('#p-like').classList.toggle('on', liked(s.id));
  drawVol();
  if (sheetKind() === 'queue') queueSheet(); if (sheetKind() === 'output') outputSheet(); if (sheetKind() === 'sleep') sleepSheet();
}

// ---- animation loop: progress bars and lyric highlighting ----
let lastSec = -1;
function frame() {
  requestAnimationFrame(frame);
  const s = cur();
  if (!s || document.hidden) return;
  const t = dragging ?? now(), f = s.duration ? Math.max(0, Math.min(1, t / s.duration)) : 0;
  if (!isOpen()) { $('#mini .fill').style.transform = `translateX(${(f - 1) * 100}%)`; return; }
  if (Math.floor(t) !== lastSec) { lastSec = Math.floor(t); $('#p-pos').textContent = time(t); $('#seek').setAttribute('aria-valuenow', lastSec); $('#seek').setAttribute('aria-valuetext', time(t)); }
  drawWave(f);
  if (S.set.showLyrics) tickLyrics(now() * 1000 + offset());
}
function drawWave(f) {
  const c = $('#seek canvas'), dpr = devicePixelRatio, w = c.clientWidth, h = c.clientHeight;
  if (c.width !== Math.round(w * dpr) || c.height !== Math.round(h * dpr)) { c.width = Math.round(w * dpr); c.height = Math.round(h * dpr); }
  const g = c.getContext('2d'), y = h / 2, x0 = 8, x1 = w - 8, x = x0 + (x1 - x0) * f;
  g.setTransform(dpr, 0, 0, dpr, 0, 0); g.clearRect(0, 0, w, h);
  amp += ((S.p.playing && dragging == null && S.set.progress === 'wavy' ? 4 : 0) - amp) * 0.12;
  if (S.p.playing) phase += 0.045;
  g.lineCap = 'round'; g.lineWidth = 5.5; g.strokeStyle = colors.primary;
  g.beginPath(); g.moveTo(x0, y);
  for (let i = x0; i <= x; i += 2) g.lineTo(i, y + Math.sin((i - x0) / 8.2 - phase) * amp * Math.min(1, (i - x0) / 14, (x - i) / 14));
  g.stroke();
  if (x + 18 < x1) { g.globalAlpha = 0.35; g.strokeStyle = colors.onSurface; g.beginPath(); g.moveTo(x + 18, y); g.lineTo(x1, y); g.stroke(); g.globalAlpha = 1; g.fillStyle = colors.primary; g.beginPath(); g.arc(x1, y, 2, 0, 7); g.fill(); }
  g.fillStyle = colors.primary; g.beginPath(); g.arc(x, y, dragging != null ? 13 : 10, 0, 7); g.fill();
}

// ---- lyrics ----
const offset = () => ly?.offset || 0;
export async function loadLyrics(force) {
  const s = cur();
  if (!s || !isOpen() || !S.set.showLyrics || (lyFor === s.id && !force)) return;
  lyFor = s.id; ly = null; lineEls = []; active = -1;
  $('#ly').innerHTML = '<div class="lynone"><div class="spin"></div><span>Finding lyrics…</span></div>'; $('#ly').className = 'plain'; $('#lybar').innerHTML = '';
  let r;
  try { r = await call('lyrics', s.id); } catch (err) { r = { none: true, error: err.message }; }
  if (lyFor !== s.id) return;
  if (!r || r.none) {
    $('#ly').innerHTML = `<div class="lynone">${ms('lyrics')}<b>${r?.hidden ? 'Lyrics are hidden for this song' : r?.offline ? "Couldn't reach the lyrics services" : 'No lyrics found'}</b><span class="dim">${r?.offline ? 'Check your connection, then try again.' : 'Search by another title, or paste your own.'}</span><div class="acts"><button class="btn p" data-ly="pick">${ms('search')}Search lyrics</button><button class="btn s" data-ly="${r?.hidden || r?.offline ? 'reset' : 'edit'}">${r?.hidden ? 'Show again' : r?.offline ? 'Try again' : 'Add my own'}</button></div></div>`;
    return;
  }
  ly = r; drawLyrics();
}
export const LABEL = { word: 'Word by word', line: 'Line synced', plain: 'Not synced' };
export function drawLyrics() {
  if (!ly) return;
  const box = $('#ly'), L = ly.lyrics, rows = [];
  box.style.setProperty('--ly-size', S.set.lyricsSize / 100);
  box.className = `${S.set.lyricsAlign}${S.set.lyricsBold ? ' bold' : ''}${L.type === 'plain' ? ' plain' : ''}`;
  if (L.type === 'plain') { box.innerHTML = L.lines.map((l) => `<div class="ln">${e(l.text) || '&nbsp;'}</div>`).join(''); lineEls = []; }
  else {
    let end = 0;
    L.lines.forEach((l, i) => {
      if (!l.text) return;
      if (l.t - end > 5000 && !l.bg) rows.push({ gap: true, t: end, end: l.t });
      rows.push({ ...l, i });
      // Without word timings a line's end is only the next line's start, so gaps come from blank lines.
      end = Math.max(end, l.words ? l.end : L.lines[i + 1]?.text === '' ? L.lines[i + 1].t : L.type === 'word' ? l.end : L.lines[i + 1]?.t ?? l.end);
    });
    box.innerHTML = rows.map((l) => l.gap ? `<div class="ln" data-t="${l.t}"><span class="gap" aria-label="Instrumental"><i></i><i></i><i></i></span></div>`
      : `<div class="ln${l.bg ? ' bg' : ''}" data-t="${l.t}">${l.words ? l.words.map((w) => `<span class="w">${e(w.text)}</span>`).join('') : e(l.text)}${l.tr && S.set.showTranslation ? `<span class="tr">${e(l.tr)}</span>` : ''}</div>`).join('');
    lineEls = [...box.children].map((el, k) => ({ el, ...rows[k], ws: rows[k].words ? $$('.w', el) : null }));
  }
  active = -1; box.scrollTop = 0;
  const o = offset();
  $('#lybar').innerHTML = `<button class="btn" data-ly="pick" title="Choose another version">${ms('swap_horiz')}${LABEL[L.type]} • ${e(ly.source)}</button>${L.type === 'plain' ? '' : `<button class="btn i" data-ly="-" aria-label="Lyrics later">−</button><button class="btn" data-ly="0" title="Reset timing">${o > 0 ? '+' : ''}${(o / 1000).toFixed(1)}s</button><button class="btn i" data-ly="+" aria-label="Lyrics earlier">+</button>`}`;
}
function tickLyrics(t) {
  if (!lineEls.length) return;
  let a = -1;
  for (let i = 0; i < lineEls.length && lineEls[i].t <= t + 60; i++) if (!lineEls[i].bg || a < 0 || lineEls[i].t > lineEls[a].end) a = i;
  if (a !== active) {
    active = a;
    lineEls.forEach((l, i) => { l.el.classList.toggle('near', Math.abs(i - a) === 1); if (i !== a) l.el.classList.remove('on'); });
    scrollTo();
  }
  // Overlapping voices and backing vocals can be lit together.
  for (let i = Math.max(0, a - 3); i <= Math.min(lineEls.length - 1, a + 3); i++) {
    const l = lineEls[i], lit = i === a || (l.ws && l.t <= t && l.end > t);
    l.el.classList.toggle('on', lit);
    if (!lit) continue;
    if (l.gap) $$('i', l.el).forEach((d, k) => d.classList.toggle('on', (t - l.t) / (l.end - l.t) > k / 3));
    l.ws?.forEach((el, k) => {
      const w = l.words[k], p = (t - w.t) / Math.max(60, w.end - w.t);
      el.classList.toggle('done', p >= 1.1); el.classList.toggle('act', p > 0 && p < 1.1);
      if (p < 1.1) el.style.setProperty('--p', p <= 0 ? '-10%' : p * 100 + '%');
    });
  }
}
function scrollTo(instant) {
  const l = lineEls[active], box = $('#ly');
  if (!l || Date.now() < holdScroll) return;
  box.scrollTo({ top: l.el.offsetTop - box.clientHeight * 0.42 + l.el.offsetHeight / 2, behavior: instant ? 'instant' : 'smooth' });
}
async function lyAct(a) {
  const id = cur().id;
  if (a === 'pick') return lyricsSheet();
  if (a === 'edit') return editSheet();
  if (a === 'reset') { await call('lyricsReset', id); return loadLyrics(true); }
  ly.offset = a === '0' ? 0 : offset() + (a === '+' ? 100 : -100);
  const top = $('#ly').scrollTop; const keep = active;
  call('lyricsOffset', id, ly.offset); drawLyrics(); $('#ly').scrollTop = top; active = keep;
}

// The version picker: everything that came with the song, plus every online match.
export async function lyricsSheet() {
  const s = cur(); if (!s) return;
  let local = [], online = null, errors = [], filter = 'all', query = '';
  const all = () => [...local, ...(online || [])];
  const same = (c) => ly && ly.id === c.id && ly.source === c.source;
  const first = (c) => c.lyrics.lines.filter((l) => l.text).slice(0, 3).map((l) => l.text).join('\n');
  const list = () => {
    const show = all().filter((c) => filter === 'all' || c.lyrics.type === filter);
    return `${show.map((c) => { const d = c.duration ? Math.round(c.duration - s.duration) : null; return `<button class="opt${same(c) ? ' on' : ''}" data-s="pick" data-k="${all().indexOf(c)}"><span class="l1"><span class="badge ${{ word: 'p', line: 't', plain: '' }[c.lyrics.type]}">${LABEL[c.lyrics.type]}</span><b class="el grow">${e(c.source)}</b>${same(c) ? ms('check_circle', 1) : ''}</span><small class="el">${e(c.title)} • ${e(c.artist)}${c.album ? ` • ${e(c.album)}` : ''}</small>${c.local || d == null ? '' : `<small>${time(c.duration)}${Math.abs(d) <= 2 ? ' • length matches' : ` • ${Math.abs(d)}s ${d > 0 ? 'longer' : 'shorter'} than your file`}</small>`}<pre>${e(first(c))}</pre></button>`; }).join('')}
    ${online ? (errors.length ? `<p class="dim" style="padding:8px">Couldn't reach: ${errors.map((x) => ({ lrclib: 'LRCLIB', lyrically: 'Lyrically', betterlyrics: 'Better Lyrics' }[x])).join(', ')}.</p>` : '') + (show.length ? '' : `<p class="dim" style="padding:20px;text-align:center">No ${filter === 'all' ? '' : LABEL[filter].toLowerCase() + ' '}lyrics found. Try another title or artist above.</p>`) : '<div class="spin"></div>'}`;
  };
  const chips = () => ['all', 'word', 'line', 'plain'].map((f) => `<button class="chip${filter === f ? ' on' : ''}" data-s="filter" data-f="${f}">${f === 'all' ? 'All' : LABEL[f]} ${all().filter((c) => f === 'all' || c.lyrics.type === f).length}</button>`).join('');
  const el = sheet('Choose lyrics', `<label class="search">${ms('search')}<input placeholder="Search another title or artist" value="" aria-label="Search lyrics"></label><div class="chips" style="margin:0 0 14px" id="lc"></div><div id="ll"></div>
    <div class="acts" style="margin-top:16px"><button class="btn s" data-s="edit">${ms('edit')}Edit or paste</button>${ly ? `<button class="btn s" data-s="save">${ms('download')}Save .lrc</button>` : ''}<button class="btn" data-s="auto">Automatic</button><button class="btn" data-s="hide">Hide lyrics</button></div>`, { kind: 'lyrics', on: {
    pick: async (t) => { const c = all()[t.dataset.k]; await call('lyricsPick', s.id, c); closeSheet(); if (!S.set.showLyrics) toggleLyrics(true); await loadLyrics(true); toast(`Using ${LABEL[c.lyrics.type].toLowerCase()} lyrics from ${c.source}`); },
    filter: (t) => { filter = t.dataset.f; draw(); }, edit: editSheet,
    save: async () => { if (await call('lyricsExport', s.id, ly.lyrics)) toast('Lyrics saved'); },
    auto: async () => { await call('lyricsReset', s.id); closeSheet(); loadLyrics(true); }, hide: async () => { await call('lyricsHide', s.id); closeSheet(); loadLyrics(true); },
  } });
  const alive = () => $('#ll', el);
  const draw = () => { if (alive()) { $('#ll', el).innerHTML = list(); $('#lc', el).innerHTML = chips(); } };
  const find = async () => { const q = query; online = null; draw(); let r; try { r = await call('lyricsOnline', s.id, q || undefined); } catch { r = { items: [], errors: ['lrclib'] }; } if (q !== query) return; online = r.items; errors = r.errors; draw(); };
  $('.search input', el).onkeydown = (ev) => { if (ev.key === 'Enter') { query = ev.target.value.trim(); find(); } };
  draw(); call('lyricsLocal', s.id).then((r) => { local = r; draw(); }); find();
}
async function editSheet() {
  const s = cur(), text = ly ? await call('lyricsText', ly.lyrics) : '';
  const el = sheet('Edit lyrics', `<p class="dim" style="padding:0 6px 12px">Plain text, LRC, word-timed LRC or TTML. Your music file isn't changed.</p><textarea spellcheck="false" autofocus aria-label="Lyrics">${e(text)}</textarea><div class="acts" style="margin-top:14px"><button class="btn p" data-s="ok">Save</button><button class="btn" data-close>Cancel</button></div>`, { on: { ok: async () => {
    try { await call('lyricsEdit', s.id, $('textarea', el).value); closeSheet(); loadLyrics(true); } catch (err) { toast(err.message); } } } });
}

// ---- sheets ----
export function queueSheet() {
  const p = S.p, s = cur();
  const rows = p.items.slice(p.index + 1).map((id, k) => { const x = S.byId.get(id), i = p.index + 1 + k; return x ? `<div class="row" draggable="true" data-s="jump" data-i="${i}" role="button" tabindex="0"><span class="num">${k + 1}</span>${art(x.art, 'shape-list')}<span class="grow"><b class="el">${e(x.title)}</b><small class="el">${e(x.artist)}</small></span>${ms('drag_handle')}<button class="x" data-s="rm" data-i="${i}" aria-label="Remove ${e(x.title)}">${ms('close')}</button></div>` : ''; });
  const el = sheet('Queue', `${s ? `<div class="row" style="background:var(--primary-container);color:var(--on-primary-container);border-radius:26px;margin-bottom:20px">${art(s.art, 'shape-list')}<span class="grow"><small style="color:inherit;font-weight:700">NOW PLAYING</small><b class="el">${e(s.title)}</b><small class="el" style="color:inherit">${e(s.artist)}</small></span></div>` : ''}
    <div class="sec" style="margin:0 6px 12px"><b class="grow" style="color:var(--primary)">UP NEXT</b><span class="count">${rows.length}</span></div>${rows.length ? `<div class="list">${rows.join('')}</div>` : '<p class="dim" style="padding:20px;text-align:center">Nothing up next. Add songs from your library.</p>'}`,
  { kind: 'queue', extra: `<button class="btn i${p.shuffle ? ' p' : ''}" data-s="sh" aria-label="Shuffle">${ms('shuffle')}</button><button class="btn i d" data-s="clear" aria-label="Clear queue">${ms('delete')}</button>`, on: {
    jump: (t, ev) => { if (!ev.target.closest('.x')) call('jump', +t.dataset.i); }, rm: (t) => call('removeAt', +t.dataset.i), clear: () => call('clearQueue'), sh: () => call('shuffle', !p.shuffle) } });
  let from;
  $$('.row[draggable]', el).forEach((r) => {
    r.ondragstart = (ev) => { from = +r.dataset.i; ev.dataTransfer.effectAllowed = 'move'; };
    r.ondragover = (ev) => { ev.preventDefault(); r.classList.add('drop'); }; r.ondragleave = () => r.classList.remove('drop');
    r.ondrop = (ev) => { ev.preventDefault(); r.classList.remove('drop'); const to = +r.dataset.i; if (from != null && from !== to) call('move', from, from < to ? to - 1 : to); };
  });
}
export function outputSheet() {
  const s = cur(), g = S.p.signal, o = g?.out;
  const why = { eq: 'equalizer', mono: 'mono audio', replayGain: 'ReplayGain', speed: 'speed or pitch', volume: 'volume below 100%' };
  const note = !o ? 'Play a song to see the live signal path.' : perfect() ? 'Every sample reaches your device exactly as stored in the file.'
    : g.altered?.length ? `Not bit-perfect: changed by ${g.altered.map((x) => why[x]).join(', ')}.` : !s?.lossless ? 'This file is lossy, so there is no lossless original to match.' : !g.exclusive ? (g.blocked ? 'This device refused exclusive mode, so audio goes through the Windows mixer.' : S.set.exclusive ? 'Exclusive mode starts when playback does.' : 'Audio goes through the Windows mixer, which may resample it.') : 'The device runs in a different format from the file, so audio is converted.';
  sheet('Audio output', `<div class="info" style="margin-bottom:18px"><div><small>File</small>${s ? e(srcText(s)) : '—'}</div><div><small>Device</small>${o ? `${g.outBits || '32 float'}${g.outBits ? '-bit' : ''} • ${khz(o.samplerate)}` : '—'}</div><div class="w2"><small>${perfect() ? 'Bit-perfect' : 'Signal'}</small>${note}</div></div>
    <div class="list" style="margin-bottom:18px"><label class="set"><span class="grow"><b>Exclusive mode</b><small>Bit-perfect. Best with an external DAC or wired headphones: built-in speakers lose their tuning, and other apps are silent.</small></span><input type="checkbox" class="sw" data-si="ex" ${S.set.exclusive ? 'checked' : ''}></label></div>
    <div class="list">${S.devices.filter((d) => d.name === 'auto' || d.name.startsWith('wasapi')).map((d) => `<button class="set" data-s="dev" data-d="${e(d.name)}">${ms(/head|ear|bud/i.test(d.description) ? 'headphones' : 'speaker', 1)}<span class="grow"><b>${d.name === 'auto' ? 'Default output' : e(d.description)}</b></span>${S.set.device === d.name ? ms('check_circle', 1) : ''}</button>`).join('')}</div>`,
  { kind: 'output', on: { ex: (t) => set({ exclusive: t.checked }), dev: async (t) => { await set({ device: t.dataset.d }); renderPlayer(); } } });
}
export function sleepSheet() {
  const z = S.p.sleep;
  sheet('Sleep timer', `${z ? `<div class="opt on"><b>${z.mode === 'track' ? 'Stops after this song' : `Stops in ${Math.max(1, Math.ceil((z.until - Date.now()) / 60000))} min`}</b></div>` : ''}<div class="chips" style="margin:0 0 16px">${[5, 10, 15, 30, 45, 60, 90].map((m) => `<button class="chip" data-s="m" data-m="${m}">${m} min</button>`).join('')}<button class="chip" data-s="t">End of song</button></div>${z ? '<button class="btn d" data-s="off">Turn off timer</button>' : ''}`,
    { kind: 'sleep', on: { m: (t) => call('sleep', { mode: 'time', minutes: +t.dataset.m }), t: () => call('sleep', { mode: 'track' }), off: () => call('sleep', null) } });
}
export function speedSheet() {
  const row = (k, label) => `<div class="panel" style="margin-bottom:10px"><div class="sec" style="margin:0 0 8px"><b class="grow">${label}</b><span id="v-${k}">${S.set[k].toFixed(2)}×</span></div><input type="range" min="0.5" max="2" step="0.05" value="${S.set[k]}" style="--v:${((S.set[k] - 0.5) / 1.5) * 100}%" data-si="${k}" aria-label="${label}"></div>`;
  const ch = (k) => (t) => { t.style.setProperty('--v', ((t.value - 0.5) / 1.5) * 100 + '%'); $(`#v-${k}`).textContent = (+t.value).toFixed(2) + '×'; set({ [k]: +t.value }); };
  sheet('Speed and pitch', row('speed', 'Speed') + row('pitch', 'Pitch') + '<button class="btn s" data-s="r">Reset</button>', { on: { speed: ch('speed'), pitch: ch('pitch'), r: async () => { await set({ speed: 1, pitch: 1 }); speedSheet(); } } });
}
