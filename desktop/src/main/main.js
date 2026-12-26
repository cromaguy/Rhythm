const { app, BrowserWindow, ipcMain, protocol, dialog, shell, net } = require('electron');
const fs = require('fs');
const path = require('path');
const { pathToFileURL } = require('url');
const { Engine } = require('./engine');
const { Store } = require('./store');
const { Library, sha } = require('./library');
const { Player } = require('./player');
const { Lyrics, getJson } = require('./lyrics');
const { toLrc, parseAny } = require('./lyrics-parse');
const { scheme } = require('./theme');

if (process.env.RHYTHM_DATA) app.setPath('userData', process.env.RHYTHM_DATA); // isolated profile for tests
if (!app.requestSingleInstanceLock()) app.exit(0); // exit, not quit: a second copy must not write its stale data
protocol.registerSchemesAsPrivileged([{ scheme: 'rhythm', privileges: { standard: true, secure: true, supportFetchAPI: true } }]);

const DATA = app.getPath('userData');
const file = (n) => path.join(DATA, n);
const settings = new Store(file('settings.json'), {
  folders: null, theme: 'dark', amoled: false, colorSource: 'art', artShape: 'eight', listShape: 'cookie8', progress: 'wavy', navLabels: true,
  device: 'auto', exclusive: false, audioRev: 0, gapless: true, replayGain: 'off', mono: false, volume: 100, speed: 1, pitch: 1,
  eqOn: false, eq: Array(10).fill(0), eqPreset: 'Flat', customPresets: [],
  lyricsPreference: 'embedded', preferWord: false, lyricsProviders: { lrclib: true, lyrically: true, betterlyrics: true },
  lyricsSize: 100, lyricsAlign: 'center', lyricsBold: true, showTranslation: true, showLyrics: false, onlineArtists: true,
  songSort: 'added', songSortAsc: false, bounds: null,
});
// 1.0.0 turned exclusive mode on for everyone; it is opt-in now, so switch it off once.
if (settings.data.audioRev < 1) { settings.data.exclusive = false; settings.data.audioRev = 1; settings.save(); }
const libStore = new Store(file('library.json'), { songs: [], art: {}, artists: {} });
const session = new Store(file('session.json'), { items: [], original: [], index: 0, shuffle: false, repeat: 'off', pos: 0 });
const history = new Store(file('history.json'), []);
const user = new Store(file('playlists.json'), { liked: [], playlists: [] });
const lyricStore = new Store(file('lyrics.json'), {});
const stores = [settings, libStore, session, history, user, lyricStore];

const library = new Library(libStore, file('art'));
const mpv = app.isPackaged ? path.join(process.resourcesPath, 'mpv', 'mpv.exe') : path.join(__dirname, '../../vendor/mpv/mpv.exe');
const engine = new Engine(mpv, file('engine.pid'));
const player = new Player(engine, library, session, history);
const lyrics = new Lyrics(lyricStore, settings);
let win;
let engineReady;

const send = (name, data) => { if (win && !win.isDestroyed()) win.webContents.send(name, data); };
const folders = () => settings.data.folders ?? [app.getPath('music')];
const publicLibrary = () => ({ songs: library.songs, seeds: Object.fromEntries(Object.entries(libStore.data.art).map(([k, v]) => [k, v.seed])) });
const applyAudio = () => { player.speed = settings.data.speed; return engine.setProcessing({ ...settings.data, replayGain: settings.data.replayGain }); };

let scanning = null;
function scan() {
  return (scanning ??= library.scan(folders(), (p) => send('scan', p)).then((r) => {
    player.prune(); send('library', publicLibrary()); send('scan', null); return r;
  }).finally(() => { scanning = null; }));
}

