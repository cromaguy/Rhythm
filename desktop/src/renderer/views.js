// Pages: home, library, album, artist, playlist, search, stats, equalizer, settings.
import { S, $, $$, e, ms, time, dur, n, art, artUrl, cur, call, liked, set, saveUser, sheet, closeSheet, menu, toast, ask, songList, empty, sum, SHAPES, applyShapes, applyTheme } from './ui.js';
import { openPlayer, drawLyrics, outputSheet, sleepSheet, srcText } from './nowplaying.js';

const RAIL = [['home', 'home', 'Home'], ['library', 'library_music', 'Library'], ['stats', 'auto_graph', 'Stats'], ['search', 'search', 'Search'], ['settings', 'settings', 'Settings']];
export const V = { page: 'home', arg: null, tab: 'songs', filter: 'all', dir: null, q: '', qf: 'all', period: 'week', top: 'songs', back: [], scroll: {} };
const view = $('#view');
const btn = (act, icon, label, cls = '', data = '') => `<button class="btn ${cls}" data-act="${act}" ${data}>${ms(icon)}${label}</button>`;
const ibtn = (act, icon, label, cls = '') => `<button class="btn i ${cls}" data-act="${act}" aria-label="${label}" title="${label}">${ms(icon)}</button>`;
const backBtn = () => ibtn('back', 'arrow_back', 'Back');
const albumCard = (a) => `<button class="card" data-go="album" data-arg="${a.key}">${art(a.art, '', 0, 'album')}<b class="el">${e(a.title)}</b><small class="el">${e(a.artist)}</small></button>`;
const artistCard = (a) => `<button class="card artist" data-go="artist" data-arg="${e(a.name.toLowerCase())}">${art(S.artistArt?.[a.name] || a.art, '', 0, 'artist')}<b class="el">${e(a.name)}</b><small>${n(a.songs.length, 'song')}</small></button>`;
const uniq = (a) => [...new Set(a)];
const recentIds = () => uniq(S.history.map((h) => h[0]).reverse()).filter((id) => S.byId.has(id));
const plays = () => { const m = new Map(); for (const [id, , sec] of S.history) { const x = m.get(id) || { n: 0, s: 0 }; x.n++; x.s += sec; m.set(id, x); } return m; };

export function go(page, arg = null, { replace } = {}) {
  V.scroll[V.page + V.arg] = view.scrollTop;
  if (!replace && (page !== V.page || arg !== V.arg)) { V.back.push([V.page, V.arg]); if (V.back.length > 40) V.back.shift(); }
  if (RAIL.some((r) => r[0] === page)) V.back = page === 'home' ? [] : [['home', null]];
  V.page = page; V.arg = arg; S.sel = new Set();
  render(true); view.scrollTop = 0; view.focus({ preventScroll: true });
}
export function goBack() { const b = V.back.pop() || ['home', null]; V.page = b[0]; V.arg = b[1]; render(true); view.scrollTop = V.scroll[V.page + V.arg] || 0; }

export function render(anim) {
  const wide = ['album', 'artist', 'playlist', 'smart'].includes(V.page);
  const top = wide ? $('.right', view)?.scrollTop : view.scrollTop;
  S.lists = [];
  view.classList.toggle('wide', wide);
  $('#rail').hidden = wide;
  $('#rail').innerHTML = RAIL.map(([p, i, l]) => `<button data-go="${p}" class="${V.page === p || (p === 'settings' && V.page === 'eq') ? 'on' : ''}" ${V.page === p ? 'aria-current="page"' : ''}><span class="pill">${ms(i, V.page === p)}</span>${S.set.navLabels ? l : `<span hidden>${l}</span>`}</button>`).join('');
  view.innerHTML = `<div class="${anim ? 'in' : ''}" style="${wide ? 'height:100%' : ''}">${pages[V.page]()}</div>`;
  after[V.page]?.();
  if (!anim) { if (wide) { const r = $('.right', view); if (r) r.scrollTop = top; } else view.scrollTop = top; }
  drawSel();
}

// ---- pages ----
const sorts = { added: ['Date added', (a, b) => a.added - b.added], title: ['Title', (a, b) => a.title.localeCompare(b.title)], artist: ['Artist', (a, b) => a.artist.localeCompare(b.artist)], album: ['Album', (a, b) => a.album.localeCompare(b.album)], duration: ['Length', (a, b) => a.duration - b.duration], year: ['Year', (a, b) => (a.year || 0) - (b.year || 0)] };
const filters = { all: ['All', () => 1], hires: ['Hi-Res Lossless', (s) => s.quality === 'hires'], cd: ['CD Quality', (s) => s.quality === 'cd'], lossy: ['Lossy', (s) => !s.lossless], surround: ['Surround', (s) => s.channels > 2], mono: ['Mono', (s) => s.channels === 1], short: ['Short (< 3 min)', (s) => s.duration < 180], medium: ['Medium (3–5 min)', (s) => s.duration >= 180 && s.duration <= 300], long: ['Long (> 5 min)', (s) => s.duration > 300] };
const noMusic = () => S.scan ? empty('sync', 'Scanning your music', `${S.scan.done} of ${S.scan.total} files`) : empty('library_music', 'No music yet', 'Add the folder where you keep your songs.', btn('addfolder', 'create_new_folder', 'Add folder', 'p'));
const smart = () => {
  const p = plays(), by = (f) => S.songs.filter(f).map((s) => s.id);
  return [['recent', 'Recently Played', 'history', recentIds().slice(0, 100)], ['most', 'Most Played', 'trending_up', [...p].sort((a, b) => b[1].n - a[1].n).map((x) => x[0]).filter((id) => S.byId.has(id)).slice(0, 100)],
    ['added', 'Recently Added', 'new_releases', S.songs.slice(0, 100).map((s) => s.id)], ['never', 'Never Played', 'explore', by((s) => !p.has(s.id))],
    ['forgotten', 'Forgotten Favorites', 'favorite', S.user.liked.filter((id) => S.byId.has(id) && !S.history.some((h) => h[0] === id && Date.now() - h[1] < 30 * 864e5))]];
};
const detail = ({ title, sub, meta, artId, ids, tools = '', right = '', shape = 'arch', listOpt }) => `<div class="detail"><div class="wash" style="${artId ? `background-image:url(${artUrl(artId)})` : ''}"></div>
  <div class="left"><div class="back">${backBtn()}</div><span class="art" style="--shape-detail:url(#s-${shape})">${artId ? `<img src="${artUrl(artId, 1)}" alt="">` : ms('queue_music')}</span><h1>${e(title)}</h1>${sub || ''}<p class="dim" style="margin-top:6px">${meta}</p>
  <div class="acts">${btn('playlist-play', 'play_arrow', 'Play All', 'p', ids.length ? '' : 'disabled')}${btn('playlist-shuffle', 'shuffle', 'Shuffle', 's', ids.length ? '' : 'disabled')}<button class="btn s wide" data-act="playlist-queue" ${ids.length ? '' : 'disabled'}>${ms('queue_music')}Add to queue</button>${tools}</div></div>
  <div class="right">${right}${ids.length ? songList(ids, listOpt) : empty('music_off', 'No songs here yet', '')}</div></div>`;
