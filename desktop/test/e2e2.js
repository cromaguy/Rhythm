// Second pass: media keys, restart/resume, crash recovery, full-volume signal path. Plays to a virtual device if there is one.
const { _electron } = require('playwright-core'); const { execFileSync, execSync } = require('child_process');
const path = require('path'), fs = require('fs'), os = require('os');
(async () => {
  const out = process.argv[2] || path.join(os.tmpdir(), 'rhythm-e2e2'); fs.mkdirSync(out, { recursive: true });
  const data = path.join(out, 'profile'); fs.rmSync(data, { recursive: true, force: true });
  const launch = async () => { const app = await _electron.launch({ args: ['.'], cwd: path.join(__dirname, '..'), env: { ...process.env, RHYTHM_DATA: data } }); const p = await app.firstWindow(); p.setDefaultTimeout(9000); await p.waitForSelector('body[data-ready]'); return { app, p, call: (...a) => p.evaluate((x) => window.rhythm.call(...x), a) }; };
  const check = (n, ok, x = '') => { console.log(ok ? 'PASS' : 'FAIL', n, x); if (!ok) process.exitCode = 1; };
  const alive = (pid) => { try { process.kill(pid, 0); return true; } catch { return false; } };
  let a = await launch(); const wait = (ms) => new Promise((r) => setTimeout(r, ms)); const shot = (n) => a.p.screenshot({ path: path.join(out, n + '.png') });
  try {
    let lib; for (let i = 0; i < 100; i++) { lib = await a.call('init'); if (lib.songs.length) break; await wait(500); }
    const virt = lib.devices.find((d) => /Steam Streaming Speakers/.test(d.description));
    if (virt) await a.call('setSettings', { device: virt.name }); else await a.call('setSettings', { volume: 0 });
    await a.call('setSettings', { exclusive: true }); const s = lib.songs.filter((x) => x.rate === 48000).slice(0, 6); await a.call('play', s.map((x) => x.id), 0); await wait(2000);
    let st = (await a.call('init')).player; console.log('signal', JSON.stringify(st.signal));
    // Windows media controls -> next
    const ps = `Add-Type -AssemblyName System.Runtime.WindowsRuntime; $m=([System.WindowsRuntimeSystemExtensions].GetMethods()|?{$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -like 'IAsyncOperation*1'})[0]; function W($o,$t){$x=$m.MakeGenericMethod($t).Invoke($null,@($o));$x.Wait(4000)|Out-Null;$x.Result}; $T=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]; $g=W ($T::RequestAsync()) $T; foreach($s in $g.GetSessions()){ if($s.SourceAppUserModelId -match 'mpv|rhythm|electron'){ $p=W ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]); $s.SourceAppUserModelId+' | '+$p.Title; W ($s.TrySkipNextAsync()) ([bool]) } }`;
    let r = ''; try { r = execFileSync('powershell.exe', ['-NoProfile', '-Command', ps], { encoding: 'utf8', timeout: 20000 }).trim(); } catch (e) { r = e.message.slice(0, 300); }
    await wait(1500); const nx = (await a.call('init')).player; check('Windows media controls: next', nx.index === 1, r.replace(/\s+/g, ' '));
    // same-format transition: wall clock vs. track time shows any gap
    await a.call('jump', 0); await wait(1500); await a.call('seek', s[0].duration - 3); await wait(400); const m0 = (await a.call('init')).player, t0 = m0.at; await wait(5000); const m1 = (await a.call('init')).player;
    const gap = (m1.at - t0) / 1000 - ((s[0].duration - m0.pos) + m1.pos); check('gapless hand-over', m1.index === 1 && Math.abs(gap) < 0.35, `gap ${(gap * 1000).toFixed(0)} ms`);
    await a.call('toggle'); await wait(300); const at = (await a.call('init')).player;
    await a.app.close(); a = await launch(); await wait(300); const back = (await a.call('init')).player;
    check('restart restores queue and position', back.index === at.index && back.items.length === s.length && Math.abs(back.pos - at.pos) < 1 && !back.playing, `${at.pos.toFixed(1)} -> ${back.pos.toFixed(1)}`);
    await a.call('toggle'); await wait(1800); const res = (await a.call('init')).player; check('resumes there', res.playing && res.pos >= at.pos, res.pos.toFixed(1));
    const pid = +fs.readFileSync(path.join(data, 'engine.pid')), mainPid = await a.app.evaluate(() => process.pid); console.log('spawned', a.app.process().pid, 'main', mainPid); execSync(`taskkill /F /PID ${mainPid}`); await wait(2500); const orphan = alive(pid);
    a = await launch(); await wait(500); check('crash recovery stops leftover engine', !alive(pid), `was orphaned: ${orphan}`);
    // seed history to see the filled pages, then light theme
    await a.app.close(); const now = Date.now(), H = []; for (let d = 6; d >= 0; d--) for (let k = 0; k < 4 + d; k++) H.push([lib.songs[(k * k + d) % 40].id, now - d * 864e5 - (12 - k) * 300000, 90 + k * 40]); fs.writeFileSync(path.join(data, 'history.json'), JSON.stringify(H));
    a = await launch(); await wait(1200); await shot('home'); await a.p.click('#rail [data-go=stats]'); await wait(500); await shot('stats');
    await a.p.click('#rail [data-go=settings]'); await a.p.selectOption('[data-ch=theme]', 'light'); await a.p.click('#rail [data-go=library]'); await wait(700); await shot('light');
    await a.p.click('[data-arg=playlists]'); await a.p.click('[data-act=newlist]'); await a.p.fill('.txtin', 'Test list'); await a.p.keyboard.press('Enter'); await wait(500); check('playlist created', (await a.call('init')).user.playlists.length === 1); await a.p.keyboard.press('Escape'); await a.p.click('[data-arg=songs]'); await wait(300);
    await a.p.click('.row [data-more]'); await wait(300); await shot('menu');
    const over = await a.p.$eval('#view', (v) => v.scrollWidth - v.clientWidth); check('no sideways scroll', over <= 0, over);
  } catch (e) { check('run', false, e.stack); await shot('fail').catch(() => {}); }
  await a.app.close().catch(() => {});
})();
