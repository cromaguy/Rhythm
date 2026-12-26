// Shared state and small UI helpers.
export const call = (name, ...a) => window.rhythm.call(name, ...a);
export const S = { songs: [], byId: new Map(), seeds: {}, set: {}, user: { liked: [], playlists: [] }, history: [], p: { items: [], index: 0 }, devices: [], folders: [], scan: null, lists: [] };
export const $ = (s, r = document) => r.querySelector(s);
export const $$ = (s, r = document) => [...r.querySelectorAll(s)];
export const e = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
export const ms = (n, f) => `<span class="ms${f ? ' f' : ''}" aria-hidden="true">${n}</span>`;
export const time = (s) => { s = Math.max(0, Math.floor(s || 0)); const h = Math.floor(s / 3600), m = Math.floor(s / 60) % 60; return (h ? `${h}:${String(m).padStart(2, '0')}` : m) + ':' + String(s % 60).padStart(2, '0'); };
export const dur = (s) => { const m = Math.round(s / 60); return m >= 60 ? `${Math.floor(m / 60)}h ${m % 60}m` : m ? `${m}m` : `${Math.round(s)}s`; };
export const n = (c, w) => `${c} ${w}${c === 1 ? '' : 's'}`;
export const artUrl = (a, big) => `rhythm://art/${a}${big ? '' : '.t'}.jpg`;
export const art = (a, cls = '', big, icon = 'music_note') => `<span class="art ${cls}">${a ? `<img src="${artUrl(a, big)}" alt="" loading="lazy" draggable="false">` : ms(icon)}</span>`;
export const cur = () => S.byId.get(S.p.items[S.p.index]);
export const liked = (id) => S.user.liked.includes(id);
export const sum = (a) => a.reduce((x, y) => x + y, 0);

export function indexLibrary(l) {
  S.songs = l.songs; S.seeds = l.seeds; S.byId = new Map(l.songs.map((s) => [s.id, s]));
  S.albums = new Map(); S.artists = new Map();
  for (const s of l.songs) {
    let a = S.albums.get(s.albumKey);
    if (!a) S.albums.set(s.albumKey, a = { key: s.albumKey, title: s.album, artist: s.albumArtist, art: null, year: null, added: 0, songs: [] });
    a.songs.push(s); a.art ??= s.art; a.year = Math.max(a.year || 0, s.year || 0) || null; a.added = Math.max(a.added, s.added);
    for (const name of s.artists) { let r = S.artists.get(name.toLowerCase()); if (!r) S.artists.set(name.toLowerCase(), r = { name, songs: [], art: null }); r.songs.push(s); r.art ??= s.art; }
  }
  for (const a of S.albums.values()) a.songs.sort((x, y) => (x.disc || 1) - (y.disc || 1) || (x.track || 999) - (y.track || 999) || x.title.localeCompare(y.title));
}

// ---- shapes (Material 3 Expressive) ----
const poly = (r, k = 180) => 'M' + Array.from({ length: k }, (_, i) => { const t = (i / k) * Math.PI * 2 - Math.PI / 2, q = r(t + Math.PI / 2); return `${(0.5 + q * Math.cos(t)).toFixed(4)} ${(0.5 + q * Math.sin(t)).toFixed(4)}`; }).join('L') + 'Z';
const petals = (c, d) => poly((t) => 0.5 * (1 - d + d * Math.abs(Math.cos((c * t) / 2)) ** 0.75));
const superE = (p) => poly((t) => 0.5 / (Math.abs(Math.cos(t)) ** p + Math.abs(Math.sin(t)) ** p) ** (1 / p));
export const SHAPES = {
  eight: ['Figure eight', 'M.26 0H.74A.26 .26 0 0 1 .82 .5A.26 .26 0 0 1 .74 1H.26A.26 .26 0 0 1 .18 .5A.26 .26 0 0 1 .26 0Z'],
  cookie8: ['Flower', petals(8, 0.13)], cookie10: ['Cookie', poly((t) => 0.475 + 0.025 * Math.cos(10 * t))], clover: ['Clover', petals(4, 0.24)],
  squircle: ['Squircle', superE(4.5)], circle: ['Circle', poly(() => 0.5)], arch: ['Arch', 'M0 .5A.5 .5 0 0 1 1 .5V.84A.16 .16 0 0 1 .84 1H.16A.16 .16 0 0 1 0 .84Z'],
  sunny: ['Sunny', poly((t) => 0.455 + 0.045 * Math.cos(8 * t))], square: ['Rounded', 'M.1 0H.9A.1 .1 0 0 1 1 .1V.9A.1 .1 0 0 1 .9 1H.1A.1 .1 0 0 1 0 .9V.1A.1 .1 0 0 1 .1 0Z'],
};
export function initShapes() {
  $('#shapes').innerHTML = Object.entries(SHAPES).map(([k, [, d]]) => `<clipPath id="s-${k}" clipPathUnits="objectBoundingBox"><path d="${d}"/></clipPath>`).join('');
}
export function applyShapes() {
  document.documentElement.style.setProperty('--shape-art', `url(#s-${S.set.artShape})`);
  document.documentElement.style.setProperty('--shape-list', `url(#s-${S.set.listShape})`);
}