const secTotal = (ids) => dur(sum(ids.map((id) => S.byId.get(id)?.duration || 0)));

const pages = {
  home() {
    if (!S.songs.length) return `<div class="top"></div><h1>Rhythm</h1>${noMusic()}`;
    const albums = [...S.albums.values()].sort((a, b) => b.added - a.added), recent = recentIds().slice(0, 9), p = plays();
    if (!S.hero?.every((k) => S.albums.has(k))) S.hero = albums.filter((a) => a.art).sort(() => Math.random() - 0.5).slice(0, 6).map((a) => a.key);
    const taste = new Map(); for (const [id, x] of p) for (const a of S.byId.get(id)?.artists || []) taste.set(a, (taste.get(a) || 0) + x.s);
    const rec = taste.size ? S.songs.map((s) => [s, sum(s.artists.map((a) => taste.get(a) || 0)) / (1 + (p.get(s.id)?.n || 0))]).filter((x) => x[1] > 0).sort((a, b) => b[1] - a[1]).slice(0, 9).map((x) => x[0]) : [];
    const newest = albums.filter((a) => a.year).sort((a, b) => b.year - a.year || b.added - a.added).slice(0, 14);
    const week = S.history.filter((h) => Date.now() - h[1] < 7 * 864e5);
    const tiles = (ids) => { const k = S.lists.push(ids) - 1; return `<div class="recent" data-list="${k}">${ids.map((id, i) => { const s = S.byId.get(id); return `<button data-song="${id}" data-i="${i}">${art(s.art, 'shape-list')}<span class="grow"><b class="el" style="display:block">${e(s.title)}</b><small class="el dim" style="display:block">${e(s.artist)}</small></span></button>`; }).join('')}</div>`; };
    const sec = (t, d, x = '') => `<div class="sec"><div class="grow"><h2>${t}</h2><p>${d}</p></div>${x}</div>`;
    return `<div class="top"></div><h1>Rhythm</h1>
      <div class="hero">${S.hero.map((k, i) => { const a = S.albums.get(k); return `<div class="slide${i ? '' : ' on'}"><img class="bg" src="${artUrl(a.art)}" alt=""><img class="cover" src="${artUrl(a.art, 1)}" alt=""><div class="txt"><h2>${e(a.title)}</h2><p class="el">${e(a.artist)}${a.year ? ` • ${a.year}` : ''}</p><div class="go"><button class="btn c" data-act="playalbum" data-arg="${k}">${ms('play_arrow', 1)}Play</button><button class="btn" style="background:#fff2;color:#fff" data-go="album" data-arg="${k}">Open album</button></div></div></div>`; }).join('')}<div class="dots">${S.hero.map((_, i) => `<button class="${i ? '' : 'on'}" data-act="hero" data-arg="${i}" aria-label="Featured album ${i + 1}"></button>`).join('')}</div></div>
      ${sec('Recently Played', 'Continue your musical journey', recent.length ? `<div class="pair">${btn('list-play', '', 'Play', 'p', 'data-arg="recent"').replace(ms(''), '')}<button class="btn p" data-act="list-shuffle" data-arg="recent" aria-label="Shuffle recent">${ms('shuffle')}</button></div>` : '')}
      ${recent.length ? tiles(recent) : '<p class="dim" style="padding:0 8px">Start listening to see your recently played songs here.</p>'}
      ${sec('Artists', 'Explore your favorite musicians')}<div class="strip">${[...S.artists.values()].sort((a, b) => (taste.get(b.name) || 0) - (taste.get(a.name) || 0) || b.songs.length - a.songs.length).slice(0, 16).map(artistCard).join('')}</div>
      ${sec('New Releases', 'The newest music in your library')}<div class="strip">${newest.map(albumCard).join('')}</div>
      ${sec('Recently Added', 'Your latest additions')}<div class="strip">${albums.slice(0, 14).map(albumCard).join('')}</div>
      ${rec.length ? sec('Recommended For You', 'Based on your listening history') + tiles(rec.map((s) => s.id)) : ''}
      ${sec('Your Rhythm Stats', 'This week')}<button class="set" style="border-radius:28px" data-go="stats">${ms('auto_graph')}<span class="grow"><b>${dur(sum(week.map((h) => h[2])))} listened</b><small>${n(week.length, 'play')} • ${n(new Set(week.map((h) => h[0])).size, 'different song')}</small></span>${ms('chevron_right')}</button>`;
  },
  library() {
    const tabs = [['songs', 'headphones', 'Songs'], ['playlists', 'playlist_play', 'Playlists'], ['albums', 'album', 'Albums'], ['artists', 'artist', 'Artists'], ['explorer', 'folder', 'Explorer'], ['liked', 'favorite', 'Liked']];
    const sorted = (l) => { const c = sorts[S.set.songSort][1]; return [...l].sort((a, b) => (S.set.songSortAsc ? c(a, b) : c(b, a))); };
    const hasSongs = ['songs', 'liked'].includes(V.tab);
    let body, tools = '';
    if (!S.songs.length) body = noMusic();
    else if (hasSongs) {
      const src = V.tab === 'liked' ? S.user.liked.map((id) => S.byId.get(id)).filter(Boolean) : S.songs;
      const chips = Object.entries(filters).filter(([k, f]) => k === 'all' || k === V.filter || src.some(f[1]));
      const l = sorted(src.filter(filters[V.filter][1]));
      V.ids = l.map((s) => s.id);
      tools = `<div class="pair">${ibtn('lib-shuffle', 'shuffle', 'Shuffle all')}<button class="btn" data-act="sort">${ms('sort')}${sorts[S.set.songSort][0]}${ms(S.set.songSortAsc ? 'arrow_upward' : 'arrow_downward')}</button></div>`;
      body = `<div class="chips">${chips.map(([k, f]) => `<button class="chip${V.filter === k ? ' on' : ''}" data-act="filter" data-arg="${k}">${V.filter === k ? ms('check') : ''}${f[0]}</button>`).join('')}</div>${l.length ? songList(V.ids) : empty('favorite', V.tab === 'liked' ? 'No liked songs' : 'Nothing matches', V.tab === 'liked' ? 'Tap the heart in the player to keep a song here.' : 'Try another filter.')}`;
    } else if (V.tab === 'albums') body = `<div class="grid">${[...S.albums.values()].sort((a, b) => a.title.localeCompare(b.title)).map(albumCard).join('')}</div>`;
    else if (V.tab === 'artists') body = `<div class="grid">${[...S.artists.values()].sort((a, b) => a.name.localeCompare(b.name)).map(artistCard).join('')}</div>`;
    else if (V.tab === 'playlists') {
      tools = `<div class="pair">${btn('import', 'upload', 'Import')}${btn('newlist', 'add', 'New playlist', 'p')}</div>`;
      body = `<div class="list">${S.user.playlists.map((p) => `<button class="set" data-go="playlist" data-arg="${p.id}">${ms('queue_music')}<span class="grow"><b class="el">${e(p.name)}</b><small>${n(p.ids.filter((id) => S.byId.has(id)).length, 'song')}</small></span>${ms('chevron_right')}</button>`).join('')}</div><h3>Made for you</h3><div class="list">${smart().map(([k, t, i, ids]) => `<button class="set" data-go="smart" data-arg="${k}">${ms(i)}<span class="grow"><b>${t}</b><small>${n(ids.length, 'song')}</small></span>${ms('chevron_right')}</button>`).join('')}</div>`;
    } else {
      const dir = V.dir, under = (s, d) => s.file.toLowerCase().startsWith(d.toLowerCase().replace(/\\$/, '') + '\\');
      const kids = new Map(), here = [];
      if (!dir) for (const f of S.folders) kids.set(f, S.songs.filter((s) => under(s, f)).length);
      else { const cut = dir.replace(/\\$/, '').length + 1; for (const s of S.songs) if (under(s, dir)) { const rest = s.file.slice(cut), i = rest.indexOf('\\'); if (i < 0) here.push(s); else { const k = s.file.slice(0, cut + i); kids.set(k, (kids.get(k) || 0) + 1); } } }
      here.sort((a, b) => a.file.localeCompare(b.file, undefined, { numeric: true }));
      body = `${dir ? `<div class="top" style="margin-bottom:12px">${ibtn('dirup', 'arrow_upward', 'Up one folder')}<b class="el" style="padding-left:10px">${e(dir)}</b></div>` : ''}<div class="list" style="margin-bottom:14px">${[...kids].sort((a, b) => a[0].localeCompare(b[0])).map(([d, c]) => `<button class="set" data-act="dir" data-arg="${e(d)}">${ms('folder', 1)}<span class="grow"><b class="el">${e(dir ? d.split('\\').pop() : d)}</b><small>${n(c, 'song')}</small></span>${ms('chevron_right')}</button>`).join('')}</div>${here.length ? songList(here.map((s) => s.id)) : ''}`;
    }
    return `<div class="top" style="justify-content:flex-end">${tools}</div><h1>Library</h1><div class="tabs">${tabs.map(([k, i, l]) => `<button class="btn${V.tab === k ? ' on' : ''}" data-act="tab" data-arg="${k}">${ms(i, k === 'liked' || k === 'explorer')}${l}</button>`).join('')}</div>${body}`;
  },
  album() {
    const a = S.albums.get(V.arg); if (!a) return detail({ title: 'Album not found', meta: '', ids: [] });
    const main = [...S.artists.values()].find((r) => r.songs.includes(a.songs[0]));
    V.ids = a.songs.map((s) => s.id);
    return detail({ title: a.title, sub: `<button class="link el" data-go="artist" data-arg="${e(main?.name.toLowerCase())}">${e(a.artist)}</button>`, meta: `${n(a.songs.length, 'track')} • ${time(sum(a.songs.map((s) => s.duration)))}${a.year ? ` • ${a.year}` : ''}`, artId: a.art, ids: V.ids, listOpt: { sub: 'artist' } });
  },
  artist() {
    const a = S.artists.get(V.arg); if (!a) return detail({ title: 'Artist not found', meta: '', ids: [] });
    const albums = [...S.albums.values()].filter((x) => x.songs.some((s) => a.songs.includes(s)));
    const info = V.artistInfo?.name === V.arg ? V.artistInfo : null;
    V.ids = a.songs.map((s) => s.id);
    return detail({ title: a.name, meta: `${n(albums.length, 'album')} • ${n(a.songs.length, 'track')} • ${dur(sum(a.songs.map((s) => s.duration)))}`, artId: info?.art || a.art, ids: V.ids, shape: 'cookie8',
      right: `${info?.bio ? `<div class="bio"><b>About Artist</b>${e(info.bio)}${info.link ? `<button class="link" style="font-size:14px;margin:8px 0 0;display:block" data-act="link" data-arg="${e(info.link)}">Read more on Wikipedia</button>` : ''}</div>` : ''}<div class="sec" style="margin-top:6px"><h2 class="grow">Albums</h2><span class="count">${ms('album')}${albums.length}</span></div><div class="strip">${albums.map(albumCard).join('')}</div><div class="sec"><h2 class="grow">Songs</h2><span class="count">${ms('music_note')}${a.songs.length}</span></div>` });
  },
  playlist() {
    const p = S.user.playlists.find((x) => x.id === V.arg); if (!p) return detail({ title: 'Playlist not found', meta: '', ids: [] });
    V.ids = p.ids.filter((id) => S.byId.has(id));
    return detail({ title: p.name, meta: `${n(V.ids.length, 'song')} • ${secTotal(V.ids)}`, artId: S.byId.get(V.ids[0])?.art, ids: V.ids, shape: 'squircle', listOpt: { playlist: p.id },
      tools: `${btn('rename', 'edit', 'Rename')}${btn('export', 'download', 'Export')}<button class="btn wide d" data-act="dellist">${ms('delete')}Delete playlist</button>` });
  },
  smart() {
    const [, t, , ids] = smart().find((x) => x[0] === V.arg); V.ids = ids;
    return detail({ title: t, meta: `${n(ids.length, 'song')} • ${secTotal(ids)}`, artId: S.byId.get(ids[0])?.art, ids, shape: 'squircle' });
  },
  search() {
    return `<div class="top"></div><h1>Search</h1><label class="search">${ms('search')}<input id="q" placeholder="Songs, albums, artists, playlists" value="${e(V.q)}" aria-label="Search your library"></label><div id="res">${results()}</div>`;
  },
  stats() {
    const day = 864e5, start = new Date(); start.setHours(0, 0, 0, 0);
    const span = { today: 1, week: 7, month: 30, all: 0 }[V.period], from = span ? +start - (span - 1) * day : 0;
    const h = S.history.filter((x) => x[1] >= from), total = sum(h.map((x) => x[2]));
    const prev = span ? sum(S.history.filter((x) => x[1] >= from - span * day && x[1] < from).map((x) => x[2])) : 0;
    const agg = (key) => { const m = new Map(); for (const [id, , s] of h) { const song = S.byId.get(id); if (!song) continue; for (const k of key(song)) { const x = m.get(k) || { s: 0, n: 0, song }; x.s += s; x.n++; m.set(k, x); } } return [...m].sort((a, b) => b[1].s - a[1].s).slice(0, 12); };
    const bucket = V.period === 'today' ? (t) => `${new Date(t).getHours()}:00` : V.period === 'week' ? (t) => new Date(t).toLocaleDateString(undefined, { weekday: 'short' }) : (t) => new Date(t).toLocaleDateString(undefined, V.period === 'month' ? { day: 'numeric', month: 'short' } : { month: 'short', year: '2-digit' });
    const bars = new Map(); for (const x of h) bars.set(bucket(x[1]), (bars.get(bucket(x[1])) || 0) + x[2]);
    const days = uniq(h.map((x) => new Date(x[1]).toDateString())).map((d) => Math.round(new Date(d) / day)).sort((a, b) => a - b);
    let streak = 0, run = 0; days.forEach((d, i) => { run = d - days[i - 1] === 1 ? run + 1 : 1; streak = Math.max(streak, run); });
    let sessions = 0; h.forEach((x, i) => { if (!i || x[1] - x[2] * 1000 - h[i - 1][1] > 30 * 60000) sessions++; });
    const peak = new Map(); for (const x of h) { const d = new Date(x[1]).toLocaleDateString(undefined, { weekday: 'long' }); peak.set(d, (peak.get(d) || 0) + x[2]); }
    const top = agg({ songs: (s) => [s.id], artists: (s) => s.artists, albums: (s) => [s.albumKey], genres: (s) => (s.genre || 'Unknown').split(/\s*[,;/]\s*/) }[V.top]);
    const label = (k, x) => (V.top === 'songs' ? [x.song.title, x.song.artist] : V.top === 'albums' ? [x.song.album, x.song.albumArtist] : [k, '']);
    const chip = (act, on, o) => `<div class="tabs">${o.map(([k, l]) => `<button class="btn${on === k ? ' on' : ''}" data-act="${act}" data-arg="${k}">${l}</button>`).join('')}</div>`;
    const word = { today: 'yesterday', week: 'the previous 7 days', month: 'the previous 30 days' }[V.period];
    return `<div class="top"></div><h1>Rhythm Stats</h1>${chip('period', V.period, [['today', 'Today'], ['week', 'This Week'], ['month', 'This Month'], ['all', 'All Time']])}
      ${h.length ? `<div class="two"><div><div class="big">${dur(total)}</div>${span ? `<p class="dim" style="text-align:center">${dur(Math.abs(total - prev))} ${total >= prev ? 'longer' : 'shorter'} than ${word}</p>` : ''}
        <div class="bars">${[...bars].map(([k, v]) => `<span style="flex:${v}" title="${e(k)}: ${dur(v)}"></span>`).join('')}</div><div class="barlbl">${[...bars].map(([k, v]) => `<span class="el" style="flex:${v}">${e(k)}</span>`).join('')}</div>
        <div class="sec"><h2>Listening Habits</h2></div><div class="list">${[['event_available', 'Active Days', n(days.length, 'day')], ['local_fire_department', 'Longest Streak', n(streak, 'day')], ['history', 'Total Sessions', sessions], ['hourglass_empty', 'Avg Session', dur(total / sessions)], ['trending_up', 'Peak Day', [...peak].sort((a, b) => b[1] - a[1])[0][0]]].map(([i, l, v]) => `<div class="set">${ms(i)}<span class="grow">${l}</span><b>${v}</b></div>`).join('')}</div></div>
      <div>${chip('top', V.top, [['songs', 'Songs'], ['artists', 'Artists'], ['albums', 'Albums'], ['genres', 'Genres']])}<div class="sec" style="margin-top:0"><h2>Top ${V.top[0].toUpperCase() + V.top.slice(1)}</h2></div><div class="list">${top.map(([k, x]) => { const [a, b] = label(k, x); return `<div class="row" style="cursor:default">${art(x.song.art, 'shape-list')}<span class="grow"><b class="el">${e(a)}</b>${b ? `<small class="el">${e(b)}</small>` : ''}</span><span style="text-align:right"><b>${dur(x.s)}</b><small>${n(x.n, 'play')}</small></span></div>`; }).join('')}</div></div></div>` : empty('auto_graph', 'No listening yet', 'Play some music and your stats appear here. Everything stays on this PC.')}`;
  },
  eq() {
    return `<div class="top">${backBtn()}</div><h1>Equalizer</h1><div class="col"><label class="set" style="border-radius:32px;background:var(--primary-container);color:var(--on-primary-container);margin-bottom:22px">${ms('equalizer')}<span class="grow"><b>${S.set.eqOn ? 'Active' : 'Off'}</b><small style="color:inherit">${S.set.eqOn ? 'Shapes the sound, so output is not bit-perfect' : 'Turn on to shape the sound'}</small></span><input type="checkbox" class="sw" data-ch="eqOn" ${S.set.eqOn ? 'checked' : ''}></label>
      <div class="sec" style="margin-top:0"><h2 class="grow">Presets</h2><div class="pair">${btn('autoeq', 'headphones', 'Headphone (AutoEQ)')}${btn('saveeq', 'save', 'Save')}</div></div>
      <div class="chips">${[...Object.keys(EQ), ...S.set.customPresets.map((p) => p.name)].map((k) => `<button class="chip${S.set.eqPreset === k ? ' on' : ''}" data-act="preset" data-arg="${e(k)}">${e(k)}</button>`).join('')}${EQ[S.set.eqPreset] ? '' : `<span class="chip on">${S.set.customPresets.some((p) => p.name === S.set.eqPreset) ? `<button data-act="deleq">Delete this preset</button>` : e(S.set.eqPreset)}</span>`}</div>
      <div class="panel"><canvas id="eqcurve"></canvas>${BANDS.map((b, i) => `<label class="eqrow"><span>${b >= 1000 ? b / 1000 + ' kHz' : b + ' Hz'}</span><input type="range" min="-12" max="12" step="0.1" value="${S.set.eq[i]}" data-band="${i}" style="--v:${((S.set.eq[i] + 12) / 24) * 100}%"><span>${S.set.eq[i].toFixed(1)}</span></label>`).join('')}</div></div>`;
  },
  settings() {
    const s = S.set, sw = (k, i, t, d) => `<label class="set">${ms(i)}<span class="grow"><b>${t}</b><small>${d}</small></span><input type="checkbox" class="sw" data-ch="${k}" ${s[k] ? 'checked' : ''}></label>`;
    const sel = (k, i, t, d, o) => `<label class="set">${ms(i)}<span class="grow"><b>${t}</b><small>${d}</small></span><select data-ch="${k}">${o.map(([v, l]) => `<option value="${v}" ${String(s[k]) === String(v) ? 'selected' : ''}>${l}</option>`).join('')}</select></label>`;
    const link = (act, i, t, d) => `<button class="set" data-act="${act}">${ms(i)}<span class="grow"><b>${t}</b><small>${d}</small></span>${ms('chevron_right')}</button>`;
    const shapes = (k, t) => `<div class="set">${ms('interests')}<span class="grow"><b>${t}</b><span class="shapesel" style="margin-top:8px">${Object.entries(SHAPES).map(([v, [l]]) => `<button class="${s[k] === v ? 'on' : ''}" data-act="shape" data-k="${k}" data-arg="${v}" title="${l}" aria-label="${l}"><span style="clip-path:url(#s-${v})"></span></button>`).join('')}</span></span></div>`;
    const prov = (k, t, d) => `<label class="set">${ms('cloud')}<span class="grow"><b>${t}</b><small>${d}</small></span><input type="checkbox" class="sw" data-prov="${k}" ${s.lyricsProviders[k] ? 'checked' : ''}></label>`;
    return `<div class="top"></div><h1>Settings</h1><div class="col"><h3>Look & Feel</h3><div class="list">${sel('theme', 'dark_mode', 'Theme', 'Light, dark, or follow Windows', [['dark', 'Dark'], ['light', 'Light'], ['system', 'System']])}${sw('amoled', 'contrast', 'AMOLED black', 'Pure black background in dark theme')}
      <div class="set">${ms('palette')}<span class="grow"><b>Accent color</b><small>Follow the album art, or keep one color</small><span class="seeds" style="margin-top:10px"><button class="chip${s.colorSource === 'art' ? ' on' : ''}" style="width:auto;border-radius:19px" data-act="seed" data-arg="art">Album art</button>${['6750a4', 'ff6b35', '1e88e5', '2e7d32', 'e91e63', '757575', '7c4dff', '006064', 'ff6f00', 'b71c1c', '00897b'].map((c) => `<button class="${s.colorSource === c ? 'on' : ''}" style="background-color:#${c}" data-act="seed" data-arg="${c}" aria-label="Color #${c}"></button>`).join('')}</span></span></div>
      ${shapes('artShape', 'Player artwork shape')}${shapes('listShape', 'List artwork shape')}${sel('progress', 'waves', 'Progress bar', 'Style of the seek bar', [['wavy', 'Wavy'], ['flat', 'Flat']])}${sw('navLabels', 'label', 'Navigation labels', 'Show names under the navigation icons')}</div>
      <h3>Audio & Playback</h3><div class="list">${sw('exclusive', 'high_quality', 'Exclusive mode (bit-perfect)', 'Best with an external DAC or wired headphones. Bypasses the Windows mixer and your PC\'s speaker tuning, and silences other apps.')}${link('output', 'speaker', 'Audio output', 'Choose a device and see the live signal path')}${sw('gapless', 'link', 'Gapless playback', 'No silence between songs of the same format')}${link('eq', 'equalizer', 'Equalizer', '10 bands, presets and AutoEQ headphone profiles')}${sel('replayGain', 'volume_down', 'ReplayGain', 'Even out loudness using tags in your files', [['off', 'Off'], ['track', 'Track'], ['album', 'Album']])}${sw('mono', 'hearing', 'Mono audio', 'Same sound in both ears')}${link('sleep', 'bedtime', 'Sleep timer', 'Stop the music after a while')}</div>
      <h3>Lyrics</h3><div class="list">${sel('lyricsPreference', 'lyrics', 'Look first in', 'Rhythm goes online only if this finds nothing', [['embedded', 'Song file'], ['local', '.lrc files'], ['online', 'Online']])}${sw('preferWord', 'text_fields', 'Prefer word by word', 'Look online for word-by-word lyrics even when the song has simpler ones')}${prov('lrclib', 'LRCLIB', 'Community lyrics: word, line and plain')}${prov('lyrically', 'Lyrically', 'Word-by-word lyrics from Apple Music')}${prov('betterlyrics', 'Better Lyrics', 'Word-by-word lyrics, popular songs only')}
      <label class="set">${ms('format_size')}<span class="grow"><b>Text size</b><small id="lsz">${s.lyricsSize}%</small></span><input type="range" min="60" max="160" step="5" value="${s.lyricsSize}" style="width:260px;--v:${s.lyricsSize - 60}%" data-size></label>${sel('lyricsAlign', 'format_align_center', 'Alignment', 'Position of lyric lines', [['left', 'Left'], ['center', 'Center'], ['right', 'Right']])}${sw('lyricsBold', 'format_bold', 'Bold active line', 'Make the current line heavier')}${sw('showTranslation', 'translate', 'Show translation', 'When the lyrics include one')}</div>
      <h3>Library & Media</h3><div class="list">${S.folders.map((f) => `<div class="set">${ms('folder', 1)}<span class="grow"><b class="el">${e(f)}</b><small>${n(S.songs.filter((x) => x.file.startsWith(f)).length, 'song')}</small></span>${`<button class="btn" data-act="rmfolder" data-arg="${e(f)}">Remove</button>`}</div>`).join('')}${link('addfolder', 'create_new_folder', 'Add folder', 'Subfolders are included')}${link('rescan', 'sync', 'Rescan library', S.scan ? `${S.scan.done} of ${S.scan.total}` : `${n(S.songs.length, 'song')} found`)}${sw('onlineArtists', 'person', 'Artist photos and bios', 'Fetched from Deezer and Wikipedia')}</div>
      <h3>About</h3><div class="list"><div class="set">${ms('info')}<span class="grow"><b>Rhythm for Windows ${e(S.version)}</b><small>An unofficial desktop version of Rhythm by Anjishnu Nandi and Team ChromaHub. GPL-3.0.</small></span><button class="btn" data-act="link" data-arg="https://github.com/cromaguy/Rhythm">Original app</button></div></div></div>`;
  },
};
const results = () => {
  const q = V.q.trim().toLowerCase();
  if (!q) {
    const g = new Map(); for (const s of S.songs) for (const x of (s.genre || '').split(/\s*[,;/]\s*/).filter(Boolean)) g.set(x, (g.get(x) || 0) + 1);
    return g.size ? `<div class="sec"><h2>Browse by Genre</h2></div><div class="genres">${[...g].sort((a, b) => b[1] - a[1]).map(([k, c]) => `<button data-act="genre" data-arg="${e(k)}">${ms('music_note', 1)}<b class="el">${e(k)}</b><small>${n(c, 'song')}</small></button>`).join('')}</div>` : '';
  }
  const has = (...x) => q.split(/\s+/).every((w) => x.join(' ').toLowerCase().includes(w));
  const songs = S.songs.filter((s) => has(s.title, s.artist, s.album, s.genre)), albums = [...S.albums.values()].filter((a) => has(a.title, a.artist)), artists = [...S.artists.values()].filter((a) => has(a.name)), pl = S.user.playlists.filter((p) => has(p.name));
  const on = (k) => V.qf === 'all' || V.qf === k;
  return `<div class="chips">${[['all', 'All'], ['songs', 'Songs'], ['albums', 'Albums'], ['artists', 'Artists'], ['playlists', 'Playlists']].map(([k, l]) => `<button class="chip${V.qf === k ? ' on' : ''}" data-act="qf" data-arg="${k}">${l}</button>`).join('')}</div>
    ${on('artists') && artists.length ? `<div class="sec"><h2>Artists</h2></div><div class="strip">${artists.slice(0, 30).map(artistCard).join('')}</div>` : ''}${on('albums') && albums.length ? `<div class="sec"><h2>Albums</h2></div><div class="strip">${albums.slice(0, 30).map(albumCard).join('')}</div>` : ''}
    ${on('playlists') && pl.length ? `<div class="sec"><h2>Playlists</h2></div><div class="list">${pl.map((p) => `<button class="set" data-go="playlist" data-arg="${p.id}">${ms('queue_music')}<b class="grow">${e(p.name)}</b></button>`).join('')}</div>` : ''}${on('songs') && songs.length ? `<div class="sec"><h2 class="grow">Songs</h2><span class="count">${songs.length}</span></div>${songList(songs.slice(0, 200).map((s) => s.id))}` : ''}
    ${songs.length + albums.length + artists.length + pl.length ? '' : empty('search_off', 'Nothing found', 'Check the spelling, or try fewer words.')}`;
};

