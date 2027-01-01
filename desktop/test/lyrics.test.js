const { test } = require('node:test');
const assert = require('node:assert');
const { parseAny, parseLyrically, toLrc } = require('../src/main/lyrics-parse');
const { score, cleanTitle } = require('../src/main/lyrics');

test('line LRC: metadata skipped, multiple stamps, offset', () => {
  const l = parseAny('[ti:x]\n[offset:+500]\n[00:01.54]one\n[00:04.00][00:08.000]two');
  assert.equal(l.type, 'line');
  assert.deepEqual(l.lines.map((x) => [x.t, x.text]), [[1040, 'one'], [3500, 'two'], [7500, 'two']]);
  assert.equal(l.lines[0].end, 3500);
});
test('enhanced LRC words', () => {
  const l = parseAny('[00:00.78]<00:00.78>Achchha <00:01.36>chalta<00:02.42>\n[00:06.02]<00:06.02>Mere <00:06.62>zikr');
  assert.equal(l.type, 'word');
  assert.equal(l.lines[0].text, 'Achchha chalta');
  assert.deepEqual(l.lines[0].words[1], { t: 1360, end: 2420, text: 'chalta' });
  assert.ok(l.lines[1].words[1].end > 6620);
});
test('repeated timestamp is a translation', () => {
  const l = parseAny('[00:01.00]hola\n[00:01.00]hello\n[00:02.00]b');
  assert.equal(l.lines.length, 2);
  assert.equal(l.lines[0].tr, 'hello');
});
test('TTML words, syllables, background', () => {
  const l = parseAny('<tt><body><div><p begin="1.0" end="3.5" ttm:agent="v1"><span begin="1.0" end="1.4">Hel</span><span begin="1.4" end="2">lo</span> <span begin="2" end="3">you &amp; me</span><span ttm:role="x-bg"><span begin="3" end="3.4">(ooh)</span></span></p></div></body></tt>');
  assert.equal(l.type, 'word');
  assert.equal(l.lines[0].text, 'Hello you & me');
  assert.equal(l.lines[1].bg, true);
  assert.equal(l.lines[1].text, '(ooh)');
});
test('LRCLIB lyricsfile rebuilds spaces', () => {
  const l = parseAny("version: '1.0'\nlines:\n- text: Hey you\n  start_ms: 100\n  end_ms: 900\n  words:\n  - text: Hey\n    start_ms: 100\n  - text: you\n    start_ms: 500\n");
  assert.equal(l.type, 'word');
  assert.deepEqual(l.lines[0].words, [{ t: 100, end: 500, text: 'Hey ' }, { t: 500, end: 900, text: 'you' }]);
});
test('Lyrically syllable parts join', () => {
  const l = parseLyrically({ type: 'Syllable', content: [{ timestamp: 1, endtime: 9, text: [{ text: 'ordi', part: true, timestamp: 1, endtime: 4 }, { text: 'nary', part: false, timestamp: 4, endtime: 9 }] }] });
  assert.equal(l.lines[0].text, 'ordinary');
});
test('plain text and round trip', () => {
  assert.equal(parseAny('a\nb').type, 'plain');
  const src = '[00:01.00]<00:01.00>a <00:02.00>b<00:03.00>';
  assert.equal(toLrc(parseAny(src)), src);
});
test('matching rejects wrong length and wrong language', () => {
  const song = { title: 'Veera Veera (From "OM") [Telugu]', artist: 'Sai Abhyankkar & Ritesh', album: 'OM', duration: 200 };
  assert.equal(cleanTitle(song.title), 'Veera Veera');
  const ok = { title: 'Veera Veera', artist: 'Sai Abhyankkar', duration: 201, lyrics: { lines: [{ text: 'వీర' }] } };
  assert.ok(score(song, ok) >= 70);
  assert.ok(score(song, { ...ok, duration: 260 }) < 70);
  assert.ok(score(song, { ...ok, lyrics: { lines: [{ text: 'வீர' }] } }) < 70);
});
