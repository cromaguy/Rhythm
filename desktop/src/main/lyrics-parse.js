// Parsers for every lyric format Rhythm understands. All produce:
// { type: 'word'|'line'|'plain', lines: [{ t, end, text, words?: [{ t, end, text }], tr?, bg?, opp? }] }  (times in ms)
const yaml = require('js-yaml');

const stamp = (m, s, f) => (+m) * 60000 + (+s) * 1000 + (f ? Math.round(+('0.' + f) * 1000) : 0);
const TIME = /\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?\]/g;
const WORD = /<(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?>/g;

function finish(lines, type) {
  if (!lines.length) return null;
  if (type !== 'plain') {
    lines.sort((a, b) => a.t - b.t);
    lines.forEach((l, i) => {
      const next = lines[i + 1]?.t ?? l.t + 6000;
      if (!(l.end > l.t)) l.end = l.words?.length ? Math.max(l.words.at(-1).end || 0, l.t) || next : next;
    });
  }
  return { type, lines };
}

function parseLrc(raw) {
  const offset = +(raw.match(/\[offset:\s*([+-]?\d+)\s*\]/i)?.[1] || 0);
  const lines = [];
  let hasWords = false;
  for (const row of raw.replace(/^\uFEFF/, '').split(/\r?\n/)) {
    const times = [];
    let rest = row.trim(), m;
    const head = /^\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?\]\s*/;
    while ((m = rest.match(head))) { times.push(stamp(m[1], m[2], m[3])); rest = rest.slice(m[0].length); }
    if (!times.length) continue;
    let bg = false, opp = false;
    rest = rest.replace(/^(v\d+|bg|D|F|M):\s*/i, (x) => { if (/^bg/i.test(x)) bg = true; if (/^v2/i.test(x)) opp = true; return /^(v\d|bg)/i.test(x) ? '' : x; });
    let words = null;
    // <mm:ss.xx>word (enhanced) or word[mm:ss.xx] (A2 variant)
    const src = /<\d+:\d+/.test(rest) ? rest : /\[\d+:\d+[.:]\d+\]/.test(rest) ? `<${row.match(/\[([\d:.]+)\]/)[1]}>` + rest.replace(TIME, (x) => `<${x.slice(1, -1)}>`) : null;
    if (src) {
      words = [];
      const marks = [...src.matchAll(WORD)];
      marks.forEach((k, i) => {
        const text = src.slice(k.index + k[0].length, marks[i + 1]?.index ?? src.length);
        const t = stamp(k[1], k[2], k[3]);
        if (text.trim()) words.push({ t, end: marks[i + 1] ? stamp(marks[i + 1][1], marks[i + 1][2], marks[i + 1][3]) : 0, text });
      });
      rest = src.replace(WORD, '');
      if (words.length) hasWords = true; else words = null;
    }
    const text = rest.replace(/\s+/g, ' ').trim();
    for (const t of times) {
      const shift = times.length > 1 && words ? t - times[0] : 0;
      lines.push({ t: Math.max(0, t - offset), end: 0, text, ...(bg && { bg }), ...(opp && { opp }),
        ...(words && { words: words.map((w) => ({ t: Math.max(0, w.t + shift - offset), end: w.end ? Math.max(0, w.end + shift - offset) : 0, text: w.text })) }) });
    }
  }
  lines.sort((a, b) => a.t - b.t);
  // A second line on the same timestamp is a translation.
  const merged = [];
  for (const l of lines) {
    const p = merged.at(-1);
    if (p && p.t === l.t && p.text && l.text && !l.bg && !l.words) { if (l.text !== p.text) p.tr = p.tr ? `${p.tr}\n${l.text}` : l.text; } else merged.push(l);
  }
  merged.forEach((l, i) => l.words?.forEach((w, j) => { if (!w.end) w.end = l.words[j + 1]?.t ?? Math.min(merged[i + 1]?.t ?? w.t + 800, w.t + 1500); }));
  return finish(merged, hasWords ? 'word' : 'line');
}