// ---- after render ----
let heroT;
const showHero = (i) => { $$('.hero .slide').forEach((x, k) => x.classList.toggle('on', k === i)); $$('.hero .dots button').forEach((x, k) => x.classList.toggle('on', k === i)); };
const after = {
  home() { clearInterval(heroT); heroT = setInterval(() => { const s = $$('.hero .slide'); if (s.length < 2 || document.hidden || $('.hero:hover')) return; showHero((s.findIndex((x) => x.classList.contains('on')) + 1) % s.length); }, 6500); },
  search() { const q = $('#q'); q.focus(); q.setSelectionRange(q.value.length, q.value.length); q.oninput = () => { V.q = q.value; S.lists = []; $('#res').innerHTML = results(); }; },
  async artist() {
    const arg = V.arg, a = S.artists.get(arg);
    if (!a || V.artistInfo?.name === arg) return;
    const r = await call('artist', a.name).catch(() => null);
    V.artistInfo = { ...r, name: arg };
    if (r?.art) (S.artistArt ??= {})[a.name] = r.art;
    if (V.page === 'artist' && V.arg === arg && (r?.art || r?.bio)) render();
  },
  eq: drawEq,
};
const BANDS = [31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000];
const EQ = { Flat: [0, 0, 0, 0, 0, 0, 0, 0, 0, 0], Rock: [4.5, 3.8, 2.5, 0.5, -1.5, -0.8, 2.2, 3.5, 5.5, 4], Pop: [-1.5, 0.5, 2.8, 4.2, 3.5, 2, 0.5, 1.5, 2.5, 1], Jazz: [3.5, 2.8, 1.5, 0.5, -1.5, -0.5, 1.8, 2.5, 4, 3], Classical: [3, 1.5, -0.5, -1.5, -2, -1.5, 0.5, 2.5, 3.5, 2.5], Electronic: [5.5, 4.8, 3.5, 1.5, 0.5, 0, 2.5, 4.5, 5, 4.5], 'Hip Hop': [6.5, 5.5, 3.5, 1.5, -0.5, -0.8, 1.8, 3.5, 4.5, 3.5], Vocal: [-1, 0.5, 1.5, 2.8, 4.5, 5, 4, 2.5, 1.5, 0.5], 'Bass Boost': [6, 5, 3.5, 1.5, 0, 0, 0, 0, 0, 0], 'Treble Boost': [0, 0, 0, 0, 0, 0.5, 1.5, 3, 5, 6], 'V-Shape': [5.5, 4, 1.5, -1, -2.5, -2.5, -0.5, 2, 4.5, 5.5], Harman: [3.5, 2, 0.5, -1, 0, 0.5, 1.5, 2, 2.5, 1] };
function drawEq() {
  const c = $('#eqcurve'); if (!c) return;
  const w = c.clientWidth, h = c.clientHeight, d = devicePixelRatio, g = c.getContext('2d'), css = getComputedStyle(document.documentElement);
  c.width = w * d; c.height = h * d; g.scale(d, d);
  const pt = S.set.eq.map((v, i) => [30 + (i * (w - 60)) / 9, h / 2 - (v / 12) * (h / 2 - 16)]);
  g.strokeStyle = css.getPropertyValue('--outline-variant'); g.setLineDash([5, 5]); g.beginPath(); g.moveTo(14, h / 2); g.lineTo(w - 14, h / 2); g.stroke(); g.setLineDash([]);
  g.strokeStyle = g.fillStyle = css.getPropertyValue(S.set.eqOn ? '--primary' : '--outline'); g.lineWidth = 3; g.beginPath(); g.moveTo(...pt[0]);
  for (let i = 1; i < 10; i++) { const m = (pt[i - 1][0] + pt[i][0]) / 2; g.bezierCurveTo(m, pt[i - 1][1], m, pt[i][1], ...pt[i]); }
  g.stroke(); for (const p of pt) { g.beginPath(); g.arc(...p, 5, 0, 7); g.fill(); }
}
async function autoEq() {
  const { profiles } = await (await fetch('assets/autoeq_profiles.json')).json();
  const list = (q) => profiles.filter((p) => q.toLowerCase().split(/\s+/).every((w) => p.name.toLowerCase().includes(w))).slice(0, 60);
  const draw = (q) => { const l = list(q); return l.map((p) => `<button class="opt" data-s="pick" data-k="${profiles.indexOf(p)}"><b>${e(p.name)}</b><small>${e(p.type)}</small></button>`).join('') || '<p class="dim" style="padding:20px">No profile with that name.</p>'; };
  const el = sheet('Headphone profile', `<label class="search">${ms('search')}<input autofocus data-si="q" placeholder="Search ${profiles.length} headphones" aria-label="Search headphones"></label><div id="aq">${draw('')}</div>`, { on: { q: (t) => { $('#aq', el).innerHTML = draw(t.value); }, pick: async (t) => { const p = profiles[t.dataset.k]; await set({ eq: p.bands.map((b) => Math.max(-12, Math.min(12, b))), eqPreset: p.name, eqOn: true }); closeSheet(); render(); toast(`Tuned for ${p.name}`); } } });
}

