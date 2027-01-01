const fs = require('fs');
const path = require('path');
const { parseAny, parseLyricsfile, parseLyrically } = require('./lyrics-parse');

const UA = 'Rhythm-Desktop/1.0';
const RANK = { word: 3, line: 2, plain: 1 };

async function getJson(url) {
  const r = await fetch(url, { headers: { 'User-Agent': UA, Accept: 'application/json' }, signal: AbortSignal.timeout(12000) });
  if (r.status === 404 || r.status === 401) return null; // no lyrics, or not available without a key
  if (!r.ok) throw new Error(`HTTP ${r.status}`);
  return r.json();
}

const cleanTitle = (s) => s.replace(/\s*[([](?:from|feat|ft|with|official|lyric|remaster|original|ost|bit\b)[^)\]]*[)\]]/gi, '').replace(/\s+-\s+(?:single|remaster.*)$/i, '').replace(/\s*\[[^\]]*\]/g, '').trim() || s;
const firstArtist = (s) => s.split(/\s*[,;&/]\s*|\s+feat\.?\s+/i)[0].trim();
const norm = (s) => (s || '').normalize('NFKD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
const LANGS = { telugu: /[\u0C00-\u0C7F]/, tamil: /[\u0B80-\u0BFF]/, hindi: /[\u0900-\u097F]/, malayalam: /[\u0D00-\u0D7F]/, kannada: /[\u0C80-\u0CFF]/, punjabi: /[\u0A00-\u0A7F]/, bengali: /[\u0980-\u09FF]/ };

// 0..100 confidence that a result is this exact recording.
function score(song, c) {
  const a = norm(cleanTitle(song.title)), b = norm(cleanTitle(c.title || ''));
  let s = !b ? 25 : a === b ? 45 : a.includes(b) || b.includes(a) ? 32 : 0;
  const ca = norm(c.artist);
  const names = song.artist.split(/\s*[,;&/]\s*/).map(norm).filter(Boolean);
  if (!ca) s += 12; else if (names.some((n) => ca.includes(n) || n.includes(ca))) s += 25;
  if (c.duration && song.duration) { const d = Math.abs(c.duration - song.duration); s += d <= 2 ? 30 : d <= 4 ? 20 : d <= 8 ? 5 : -30; } else s += 10;
  // Soundtracks ship the same tune in several languages.
  const want = Object.keys(LANGS).find((l) => `${song.title} ${song.album}`.toLowerCase().includes(l));
  if (want) {
    const other = Object.keys(LANGS).find((l) => l !== want && `${c.title} ${c.album}`.toLowerCase().includes(l));
    const text = c.lyrics?.lines.map((l) => l.text).join('') || '';
    const script = Object.keys(LANGS).find((l) => l !== want && LANGS[l].test(text));
    if (other || (script && !LANGS[want].test(text))) s -= 50;
  }
  return Math.max(0, Math.min(100, s));
}

const providers = {
  async lrclib(song, q) {
    const base = 'https://lrclib.net/api/search?';
    const tries = q ? [{ q }] : [{ track_name: cleanTitle(song.title), artist_name: firstArtist(song.artist) }, { track_name: cleanTitle(song.title), album_name: song.album }, { q: `${cleanTitle(song.title)} ${firstArtist(song.artist)}` }];
    const seen = new Map();
    for (const t of tries) {
      for (const r of (await getJson(base + new URLSearchParams(t))) || []) if (!seen.has(r.id)) seen.set(r.id, r);
      if (seen.size >= 3) break;
    }
    const out = [];
    for (const r of seen.values()) {
      const meta = { source: 'LRCLIB', provider: 'lrclib', title: r.trackName || r.name, artist: r.artistName, album: r.albumName, duration: r.duration };
      let ly = null;
      if (r.lyricsfile) { try { ly = parseLyricsfile(r.lyricsfile); } catch {} }
      if (ly?.type === 'word') out.push({ ...meta, id: `lrclib:${r.id}:word`, lyrics: ly });
      const line = r.syncedLyrics && parseAny(r.syncedLyrics);
      if (line) out.push({ ...meta, id: `lrclib:${r.id}:line`, lyrics: line });
      else if (r.plainLyrics) out.push({ ...meta, id: `lrclib:${r.id}:plain`, lyrics: { type: 'plain', lines: r.plainLyrics.split('\n').map((text) => ({ text })) } });
    }
    return out;
  },
  async lyrically(song, q) {
    const term = q || `${firstArtist(song.artist)} ${cleanTitle(song.title)}`;
    const found = (await getJson('https://itunes.apple.com/search?' + new URLSearchParams({ term, entity: 'song', limit: '10' })))?.results || [];
    const cands = found.map((r) => ({ r, s: score(song, { title: r.trackName, artist: r.artistName, album: r.collectionName, duration: r.trackTimeMillis / 1000 }) }))
      .filter((x) => q || x.s >= 55).sort((a, b) => b.s - a.s).slice(0, 3);
    const got = await Promise.all(cands.map(async ({ r }) => {
      const ly = parseLyrically(await getJson(`https://lyrics.paxsenix.org/apple-music/lyrics?id=${r.trackId}`).catch(() => null));
      return ly && { id: `lyrically:${r.trackId}`, source: 'Lyrically (Apple Music)', provider: 'lyrically', title: r.trackName, artist: r.artistName, album: r.collectionName, duration: r.trackTimeMillis / 1000, lyrics: ly };
    }));
    return got.filter(Boolean);
  },
  async betterlyrics(song, q) {
    if (q) return [];
    const j = await getJson('https://lyrics-api.boidu.dev/getLyrics?' + new URLSearchParams({ a: firstArtist(song.artist), s: cleanTitle(song.title) }));
    const ly = j?.ttml && parseAny(j.ttml);
    return ly ? [{ id: 'betterlyrics', source: 'Better Lyrics', provider: 'betterlyrics', title: cleanTitle(song.title), artist: firstArtist(song.artist), album: '', duration: 0, lyrics: ly }] : [];
  },
};

class Lyrics {
  constructor(store, settings) { this.store = store; this.settings = settings; this.cache = new Map(); }

  async local(song) {
    const out = [];
    const add = (id, source, raw) => { const lyrics = parseAny(raw); if (lyrics) out.push({ id, source, title: song.title, artist: song.artist, album: song.album, duration: song.duration, lyrics, local: true }); };
    const stem = path.basename(song.file, path.extname(song.file)).toLowerCase();
    try {
      for (const n of (await fs.promises.readdir(path.dirname(song.file))).sort()) {
        const l = n.toLowerCase();
        if (l.startsWith(stem + '.') && /\.(elrc|lrc|ttml|txt)(\s*\(\d+\))?$/.test(l)) add(`file:${n}`, `File ${n.slice(stem.length)}`, await fs.promises.readFile(path.join(path.dirname(song.file), n), 'utf8'));
      }
    } catch {}
    try {
      const { parseFile } = await import('music-metadata');
      const { common } = await parseFile(song.file, { skipCovers: true });
      (common.lyrics || []).forEach((l, i) => {
        if (l.syncText?.length && l.syncText.some((x) => x.timestamp > 0)) {
          const lines = l.syncText.map((x) => ({ t: x.timestamp || 0, end: 0, text: (x.text || '').trim() }));
          lines.forEach((x, k) => { x.end = lines[k + 1]?.t ?? x.t + 6000; });
          out.push({ id: `embedded:${i}`, source: 'Embedded', title: song.title, artist: song.artist, album: song.album, duration: song.duration, lyrics: parseAny(l.text)?.type === 'word' ? parseAny(l.text) : { type: 'line', lines }, local: true });
        } else add(`embedded:${i}`, 'Embedded', l.text || '');
      });
    } catch {}
    // Taggers often store the same lyrics in several fields.
    const seen = new Set();
    return out.filter((x) => { const k = x.lyrics.type + x.lyrics.lines.map((l) => `${l.t}${l.text}`).join('|'); return !seen.has(k) && seen.add(k); });
  }

  async online(song, query) {
    const key = `${song.id}|${query || ''}`;
    if (this.cache.has(key)) return this.cache.get(key);
    const on = Object.keys(providers).filter((p) => this.settings.data.lyricsProviders[p]);
    const res = await Promise.allSettled(on.map((p) => providers[p](song, query)));
    const errors = res.flatMap((r, i) => (r.status === 'rejected' ? [on[i]] : []));
    const items = res.flatMap((r) => (r.status === 'fulfilled' ? r.value : [])).map((c) => ({ ...c, score: score(song, c) }))
      .sort((a, b) => (b.score >= 70) - (a.score >= 70) || RANK[b.lyrics.type] - RANK[a.lyrics.type] || b.score - a.score);
    const out = { items, errors };
    if (!errors.length) { this.cache.set(key, out); if (this.cache.size > 60) this.cache.delete(this.cache.keys().next().value); }
    return out;
  }

  // Lyrics to show: the version the user picked, else what came with the song, else online (order is a setting).
  async resolve(song) {
    const saved = this.store.data[song.id] || {};
    const wrap = (c, extra) => (c ? { ...c, offset: saved.offset || 0, ...extra } : null);
    if (saved.hidden) return { none: true, hidden: true };
    if (saved.chosen) return wrap(saved.chosen, { picked: true });
    const { lyricsPreference: pref, preferWord } = this.settings.data;
    const local = await this.local(song);
    const best = (list) => [...list].sort((a, b) => RANK[b.lyrics.type] - RANK[a.lyrics.type])[0];
    const embedded = local.filter((x) => x.id.startsWith('embedded')), files = local.filter((x) => x.id.startsWith('file'));
    const mine = pref === 'local' ? best(files) || best(embedded) : best(embedded) && RANK[best(embedded).lyrics.type] >= RANK[best(files)?.lyrics.type || 'plain'] ? best(embedded) : best(files) || best(embedded);
    const wantOnline = pref === 'online' || !mine || (preferWord && mine.lyrics.type !== 'word');
    if (!wantOnline) return wrap(mine);
    if (saved.auto) return wrap(saved.auto);
    const { items, errors } = await this.online(song);
    const hit = items.find((x) => x.score >= 70);
    if (hit && (pref === 'online' || !mine || RANK[hit.lyrics.type] > RANK[mine.lyrics.type])) {
      this.store.data[song.id] = { ...saved, auto: hit }; // available offline next time
      this.store.save();
      return wrap(hit);
    }
    return wrap(mine) || { none: true, errors, offline: errors.length > 0 && !items.length };
  }

  update(id, patch) {
    const e = { ...this.store.data[id], ...patch };
    for (const k of Object.keys(e)) if (e[k] == null) delete e[k];
    if (Object.keys(e).length) this.store.data[id] = e; else delete this.store.data[id];
    this.store.save();
  }
}
module.exports = { Lyrics, score, cleanTitle, providers, getJson };