const entities = (s) => s.replace(/&#x([\da-f]+);/gi, (_, h) => String.fromCodePoint(parseInt(h, 16))).replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(+d))
  .replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&amp;/g, '&');
const strip = (s) => entities(s.replace(/<[^>]*>/g, ''));
function ttmlTime(s) {
  if (!s) return 0;
  if (/^[\d.]+ms$/.test(s)) return Math.round(parseFloat(s));
  if (/^[\d.]+s$/.test(s)) return Math.round(parseFloat(s) * 1000);
  return Math.round(s.split(':').reduce((a, x) => a * 60 + parseFloat(x), 0) * 1000);
}
const attr = (tag, name) => tag.match(new RegExp(`(?:^|\\s)${name}="([^"]*)"`))?.[1];

function parseTtml(raw) {
  const lines = [];
  const agents = [];
  let hasWords = false;
  const spans = (html) => {
    const words = [];
    const re = /<span([^>]*)>([^<]*)<\/span>(\s*)/g;
    let m;
    while ((m = re.exec(html))) {
      if (!attr(m[1], 'begin')) continue;
      words.push({ t: ttmlTime(attr(m[1], 'begin')), end: ttmlTime(attr(m[1], 'end')), text: entities(m[2]) + (m[3] ? ' ' : '') });
    }
    return words;
  };
  for (const p of raw.matchAll(/<p\b([^>]*)>([\s\S]*?)<\/p>/g)) {
    let inner = p[2], tr, bgHtml = '';
    // Translation / romanisation / background spans hold nested spans, so cut them out by depth.
    const cut = (role) => {
      const at = inner.search(new RegExp(`<span[^>]*role="${role}"`));
      if (at < 0) return '';
      const re = /<\/?span\b[^>]*>/g;
      re.lastIndex = at;
      let depth = 0, m;
      while ((m = re.exec(inner))) { if (!m[0].endsWith('/>')) depth += m[0][1] === '/' ? -1 : 1; if (depth === 0) break; }
      const end = m ? m.index + m[0].length : inner.length;
      const piece = inner.slice(at, end);
      inner = inner.slice(0, at) + inner.slice(end);
      return piece;
    };
    tr = strip(cut('x-translation')).trim();
    cut('x-roman');
    bgHtml = cut('x-bg');
    const agent = attr(p[1], 'ttm:agent');
    if (agent && !agents.includes(agent)) agents.push(agent);
    const words = spans(inner);
    if (words.length > 1) hasWords = true;
    const text = (words.length ? words.map((w) => w.text).join('') : strip(inner)).replace(/\s+/g, ' ').trim();
    const t = ttmlTime(attr(p[1], 'begin'));
    const opp = agents.indexOf(agent) === 1;
    if (text) lines.push({ t, end: ttmlTime(attr(p[1], 'end')), text, ...(words.length && { words }), ...(tr && { tr }), ...(opp && { opp }) });
    if (bgHtml) {
      const bw = spans(bgHtml.replace(/^<span[^>]*>/, ''));
      const bt = (bw.length ? bw.map((w) => w.text).join('') : strip(bgHtml)).trim();
      if (bt) lines.push({ t: bw[0]?.t ?? t, end: bw.at(-1)?.end || 0, text: bt, bg: true, ...(bw.length && { words: bw }), ...(opp && { opp }) });
    }
  }
  if (lines.length && lines.every((l) => !l.t && !l.end)) return { type: 'plain', lines: lines.map((l) => ({ text: l.text })) };
  return finish(lines, hasWords ? 'word' : 'line');
}