// ---- song actions ----
export function toggleLike(ids) { const on = !ids.every(liked); S.user.liked = on ? uniq([...ids, ...S.user.liked]) : S.user.liked.filter((x) => !ids.includes(x)); saveUser(); document.dispatchEvent(new Event('player')); if (V.page === 'library' && V.tab === 'liked') render(); toast(on ? 'Added to Liked' : 'Removed from Liked'); }
const newId = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
export function addToPlaylist(ids) {
  sheet('Add to playlist', `<button class="btn p" style="width:100%;margin-bottom:14px" data-s="new">${ms('add')}New playlist</button><div class="list">${S.user.playlists.map((p) => `<button class="set" data-s="pl" data-id="${p.id}">${ms('queue_music')}<span class="grow"><b class="el">${e(p.name)}</b><small>${n(p.ids.length, 'song')}</small></span></button>`).join('')}</div>`, { on: {
    new: async () => { const name = await ask('New playlist', { ok: 'Create' }); if (name) { S.user.playlists.unshift({ id: newId(), name, ids }); saveUser(); toast(`Added to ${name}`); if (V.tab === 'playlists') render(); } },
    pl: (t) => { const p = S.user.playlists.find((x) => x.id === t.dataset.id), fresh = ids.filter((i) => !p.ids.includes(i)); p.ids.push(...fresh); saveUser(); closeSheet(); toast(fresh.length ? `Added ${n(fresh.length, 'song')} to ${p.name}` : `Already in ${p.name}`); if (V.page === 'playlist') render(); } } });
}
export function songMenu(ids, x, y, extra = [], pl) {
  const s = S.byId.get(ids[0]), one = ids.length === 1, leave = (p, a) => { openPlayer(false); go(p, a); };
  menu(x, y, [...extra, { icon: 'playlist_play', label: 'Play next', run: () => { call('add', ids, true); toast('Playing next'); } }, { icon: 'queue_music', label: 'Add to queue', run: () => { call('add', ids); toast('Added to queue'); } }, { icon: 'playlist_add', label: 'Add to playlist', run: () => addToPlaylist(ids) },
    { icon: 'favorite', fill: ids.every(liked), label: ids.every(liked) ? 'Remove from Liked' : 'Like', run: () => toggleLike(ids) },
    one && { icon: 'album', label: 'Go to album', run: () => leave('album', s.albumKey) }, one && { icon: 'artist', label: 'Go to artist', run: () => leave('artist', s.artists[0]?.toLowerCase()) }, one && { icon: 'info', label: 'Song info', run: () => infoSheet(s) }, one && { icon: 'folder_open', label: 'Show in folder', run: () => call('showFile', s.id) },
    pl && { icon: 'playlist_remove', label: 'Remove from playlist', run: () => { const p = S.user.playlists.find((q) => q.id === pl); p.ids = p.ids.filter((i) => !ids.includes(i)); saveUser(); render(); } }]);
}
function infoSheet(s) {
  const p = plays().get(s.id), cell = (l, v, w) => (v ? `<div class="${w ? 'w2' : ''}"><small>${l}</small>${e(v)}</div>` : '');
  sheet(s.title, `<div class="info">${cell('Duration', time(s.duration))}${cell('Year', s.year)}${cell('Track', s.track)}${cell('Disc', s.disc)}${cell('Artist', s.artist, 1)}${cell('Album', s.album, 1)}${cell('Genre', s.genre, 1)}${cell('Composer', s.composer, 1)}</div><h3>Rhythm Stats</h3><div class="info">${cell('Play count', String(p?.n || 0))}${cell('Total played', time(p?.s || 0))}</div><h3>File info</h3><div class="info">${cell('Quality', srcText(s), 1)}${cell('Bitrate', `${Math.round(s.bitrate / 1000)} kbps`)}${cell('Size', `${(s.size / 1048576).toFixed(1)} MB`)}${cell('Channels', s.channels)}${cell('Lossless', s.lossless ? 'Yes' : 'No')}${cell('Location', s.file, 1)}</div>`);
}