// ---- theme ----
let themeKey;
const sysDark = matchMedia('(prefers-color-scheme: dark)');
sysDark.onchange = () => applyTheme();
export const colors = {};
export async function applyTheme() {
  const dark = S.set.theme === 'system' ? sysDark.matches : S.set.theme === 'dark';
  const s = cur() || S.songs[0];
  const seed = S.set.colorSource === 'art' ? S.seeds[s?.art] ?? 0xff6750a4 : parseInt(S.set.colorSource, 16);
  const key = `${seed}|${dark}|${S.set.amoled}`;
  if (key === themeKey) return;
  themeKey = key;
  const c = await call('scheme', seed, dark);
  if (key !== themeKey) return;
  if (dark && S.set.amoled) Object.assign(c, { surface: '#000000', surfaceContainerLowest: '#000000', surfaceContainerLow: '#0a0a0a', surfaceContainer: '#121212', surfaceContainerHigh: '#1e1e1e', surfaceContainerHighest: '#2a2a2a' });
  Object.assign(colors, c);
  for (const [k, v] of Object.entries(c)) document.documentElement.style.setProperty('--' + k.replace(/[A-Z]/g, (x) => '-' + x.toLowerCase()), v);
  document.documentElement.classList.toggle('light', !dark);
  call('titlebar', '#00000000', c.onSurface);
}

// ---- toast, menu, sheet ----
let toastT;
export function toast(t) { const el = $('#toast'); el.textContent = t; el.classList.add('on'); clearTimeout(toastT); toastT = setTimeout(() => el.classList.remove('on'), 3800); }

let menuItems = [], menuBack;
export function menu(x, y, items) {
  menuItems = items.filter(Boolean); menuBack = document.activeElement;
  const m = $('#menu');
  m.innerHTML = menuItems.map((i, k) => `<button role="menuitem" data-mi="${k}">${ms(i.icon, i.fill)}<span>${e(i.label)}</span></button>`).join('');
  m.hidden = false;
  m.style.left = Math.max(8, Math.min(x, innerWidth - m.offsetWidth - 10)) + 'px';
  m.style.top = Math.max(8, Math.min(y, innerHeight - m.offsetHeight - 10)) + 'px';
  m.firstChild?.focus({ focusVisible: false });
}
export function closeMenu() { if ($('#menu').hidden) return false; $('#menu').hidden = true; menuBack?.focus?.({ preventScroll: true }); return true; }
document.addEventListener('click', (ev) => { const b = ev.target.closest('#menu [data-mi]'); if (b) { ev.stopPropagation(); closeMenu(); menuItems[b.dataset.mi].run(); } else if (!ev.target.closest('#menu')) $('#menu').hidden = true; }, true);
$('#menu').addEventListener('keydown', (ev) => { const d = { ArrowDown: 1, ArrowUp: -1 }[ev.key]; if (d) { ev.preventDefault(); const b = $$('#menu button'); b[(b.indexOf(document.activeElement) + d + b.length) % b.length].focus(); } });