// LRCLIB "lyricsfile" (YAML with per-word timings)
function parseLyricsfile(raw) {
  const doc = yaml.load(raw, { schema: yaml.CORE_SCHEMA });
  if (!Array.isArray(doc?.lines)) return null;
  let hasWords = false;
  const lines = doc.lines.filter((l) => l && l.start_ms != null).map((l) => {
    const ws = (l.words || []).filter((w) => w.start_ms != null && String(w.text ?? '').trim());
    if (ws.length > 1) hasWords = true;
    const words = ws.map((w, i) => ({ t: w.start_ms, end: w.end_ms ?? ws[i + 1]?.start_ms ?? l.end_ms ?? w.start_ms + 500, text: String(w.text) }));
    // Words may or may not carry their own spaces: rebuild spacing from the line text.
    const text = String(l.text ?? '');
    let at = 0;
    for (const w of words) {
      const bare = w.text.trim(), k = text.indexOf(bare, at);
      if (k >= 0) { at = k + bare.length; w.text = bare + (/\s/.test(text[at] || '') ? ' ' : ''); }
    }
    return { t: l.start_ms, end: l.end_ms || 0, text: text.trim(), ...(words.length && { words }) };
  });
  return finish(lines, hasWords ? 'word' : 'line');
}

// Lyrically (Apple Music) JSON
function parseLyrically(j) {
  if (!Array.isArray(j?.content) || !j.content.length) return null;
  const word = j.type === 'Syllable';
  const lines = [];
  for (const l of j.content) {
    const toks = (l.text || []).map((w) => (typeof w === 'string' ? { text: w } : w));
    const words = toks.map((w) => ({ t: w.timestamp, end: w.endtime, text: w.text + (w.part ? '' : ' ') }));
    const text = words.map((w) => w.text).join('').trim();
    if (text) lines.push({ t: l.timestamp ?? 0, end: l.endtime ?? 0, text, ...(word && { words }), ...(l.oppositeTurn && { opp: true }) });
    const bg = (l.backgroundText || []).map((w) => (typeof w === 'string' ? { text: w } : w));
    if (bg.length) {
      const timed = bg.every((w) => w.timestamp != null);
      const bw = bg.map((w) => ({ t: w.timestamp, end: w.endtime, text: w.text + (w.part ? '' : ' ') }));
      lines.push({ t: timed ? bw[0].t : l.timestamp, end: timed ? bw.at(-1).end : l.endtime, text: bw.map((w) => w.text).join('').trim(), bg: true, ...(timed && word && { words: bw }), ...(l.oppositeTurn && { opp: true }) });
    }
  }
  if (lines.every((l) => !l.t)) return { type: 'plain', lines: lines.map((l) => ({ text: l.text })) };
  return finish(lines, word ? 'word' : 'line');
}

function parseAny(raw) {
  if (!raw || !raw.trim()) return null;
  if (/<tt[\s>]/.test(raw)) return parseTtml(raw);
  if (/^version:/m.test(raw) && /^lines:/m.test(raw)) { try { return parseLyricsfile(raw); } catch { return null; } }
  const timed = parseLrc(raw);
  if (timed) return timed;
  const rows = raw.replace(/^\uFEFF/, '').split(/\r?\n/).filter((x) => !/^\[[a-z#]+:.*\]$/i.test(x.trim())).map((x) => ({ text: x.trim() }));
  while (rows.length && !rows[0].text) rows.shift();
  while (rows.length && !rows.at(-1).text) rows.pop();
  return rows.length ? { type: 'plain', lines: rows } : null;
}

const fmt = (ms, open = '[', close = ']') => {
  const c = Math.max(0, Math.round(ms / 10));
  return `${open}${String(Math.floor(c / 6000)).padStart(2, '0')}:${String(Math.floor(c / 100) % 60).padStart(2, '0')}.${String(c % 100).padStart(2, '0')}${close}`;
};
function toLrc(l) {
  if (l.type === 'plain') return l.lines.map((x) => x.text).join('\n');
  return l.lines.map((x) => {
    const body = x.words ? x.words.map((w) => fmt(w.t, '<', '>') + w.text).join('') + fmt(x.words.at(-1).end, '<', '>') : x.text;
    return fmt(x.t) + (x.bg ? 'bg: ' : '') + body + (x.tr ? `\n${fmt(x.t)}${x.tr}` : '');
  }).join('\n');
}
module.exports = { parseAny, parseLrc, parseTtml, parseLyricsfile, parseLyrically, toLrc };