// ---- multi-select (Ctrl/Shift + click) ----
S.sel = new Set(); let lastSel;
const drawSel = () => { const b = $('#selbar'); b.hidden = !S.sel.size; $$('.row[data-song]', view).forEach((r) => r.classList.toggle('sel', S.sel.has(r.dataset.song))); if (S.sel.size) b.innerHTML = `<b style="padding-right:10px">${S.sel.size} selected</b>${ibtn('sel-play', 'play_arrow', 'Play', 'p')}${ibtn('sel-queue', 'queue_music', 'Add to queue')}${ibtn('sel-list', 'playlist_add', 'Add to playlist')}${ibtn('sel-like', 'favorite', 'Like')}${ibtn('sel-clear', 'close', 'Clear selection')}`; };
export const clearSel = () => { if (!S.sel.size) return false; S.sel.clear(); drawSel(); return true; };

const acts = {
  back: goBack, hero: (a) => showHero(+a), playalbum: (a) => call('play', S.albums.get(a).songs.map((s) => s.id), 0, false),
  'list-play': () => call('play', recentIds().slice(0, 100), 0, false), 'list-shuffle': () => call('play', recentIds().slice(0, 100), 0, true),
  'playlist-play': () => call('play', V.ids, 0, false), 'playlist-shuffle': () => call('play', V.ids, 0, true), 'playlist-queue': () => { call('add', V.ids); toast(`Added ${n(V.ids.length, 'song')} to queue`); },
  'lib-shuffle': () => call('play', V.ids, 0, true), tab: (a) => { V.tab = a; V.filter = 'all'; V.dir = null; render(true); }, filter: (a) => { V.filter = a; render(); }, dir: (a) => { V.dir = a; render(true); },
  dirup: () => { const roots = S.folders.map((f) => f.toLowerCase()); V.dir = roots.includes(V.dir.toLowerCase()) ? null : V.dir.slice(0, V.dir.lastIndexOf('\\')); render(true); },
  sort: (_, b) => { const r = b.getBoundingClientRect(); menu(r.left, r.bottom + 6, Object.entries(sorts).map(([k, [l]]) => ({ icon: S.set.songSort === k ? (S.set.songSortAsc ? 'arrow_upward' : 'arrow_downward') : 'sort', label: l, run: () => { set(S.set.songSort === k ? { songSortAsc: !S.set.songSortAsc } : { songSort: k, songSortAsc: k !== 'added' }); render(); } }))); },
  newlist: async () => { const name = await ask('New playlist', { ok: 'Create' }); if (name) { const p = { id: newId(), name, ids: [] }; S.user.playlists.unshift(p); saveUser(); go('playlist', p.id); } },
  import: async () => { const r = await call('importPlaylist'); if (r) { S.user.playlists.unshift({ id: newId(), name: r.name, ids: r.ids }); saveUser(); render(); toast(`Imported ${n(r.ids.length, 'song')}${r.missing ? `; ${r.missing} not in your library` : ''}`); } },
  export: async () => { const p = S.user.playlists.find((x) => x.id === V.arg); if (await call('exportPlaylist', p.name, p.ids)) toast('Playlist exported'); },
  rename: async () => { const p = S.user.playlists.find((x) => x.id === V.arg), name = await ask('Rename playlist', { value: p.name }); if (name) { p.name = name; saveUser(); render(); } },
  dellist: async () => { const p = S.user.playlists.find((x) => x.id === V.arg); if (await ask(`Delete "${p.name}"?`, { text: 'The playlist is removed for good. Your music files stay where they are.', ok: 'Delete playlist' })) { S.user.playlists = S.user.playlists.filter((x) => x !== p); saveUser(); goBack(); } },
  genre: (a) => { V.q = a; V.qf = 'songs'; render(); }, qf: (a) => { V.qf = a; S.lists = []; $('#res').innerHTML = results(); }, period: (a) => { V.period = a; render(); }, top: (a) => { V.top = a; render(); },
  seed: async (a) => { await set({ colorSource: a }); await applyTheme(); render(); }, shape: async (a, b) => { await set({ [b.dataset.k]: a }); applyShapes(); render(); },
  preset: (a) => { set({ eq: [...(EQ[a] || S.set.customPresets.find((p) => p.name === a).bands)], eqPreset: a, eqOn: a === 'Flat' ? S.set.eqOn : true }); render(); }, autoeq: autoEq,
  saveeq: async () => { const name = await ask('Save preset'); if (!name) return; if (EQ[name]) return toast('That name belongs to a built-in preset.'); await set({ customPresets: [...S.set.customPresets.filter((p) => p.name !== name), { name, bands: [...S.set.eq] }], eqPreset: name }); render(); },
  deleq: async () => { await set({ customPresets: S.set.customPresets.filter((p) => p.name !== S.set.eqPreset), eqPreset: 'Custom' }); render(); },
  output: outputSheet, eq: () => go('eq'), sleep: sleepSheet, link: (a) => call('openLink', a), addfolder: async () => { S.folders = await call('addFolder'); render(); }, rmfolder: async (a) => { S.folders = await call('removeFolder', a); render(); },
  rescan: async () => { const r = await call('scan'); toast(`${n(r.count, 'song')} in your library${r.errors.length ? `; ${r.errors.length} couldn't be read` : ''}`); },
  'sel-play': () => { call('play', [...S.sel], 0, false); clearSel(); }, 'sel-queue': () => { call('add', [...S.sel]); toast(`Added ${n(S.sel.size, 'song')} to queue`); clearSel(); }, 'sel-list': () => { addToPlaylist([...S.sel]); clearSel(); }, 'sel-like': () => { toggleLike([...S.sel]); clearSel(); }, 'sel-clear': () => clearSel(),
  toggle: () => call('toggle'), next: () => call('next'), prev: () => call('prev'),
};
export function initViews() {
  document.addEventListener('click', (ev) => {
    const t = ev.target, a = t.closest('[data-act]');
    if (a) return acts[a.dataset.act]?.(a.dataset.arg, a);
    const g = t.closest('[data-go]'); if (g) return go(g.dataset.go, g.dataset.arg ?? null);
    const r = t.closest('[data-song]'); if (!r) return;
    const box = r.closest('[data-list]'), ids = S.lists[box.dataset.list], id = r.dataset.song, i = +r.dataset.i;
    if (t.closest('[data-more]')) { const q = t.closest('[data-more]').getBoundingClientRect(); return songMenu([id], q.right - 226, q.bottom + 4, [], box.dataset.pl); }
    if (r.classList.contains('row') && (ev.ctrlKey || ev.shiftKey)) {
      if (ev.shiftKey && lastSel?.ids === ids) for (let k = Math.min(i, lastSel.i); k <= Math.max(i, lastSel.i); k++) S.sel.add(ids[k]); else S.sel.has(id) ? S.sel.delete(id) : S.sel.add(id);
      lastSel = { ids, i }; return drawSel();
    }
    if (id === cur()?.id) return openPlayer();
    call('play', ids, i);
  });
  document.addEventListener('contextmenu', (ev) => { const r = ev.target.closest('.row[data-song]'); if (r) { ev.preventDefault(); const id = r.dataset.song; songMenu(S.sel.has(id) ? [...S.sel] : [id], ev.clientX, ev.clientY, [], r.closest('[data-pl]')?.dataset.pl); } });
  document.addEventListener('keydown', (ev) => { if (ev.key === 'Enter' && ev.target.matches('[role=button][tabindex]')) ev.target.click(); });
  view.addEventListener('change', async (ev) => {
    const t = ev.target, k = t.dataset.ch;
    if (t.dataset.prov) return set({ lyricsProviders: { ...S.set.lyricsProviders, [t.dataset.prov]: t.checked } });
    if (!k) return;
    await set({ [k]: t.type === 'checkbox' ? t.checked : t.value });
    if (['theme', 'amoled'].includes(k)) applyTheme(); if (['navLabels', 'eqOn'].includes(k)) render(); if (/^(lyrics|show)/.test(k)) drawLyrics();
  });
  let eqT;
  view.addEventListener('input', (ev) => {
    const t = ev.target;
    if (t.dataset.band) { S.set.eq[t.dataset.band] = +t.value; S.set.eqPreset = 'Custom'; t.style.setProperty('--v', ((+t.value + 12) / 24) * 100 + '%'); t.nextElementSibling.textContent = (+t.value).toFixed(1); drawEq(); clearTimeout(eqT); eqT = setTimeout(() => set({ eq: S.set.eq, eqPreset: 'Custom' }), 90); }
    if ('size' in t.dataset) { t.style.setProperty('--v', t.value - 60 + '%'); $('#lsz').textContent = t.value + '%'; set({ lyricsSize: +t.value }); drawLyrics(); }
  });
}
