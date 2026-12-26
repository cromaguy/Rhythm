import { S, $, call, indexLibrary, initShapes, applyShapes, applyTheme, toast, closeMenu, closeSheet, sheetKind, cur, e } from './ui.js';
import { initPlayer, renderPlayer, sync, isOpen, openPlayer, fullLyrics, toggleLyrics, setVol, seekTo, now, queueSheet, outputSheet } from './nowplaying.js';
import { initViews, render, go, goBack, clearSel, toggleLike, V } from './views.js';

const on = window.rhythm.on;
const init = await call('init');
indexLibrary(init);
Object.assign(S, { set: init.settings, folders: init.folders, p: init.player, history: init.history, user: init.user, devices: init.devices, version: init.version });
initShapes(); applyShapes();
await applyTheme();
initViews(); initPlayer(); sync(S.p, true); render(true); renderPlayer();

on('player', (p) => { const id = cur()?.id; S.p = p; sync(p, true); renderPlayer(); if (cur()?.id !== id) applyTheme(); });
on('time', (t) => sync(t));
on('library', (l) => { indexLibrary(l); render(); renderPlayer(); applyTheme(); });
let scanDraw = 0;
on('scan', (s) => { S.scan = s; if (!S.songs.length && Date.now() - scanDraw > 300) { scanDraw = Date.now(); render(); } });
on('history', (h) => { S.history = h; if (V.page === 'stats') render(); });
on('devices', (d) => { S.devices = d; renderPlayer(); });
on('notice', toast);
document.addEventListener('player', renderPlayer);

document.addEventListener('keydown', (ev) => {
  const typing = ev.target.matches('input:not([type=range]):not([type=checkbox]), textarea, select');
  if (ev.key === 'Escape') { if (closeMenu() || closeSheet() || clearSel()) return; if ($('#player').classList.contains('full')) return fullLyrics(false); if (isOpen()) return openPlayer(false); if (['album', 'artist', 'playlist', 'smart', 'eq'].includes(V.page)) goBack(); return; }
  if (ev.ctrlKey && ev.key.toLowerCase() === 'f') { ev.preventDefault(); openPlayer(false); return go('search'); }
  if (typing) return;
  if (ev.ctrlKey) { const f = { ArrowRight: () => call('next'), ArrowLeft: () => call('prev'), ArrowUp: () => setVol(S.set.volume + 5), ArrowDown: () => setVol(S.set.volume - 5) }[ev.key]; if (f) { ev.preventDefault(); f(); } return; }
  if (ev.altKey) { if (ev.key === 'ArrowLeft') goBack(); return; }
  if (ev.key === ' ' && !ev.target.closest('button, [role=button], input')) { ev.preventDefault(); return call('toggle'); }
  if (sheetKind() !== null || ev.target.matches('input')) return;
  const f = { ArrowRight: () => seekTo(now() + 5), ArrowLeft: () => seekTo(now() - 5), l: () => { if (!isOpen()) { openPlayer(); if (!S.set.showLyrics) toggleLyrics(true); } else toggleLyrics(); }, f: () => { openPlayer(); fullLyrics(!$('#player').classList.contains('full')); }, q: queueSheet, o: outputSheet, h: () => cur() && toggleLike([cur().id]) }[ev.key];
  if (f && cur()) { ev.preventDefault(); f(); }
});
document.body.dataset.ready = '1';
