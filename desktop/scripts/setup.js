// Gets the pieces that are not stored in this folder: shared assets from the Android app, and the mpv engine.
const fs = require('fs'), path = require('path'), crypto = require('crypto'), os = require('os');
const { execFileSync } = require('child_process');
const root = path.join(__dirname, '..'), repo = path.join(root, '..');
const MPV = 'https://github.com/shinchiro/mpv-winbuild-cmake/releases/download/20261210/mpv-x86_64-20261210-git-afd386480c.7z';
const SHA = 'f91b579ecbbf620c7dcd4de100e5a79589fb5ea224e9d2e95c78c792d5eea63a';
(async () => {
  const assets = path.join(root, 'src/renderer/assets');
  fs.mkdirSync(assets, { recursive: true });
  for (const f of ['app/src/main/res/font/geom.ttf', 'app/src/main/res/font/material_symbols_outlined.ttf', 'app/src/main/assets/autoeq_profiles.json', 'assets/icon.png']) {
    const to = path.join(assets, path.basename(f));
    if (!fs.existsSync(to)) fs.copyFileSync(path.join(repo, f), to);
  }
  const exe = path.join(root, 'vendor/mpv/mpv.exe');
  if (!fs.existsSync(exe)) {
    console.log('Downloading mpv (35 MB)...');
    const r = await fetch(MPV);
    if (!r.ok) throw new Error(`mpv download failed: HTTP ${r.status}`);
    const buf = Buffer.from(await r.arrayBuffer());
    if (crypto.createHash('sha256').update(buf).digest('hex') !== SHA) throw new Error('mpv download does not match its checksum');
    const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'rhythm-mpv-'));
    fs.writeFileSync(path.join(tmp, 'mpv.7z'), buf);
    execFileSync(path.join(process.env.SystemRoot, 'System32/tar.exe'), ['-xf', path.join(tmp, 'mpv.7z'), '-C', tmp, 'mpv.exe']);
    fs.mkdirSync(path.dirname(exe), { recursive: true });
    fs.copyFileSync(path.join(tmp, 'mpv.exe'), exe);
    fs.rmSync(tmp, { recursive: true, force: true });
  }
  console.log('Ready. Run: npm start');
})().catch((e) => { console.error(e.message); process.exit(1); });