let sheetBack, sheetClose;
export function sheet(title, html, { on = {}, extra = '', kind = '' } = {}) {
  const el = $('#sheet');
  if (el.hidden) sheetBack = document.activeElement;
  const top = el.dataset.kind === kind && kind ? el.scrollTop : 0;
  el.dataset.kind = kind;
  el.innerHTML = `<div class="hd"><h2 class="el">${e(title)}</h2>${extra}<button class="btn i" data-close aria-label="Close">${ms('close')}</button></div>${html}`;
  el.setAttribute('aria-label', title);
  const fresh = el.hidden;
  el.hidden = $('#scrim').hidden = false;
  el.scrollTop = top;
  el.onclick = (ev) => { if (ev.target.closest('[data-close]')) return closeSheet(); const t = ev.target.closest('[data-s]'); if (t && on[t.dataset.s]) on[t.dataset.s](t, ev); };
  el.oninput = (ev) => { const t = ev.target.closest('[data-si]'); if (t) on[t.dataset.si]?.(t, ev); };
  el.onkeydown = (ev) => {
    if (ev.key !== 'Tab') return;
    const f = $$('button, input, select, textarea, [tabindex="0"]', el).filter((x) => !x.disabled && x.offsetParent);
    if (ev.shiftKey && document.activeElement === f[0]) { ev.preventDefault(); f.at(-1).focus(); } else if (!ev.shiftKey && document.activeElement === f.at(-1)) { ev.preventDefault(); f[0].focus(); }
  };
  if (fresh) ($('[autofocus]', el) || $('[data-close]', el)).focus({ focusVisible: false });
  return el;
}
export function closeSheet() { const el = $('#sheet'); if (el.hidden) return false; el.hidden = $('#scrim').hidden = true; el.dataset.kind = ''; el.innerHTML = ''; sheetBack?.focus?.({ preventScroll: true }); return true; }
export const sheetKind = () => ($('#sheet').hidden ? null : $('#sheet').dataset.kind);
$('#scrim').onclick = closeSheet;

export function ask(title, { value = '', ok = 'Save', text } = {}) {
  return new Promise((res) => {
    const done = (v) => { closeSheet(); res(v); };
    const el = sheet(title, `${text ? `<p class="dim" style="padding:0 6px 18px">${e(text)}</p>` : `<input class="txtin" autofocus value="${e(value)}" aria-label="${e(title)}">`}<div class="acts"><button class="btn ${text ? 'd' : 'p'}" data-s="ok">${e(ok)}</button><button class="btn" data-close>Cancel</button></div>`, { on: { ok: () => done(text ? true : $('.txtin', el).value.trim()) } });
    const inp = $('.txtin', el);
    if (inp) { inp.focus(); inp.select(); inp.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') done(inp.value.trim()); }); }
  });
}

export async function set(patch) { Object.assign(S.set, patch); await call('setSettings', patch); }
export const saveUser = () => call('setUser', S.user);

// ---- song lists ----
export function songList(ids, { sub = 'full', playlist } = {}) {
  const k = S.lists.push(ids) - 1;
  const now = S.p.items[S.p.index];
  return `<div class="list" data-list="${k}"${playlist ? ` data-pl="${e(playlist)}"` : ''}>${ids.map((id, i) => {
    const s = S.byId.get(id);
    return s ? `<div class="row${id === now ? ' now' : ''}" role="button" tabindex="0" data-song="${id}" data-i="${i}">${art(s.art, 'shape-list')}<span class="grow"><b class="el">${e(s.title)}</b><small class="el">${e(sub === 'artist' ? s.artist : `${s.artist} • ${s.album}`)}</small></span><span class="eqz" aria-hidden="true"><i></i><i></i><i></i></span>${s.quality === 'hires' ? '<span class="sq" title="Hi-Res lossless">HR</span>' : s.quality === 'cd' ? '<span class="sq" title="CD quality lossless">SQ</span>' : ''}<span class="time">${time(s.duration)}</span><button class="more" data-more aria-label="More options for ${e(s.title)}">${ms('more_vert')}</button></div>` : '';
  }).join('')}</div>`;
}
export const empty = (icon, t, d, btn = '') => `<div class="empty">${ms(icon)}<b>${t}</b>${d}<div>${btn}</div></div>`;