async function saveRemoteImage(url) {
  const r = await fetch(url, { signal: AbortSignal.timeout(12000) });
  return r.ok ? library.saveArt(Buffer.from(await r.arrayBuffer())) : null;
}
const simple = (s) => s.normalize('NFKD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^\p{L}\p{N}]/gu, '');

const api = {
  init: () => ({ ...publicLibrary(), settings: settings.data, folders: folders(), player: player.snapshot(), history: history.data, user: user.data, devices: engine.props['audio-device-list'] || [], version: app.getVersion() }),
  scheme,
  scan,
  async setSettings(patch) {
    for (const k of Object.keys(patch)) if (k in settings.data) settings.data[k] = patch[k];
    settings.save();
    if ('device' in patch) await engine.setDevice(patch.device);
    if ('exclusive' in patch) await engine.setExclusive(patch.exclusive);
    if (['eqOn', 'eq', 'mono', 'replayGain', 'speed', 'pitch', 'volume', 'gapless'].some((k) => k in patch)) await applyAudio();
    if ('lyricsProviders' in patch) lyrics.cache.clear();
    if ('theme' in patch || 'overlay' in patch) return;
  },
  titlebar: (color, symbolColor) => win.setTitleBarOverlay({ color, symbolColor, height: 38 }),
  async addFolder() {
    const r = await dialog.showOpenDialog(win, { title: 'Add a music folder', properties: ['openDirectory'] });
    if (r.canceled) return folders();
    settings.data.folders = [...new Set([...folders(), ...r.filePaths])];
    settings.save(); scan(); return folders();
  },
  removeFolder(f) { settings.data.folders = folders().filter((x) => x !== f); settings.save(); scan(); return folders(); },
  showFile(id) { const s = library.byId(id); if (s) shell.showItemInFolder(s.file); },
  openLink(url) { if (/^https:\/\//.test(url)) shell.openExternal(url); },

  play: (ids, i, sh) => player.play(ids, i, sh),
  jump: (i) => player.start(i),
  toggle: () => player.toggle(), next: () => player.next(), prev: () => player.prev(), seek: (t) => player.seek(t),
  add: (ids, nxt) => player.add(ids, nxt), move: (a, b) => player.move(a, b), removeAt: (i) => player.remove(i), clearQueue: () => player.clear(),
  shuffle: (on) => player.setShuffle(on), repeat: (r) => player.setRepeat(r), sleep: (s) => player.setSleep(s),

  setUser(data) { user.data.liked = data.liked; user.data.playlists = data.playlists; user.save(); },
  async exportPlaylist(name, ids) {
    const r = await dialog.showSaveDialog(win, { defaultPath: name.replace(/[\\/:*?"<>|]/g, '_') + '.m3u8', filters: [{ name: 'Playlist', extensions: ['m3u8'] }] });
    if (r.canceled) return false;
    const rows = ids.map((id) => library.byId(id)).filter(Boolean).map((s) => `#EXTINF:${Math.round(s.duration)},${s.artist} - ${s.title}\n${s.file}`);
    fs.writeFileSync(r.filePath, '#EXTM3U\n' + rows.join('\n') + '\n'); return true;
  },
  async importPlaylist() {
    const r = await dialog.showOpenDialog(win, { filters: [{ name: 'Playlist', extensions: ['m3u', 'm3u8'] }] });
    if (r.canceled) return null;
    const p = r.filePaths[0];
    const byFile = new Map(library.songs.map((s) => [s.file.toLowerCase(), s.id]));
    const rows = fs.readFileSync(p, 'utf8').split(/\r?\n/).filter((l) => l.trim() && !l.startsWith('#'));
    const ids = rows.map((l) => byFile.get(path.resolve(path.dirname(p), l.trim()).toLowerCase())).filter(Boolean);
    return { name: path.basename(p, path.extname(p)), ids, missing: rows.length - ids.length };
  },

  async lyrics(id) { const s = library.byId(id); return s ? lyrics.resolve(s) : null; },
  async lyricsLocal(id) { return lyrics.local(library.byId(id)); },
  async lyricsOnline(id, query) { return lyrics.online(library.byId(id), query); },
  lyricsPick(id, choice) { lyrics.update(id, { chosen: choice, hidden: null, offset: null }); },
  lyricsHide(id) { lyrics.update(id, { chosen: null, hidden: true }); },
  lyricsReset(id) { lyrics.update(id, { chosen: null, auto: null, hidden: null, offset: null }); },
  lyricsOffset(id, offset) { lyrics.update(id, { offset: offset || null }); },
  lyricsText: (l) => toLrc(l),
  lyricsEdit(id, text) {
    const s = library.byId(id), ly = parseAny(text);
    if (!ly) throw new Error('There are no lyrics in that text.');
    lyrics.update(id, { chosen: { id: 'edited', source: 'Edited by you', title: s.title, artist: s.artist, album: s.album, duration: s.duration, lyrics: ly }, hidden: null, offset: null });
  },
  async lyricsExport(id, ly) {
    const s = library.byId(id); // The save dialog asks before replacing an existing file.
    const r = await dialog.showSaveDialog(win, { defaultPath: s.file.replace(/\.[^.]+$/, '') + (ly.type === 'plain' ? '.txt' : '.lrc'), filters: [{ name: 'Lyrics', extensions: ['lrc', 'txt'] }] });
    if (r.canceled) return false;
    fs.writeFileSync(r.filePath, toLrc(ly)); return true;
  },

  async artist(name) {
    const known = libStore.data.artists[name];
    if (known && Date.now() - known.at < 30 * 864e5) return known;
    if (!settings.data.onlineArtists) return null;
    const out = { at: Date.now(), art: null, bio: null };
    let failed = false;
    const bio = async () => {
      const j = await getJson('https://en.wikipedia.org/api/rest_v1/page/summary/' + encodeURIComponent(name.replace(/ /g, '_')));
      if (j?.type === 'standard' && /sing|music|band|rapper|composer|vocal|record|song|producer|dj/i.test(`${j.description} ${j.extract}`)) { out.bio = j.extract; out.link = j.content_urls?.desktop?.page; }
    };
    const pic = async () => {
      const j = await getJson('https://api.deezer.com/search/artist?' + new URLSearchParams({ q: name, limit: '10' }));
      const hit = j?.data?.filter((a) => simple(a.name) === simple(name)).sort((a, b) => b.nb_fan - a.nb_fan)[0]; // namesakes: the best known one
      if (hit?.picture_xl && !/\/artist\/\//.test(hit.picture_xl)) out.art = await saveRemoteImage(hit.picture_xl);
    };
    for (const r of await Promise.allSettled([bio(), pic()])) if (r.status === 'rejected') failed = true;
    if (!failed) { libStore.data.artists[name] = out; libStore.save(); }
    return { ...out, seed: out.art && libStore.data.art[out.art]?.seed };
  },
};

function createWindow() {
  const b = settings.data.bounds;
  win = new BrowserWindow({
    width: b?.width || 1360, height: b?.height || 820, x: b?.x, y: b?.y, minWidth: 880, minHeight: 600, show: false, backgroundColor: '#141218',
    icon: path.join(__dirname, '../renderer/assets/icon.png'), titleBarStyle: 'hidden', titleBarOverlay: { color: '#00000000', symbolColor: '#ffffff', height: 38 },
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, sandbox: true, nodeIntegration: false, spellcheck: false },
  });
  win.removeMenu();
  if (b?.max) win.maximize();
  win.once('ready-to-show', () => win.show());
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (e) => e.preventDefault());
  if (!app.isPackaged) win.webContents.on('before-input-event', (_, i) => { if (i.type === 'keyDown' && i.key === 'F12') win.webContents.toggleDevTools(); });
  win.on('close', () => { settings.data.bounds = { ...win.getNormalBounds(), max: win.isMaximized() }; settings.save(); });
  win.loadURL('rhythm://app/index.html');
}

app.whenReady().then(async () => {
  const root = path.join(__dirname, '../renderer');
  protocol.handle('rhythm', (req) => {
    const u = new URL(req.url);
    const name = decodeURIComponent(u.pathname).replace(/^\/+/, '');
    const base = u.host === 'art' ? file('art') : root;
    const p = path.resolve(base, name || 'index.html');
    if (!p.startsWith(base + path.sep) || !fs.existsSync(p)) return new Response('', { status: 404 });
    return net.fetch(pathToFileURL(p).toString());
  });
  ipcMain.handle('call', async (e, name, args) => {
    if (e.senderFrame?.url.startsWith('rhythm://app/') !== true || !Object.hasOwn(api, name)) return { error: 'Not allowed' };
    try { await engineReady; return { value: await api[name](...args) }; } catch (err) { console.error(name, err); return { error: err.message }; }
  });
  engine.on('fatal', (m) => send('notice', m + ' Restart Rhythm to play music again.'));
  engine.on('notice', (m) => send('notice', m));
  engine.on('devices', (d) => send('devices', d));
  player.on('notice', (m) => send('notice', m));
  player.on('push', () => send('player', player.snapshot()));
  player.on('history', () => send('history', history.data));
  let lastTime = 0;
  player.on('time', () => { if (Date.now() - lastTime > 200) { lastTime = Date.now(); send('time', { pos: player.pos, at: player.at }); } });

  engineReady = (async () => {
    await engine.start();
    await engine.setDevice(settings.data.device);
    await applyAudio();
    engine.exclusiveWanted = settings.data.exclusive;
    await engine.set('pause', true);
    player.pos = session.data.pos || 0; // resume where the last session stopped
  })().catch((e) => send('notice', e.message));
  createWindow();
  await engineReady;
  scan().catch((e) => console.error('scan', e));
});

app.on('second-instance', () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });
app.on('window-all-closed', () => app.quit());
app.on('before-quit', () => { player.flushPlay(); player.save(); stores.forEach((s) => { try { s.flush(); } catch (e) { console.error(e); } }); });
app.on('will-quit', () => engine.stop());
