// Launches the real app with an isolated profile and drives it. Usage: node test/e2e.js [outDir]
const { _electron } = require('playwright-core');
const path = require('path'), fs = require('fs'), os = require('os');
(async () => {
  const out = process.argv[2] || path.join(os.tmpdir(), 'rhythm-e2e'); fs.mkdirSync(out, { recursive: true });
  const data = path.join(out, 'profile'); fs.rmSync(data, { recursive: true, force: true });
  const app = await _electron.launch({ ...(process.env.RHYTHM_EXE ? { executablePath: process.env.RHYTHM_EXE, args: [] } : { args: ['.'], cwd: path.join(__dirname, '..') }), env: { ...process.env, RHYTHM_DATA: data } });
  const p = await app.firstWindow(); const errs = [];
  p.on('console', (m) => { if (['error', 'warning'].includes(m.type())) errs.push(m.text()); }); p.on('pageerror', (e) => errs.push(e.stack));
  app.process().stderr.on('data', (d) => errs.push('[main] ' + String(d).slice(0, 400)));
  const shot = (n) => p.screenshot({ path: path.join(out, n + '.png') }), wait = (ms) => p.waitForTimeout(ms);
  const call = (...a) => p.evaluate((x) => window.rhythm.call(...x), a);
  const check = (n, ok, x = '') => { console.log(ok ? 'PASS' : 'FAIL', n, x); if (!ok) process.exitCode = 1; };
  try {
    const t0 = Date.now();
    await p.waitForSelector('body[data-ready]', { timeout: 20000 });
    p.setDefaultTimeout(8000);
    let lib; for (let i = 0; i < 120; i++) { lib = await call('init'); if (lib.songs.length) break; await wait(500); }
    check('library scan', lib.songs.length > 0, `${lib.songs.length} songs in ${Date.now() - t0}ms`);
    check('shared mode by default', lib.settings.exclusive === false); await call('setSettings', { volume: 0 }); await call('play', [lib.songs[0].id], 0); await wait(2500); { const g = (await call('init')).player; check('plays in shared mode', g.playing && !g.signal.exclusive && g.pos > 0.3, `out ${g.signal.out?.samplerate} ${g.signal.out?.format}`); } await call('setSettings', { exclusive: true }); await wait(500); await shot('1-home');
    await p.click('#rail [data-go=library]'); await wait(500); await shot('2-library');
    // one file per format: the device should open at the file's own rate
    for (const [r, b] of [[44100, 16], [48000, 24], [96000, 24]]) {
      const s = lib.songs.find((x) => x.rate === r && x.bits === b); if (!s) continue;
      await call('play', [s.id], 0); await wait(1800);
      const i = (await call('init')).player, g = i.signal;
      check(`play ${r}/${b}`, i.playing && i.pos > 0.3, `pos ${i.pos.toFixed(2)} out ${g.out?.samplerate} ${g.out?.format} exclusive ${g.exclusive} altered ${g.altered}`);
      check(`  exclusive at native rate`, g.exclusive && g.out?.samplerate === r);
    }
    const song = lib.songs.find((s) => s.title.startsWith('Ordinary')) || lib.songs[0];
    await call('play', lib.songs.map((s) => s.id), lib.songs.indexOf(song)); await call('seek', 40); await wait(700);
    await p.click('#mini b'); await wait(900); await shot('3-player');
    await p.click('#p-ly'); await p.waitForSelector('#ly .ln', { timeout: 25000 }); await wait(1300); await shot('4-lyrics');
    await p.click('[data-ly=pick]'); await p.waitForFunction(() => document.querySelector('#ll') && !document.querySelector('#ll .spin'), null, { timeout: 30000 }); await wait(300); await shot('5-picker');
    const types = await p.$$eval('#lc .chip', (x) => x.map((y) => y.textContent)); check('lyrics versions', types.length === 4, types.join(' | '));
    await p.click('#lc [data-f=word]'); await p.click('#ll .opt'); await p.waitForSelector('#ly .w', { timeout: 10000 }); await call('seek', 41); await wait(1500);
    check('word highlight active', (await p.$$('.ln.on .w')).length > 0); await shot('6-word');
    await p.click('#p-full'); await wait(900); await shot('7-full'); await p.keyboard.press('Escape');
    // gapless hand-over
    const before = (await call('init')).player; await call('seek', song.duration - 2.5); await wait(4500); const aft = (await call('init')).player;
    check('seek right after start', before.pos > 30); check('auto-advance', aft.index === before.index + 1 && aft.playing && aft.pos > 0, `pos ${aft.pos.toFixed(2)}`);
    await call('repeat', 'one'); await call('seek', lib.songs[aft.index].duration - 2); await wait(4000); const rep = (await call('init')).player; check('repeat one', rep.index === aft.index && rep.playing && rep.pos < 10, `pos ${rep.pos.toFixed(2)}`); await call('repeat', 'off');
    await p.click('#p-q'); await wait(500); await shot('8-queue'); await p.keyboard.press('Escape'); await p.click('#p-out'); await wait(500); await shot('9-output'); await p.keyboard.press('Escape');
    await call('toggle'); await wait(5200); const paused = (await call('init')).player; check('pause frees the device', !paused.playing && !paused.signal.exclusive);
    await call('toggle'); await wait(1500); const res = (await call('init')).player; check('resume', res.playing && res.signal.exclusive && res.pos > paused.pos, `${paused.pos.toFixed(2)} -> ${res.pos.toFixed(2)}`);
    await call('setSettings', { eqOn: true, eq: [6, 5, 3, 1, 0, 0, 0, 0, 0, 0] }); await wait(800); const eq = (await call('init')).player; check('equalizer', eq.playing && eq.signal.altered.includes('eq')); await call('setSettings', { eqOn: false });
    await p.keyboard.press('Escape'); await wait(600);
    await p.evaluate(() => document.querySelector('#rail [data-go=stats]').click()); await wait(500); await shot('10-stats'); await p.click('#rail [data-go=search]'); await wait(500); await shot('11-search');
    await p.fill('#q', 'anirudh'); await wait(400); await shot('12-results'); await p.click('#rail [data-go=settings]'); await wait(500); await shot('13-settings'); await p.click('[data-act=eq]'); await wait(500); await shot('14-eq');
    await p.click('#rail [data-go=library]'); await p.click('[data-arg=albums]'); await wait(400); await p.click('.card'); await wait(700); await shot('15-album'); await p.click('.detail .link'); await wait(4500); await shot('16-artist');
    check('no errors', !errs.length, errs.slice(0, 6).join('\n'));
  } catch (e) { check('run', false, e.stack + '\n' + errs.slice(0, 6).join('\n')); await shot('fail').catch(() => {}); }
  await app.close();
})();
