const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const crypto = require('crypto');
const { nativeImage } = require('electron');
const { seedFromImage } = require('./theme');

const EXT = new Set(['.flac', '.mp3', '.m4a', '.aac', '.ogg', '.oga', '.opus', '.wav', '.aif', '.aiff', '.wv', '.ape', '.wma', '.alac', '.mka', '.dsf', '.dff', '.ac3', '.eac3', '.tta', '.mpc']);
const VERSION = 3;
const sha = (s) => crypto.createHash('sha1').update(s).digest('hex').slice(0, 20);
const splitArtists = (s) => [...new Set((s || '').split(/\s*[,;]\s*|\s+&\s+|\s+(?:feat|ft)\.?\s+|\s+\/\s+/i).map((x) => x.trim()).filter(Boolean))];

async function walk(dir, out, errors) {
  let list;
  try { list = await fsp.readdir(dir, { withFileTypes: true }); } catch (e) { errors.push(`${dir}: ${e.code}`); return; }
  for (const d of list) {
    const p = path.join(dir, d.name);
    if (d.isDirectory()) { if (!d.name.startsWith('.') && !d.name.startsWith('$')) await walk(p, out, errors); }
    else if (EXT.has(path.extname(d.name).toLowerCase())) out.push(p);
  }
}

function quality(s) {
  if (s.lossless) return s.bits > 16 || s.rate > 48000 ? 'hires' : 'cd';
  return s.bitrate >= 256000 ? 'high' : 'standard';
}

class Library {
  constructor(store, artDir) { this.store = store; this.artDir = artDir; fs.mkdirSync(artDir, { recursive: true }); }
  get songs() { return this.store.data.songs; }
  byId(id) { return (this.index ??= new Map(this.songs.map((s) => [s.id, s]))).get(id); }

  async saveArt(buf) {
    const id = sha(buf);
    const big = path.join(this.artDir, id + '.jpg');
    const known = this.store.data.art[id];
    if (known && fs.existsSync(big)) return id;
    const img = nativeImage.createFromBuffer(Buffer.from(buf));
    if (img.isEmpty()) return null;
    const { width, height } = img.getSize();
    const scale = (px) => (Math.max(width, height) > px ? img.resize(width >= height ? { width: px, quality: 'best' } : { height: px, quality: 'best' }) : img);
    await fsp.writeFile(big, scale(1200).toJPEG(90));
    await fsp.writeFile(path.join(this.artDir, id + '.t.jpg'), scale(240).toJPEG(86));
    this.store.data.art[id] = { seed: await seedFromImage(img) };
    return id;
  }

  async read(file, st) {
    const { parseFile } = await (this.mm ??= import('music-metadata'));
    let meta = { common: {}, format: {} };
    let bad = false;
    try { meta = await parseFile(file, { duration: false }); } catch { bad = true; }
    const { common: c, format: f } = meta;
    const base = path.basename(file, path.extname(file));
    const dash = base.lastIndexOf(' - ');
    const artist = c.artist || c.artists?.join(', ') || (dash > 0 ? base.slice(dash + 3) : 'Unknown Artist');
    let art = null;
    const pic = c.picture?.find((p) => /front/i.test(p.type || '')) || c.picture?.[0];
    try {
      if (pic) art = await this.saveArt(pic.data);
      else for (const n of ['cover.jpg', 'folder.jpg', 'front.jpg', 'cover.png', 'folder.png']) {
        const p = path.join(path.dirname(file), n);
        if (fs.existsSync(p)) { art = await this.saveArt(await fsp.readFile(p)); break; }
      }
    } catch (e) { console.error('art', file, e.message); }
    const s = {
      id: sha(file.toLowerCase()), file, mtime: st.mtimeMs, size: st.size, added: st.birthtimeMs || st.mtimeMs, v: VERSION, bad,
      title: c.title || (dash > 0 ? base.slice(0, dash) : base), artist, artists: splitArtists(artist), album: c.album || 'Unknown Album',
      albumArtist: c.albumartist || artist, year: c.year || null, genre: (c.genre || []).join(', '), composer: (c.composer || []).join(', '),
      track: c.track?.no || null, disc: c.disk?.no || null, duration: f.duration || 0, rate: f.sampleRate || 0, bits: f.bitsPerSample || 0,
      channels: f.numberOfChannels || 0, bitrate: f.bitrate || (f.duration ? (st.size * 8) / f.duration : 0),
      codec: (f.codec || f.container || path.extname(file).slice(1)).toUpperCase(), lossless: !!f.lossless, art, hasLyrics: !!c.lyrics?.length,
    };
    s.albumKey = sha((s.album + '|' + (s.album === 'Unknown Album' ? '' : s.albumArtist)).toLowerCase());
    s.quality = quality(s);
    return s;
  }

  async scan(folders, onProgress) {
    const files = [], errors = [];
    for (const f of folders) await walk(f, files, errors);
    const old = new Map(this.songs.map((s) => [s.file, s]));
    const result = [];
    let done = 0, i = 0;
    const list = [...new Set(files)];
    const worker = async () => {
      while (i < list.length) {
        const file = list[i++];
        try {
          const st = await fsp.stat(file);
          const o = old.get(file);
          result.push(o && o.v === VERSION && o.mtime === st.mtimeMs && o.size === st.size ? o : await this.read(file, st));
        } catch (e) { errors.push(`${file}: ${e.message}`); }
        done++;
        if (done % 8 === 0 || done === list.length) onProgress({ done, total: list.length });
      }
    };
    await Promise.all(Array.from({ length: 4 }, worker));
    // A folder that could not be read (unplugged drive) keeps its songs.
    for (const s of this.songs) if (errors.some((e) => folders.some((f) => e.startsWith(f + ':') && s.file.startsWith(f)))) result.push(s);
    this.store.data.songs = result.sort((a, b) => b.added - a.added);
    this.index = null;
    this.store.flush();
    return { count: result.length, errors };
  }
}
module.exports = { Library, splitArtists, sha };
