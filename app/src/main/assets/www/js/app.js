(function () {
  const $ = s => document.querySelector(s);
  const view = $('#view');
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const icon = d => `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${d}"/></svg>`;
  const ICONS = {
    home: 'M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10',
    explore: 'M12 3l2.5 6.5L21 12l-6.5 2.5L12 21l-2.5-6.5L3 12l6.5-2.5z',
    add: 'M4 6h12M4 12h8M4 18h8M18 13v8M14 17h8',
    subs: 'M4 8h16v12H4zM7 4h10M10.5 11.5l4.5 2.5-4.5 2.5z',
    library: 'M6 3h12v18l-6-4-6 4z',
    prefs: 'M4 7h10M18 7h2M4 17h2M10 17h10M16 5v4M8 15v4',
    search: 'M11 4a7 7 0 100 14 7 7 0 000-14zM20 20l-4-4',
    clock: 'M12 3a9 9 0 100 18 9 9 0 000-18zM12 7v5l3 2',
    like: 'M7 11v9H3v-9zM7 11l4-8c2 0 3 1 2.5 3L13 9h6c1.5 0 2.3 1.2 2 2.5L19.5 18c-.4 1.3-1.3 2-2.5 2H7',
    share: 'M14 5l7 7-7 7v-4c-6 0-9 2-11 5 0-7 4-11 11-11z'
  };
  const compact = new Intl.NumberFormat('en-IN', { notation: 'compact', maximumFractionDigits: 1 });
  const clock = s => { const h = Math.floor(s / 3600), m = Math.floor(s / 60) % 60, x = String(s % 60).padStart(2, '0'); return h ? `${h}:${String(m).padStart(2, '0')}:${x}` : `${m}:${x}`; };
  function ago(date) {
    const days = Math.floor((Date.now() - new Date(date)) / 864e5);
    if (Number.isNaN(days)) return '';
    if (days < 1) return 'today';
    const [n, unit] = days < 30 ? [days, 'day'] : days < 365 ? [Math.floor(days / 30), 'month'] : [Math.floor(days / 365), 'year'];
    return `${n} ${unit}${n > 1 ? 's' : ''} ago`;
  }

  const seen = new Map();            // videos on screen, for the save buttons
  // Statistics are not saved: YouTube's developer policy limits how long they may be stored.
  const keep = v => { const { description, views, ...rest } = v; return rest; };
  const visible = ShortsZero.filter;   // saved lists; API lists arrive already filtered
  const allowed = new Set();           // videos opened from a link the person shared or pasted
  const shortLinks = new Set();        // those that arrived as /shorts/ links: playable, never saved to history

  const picture = v => v.thumb
    ? `<img src="${esc(v.thumb)}" alt="" loading="lazy">`
    : Art.draw(v);
  const avatar = (name, hue, src) => src
    ? `<img class="avatar" src="${esc(src)}" alt="">`
    : `<span class="avatar" style="--h:${+hue || 0}" aria-hidden="true">${esc([...String(name || '?')][0].toUpperCase())}</span>`;

  function card(v) {
    if (ShortsZero.isShort(v)) return '';       // no surface can draw one
    seen.set(v.id, v);
    const stats = [v.views ? compact.format(v.views) + ' views' : '', v.published ? ago(v.published) : ''].filter(Boolean).join(' · ');
    const pos = Store.position(v.id);
    const bar = pos ? `<span class="seen" style="width:${Math.min(100, pos.at / pos.of * 100)}%"></span>` : '';
    return `<article class="card">
      <a class="thumb" href="#watch-${esc(v.id)}" aria-label="Play ${esc(v.title)}">${picture(v)}${v.live ? '<span class="dur">LIVE</span>' : v.seconds ? `<span class="dur">${clock(v.seconds)}</span>` : ''}${bar}</a>
      <div class="meta">${v.channelId ? `<a href="#channel-${esc(v.channelId)}" aria-label="${esc(v.channel)}">${avatar(v.channel, v.hue)}</a>` : ''}
        <div><a class="title" href="#watch-${esc(v.id)}">${esc(v.title)}</a><div class="sub">${esc(v.channel)}</div><div class="sub">${stats}</div></div>
        <button class="later" data-act="later" data-id="${esc(v.id)}" aria-pressed="${Store.has('later', v.id)}" aria-label="Watch later">${icon(ICONS.clock)}</button>
      </div></article>`;
  }
  const grid = list => `<div class="grid">${list.map(card).join('')}</div>`;
  const stack = list => `<div class="list">${list.map(card).join('')}</div>`;
  const empty = text => `<p class="empty">${text}</p>`;
  const loading = () => `<div class="loading" role="status"><span>Loading…</span><div class="grid" aria-hidden="true">${'<div class="skeleton"><i></i><i></i><i></i></div>'.repeat(6)}</div></div>`;
  const heading = text => `<h1 class="page-title">${text}</h1>`;
  const demoNote = () => Api.live() ? '' : window.PREVIEW ? '<p class="note">Preview with made-up sample videos. Real videos play in the Android app.</p>' : `<p class="note">Demo mode with sample videos. <a href="#prefs">Add a free API key</a> for real ones, or paste a video link in the search bar.</p>`;

  /* ---------- routing ---------- */
  let token = 0, timer = null, player = null, demo = null, query = '', shown = '';
  const route = () => {
    let raw = location.hash.slice(1) || 'home';
    const cut = raw.indexOf('-');
    return cut < 0 ? [raw, ''] : [raw.slice(0, cut), raw.slice(cut + 1)];
  };
  function go(hash) { if (location.hash === '#' + hash) render(); else location.hash = hash; }

  function nav(page) {
    const items = [['home', 'Home'], ['explore', 'Explore'], ['subs', 'Subscriptions'], ['library', 'Library'], ['prefs', 'Settings']];
    $('#nav').innerHTML = items.map(([id, label]) => `<a href="#${id}"${id === page ? ' aria-current="page"' : ''}>${icon(ICONS[id])}<span>${label}</span></a>`).join('');
  }

  function redirect(hash) { history.replaceState(null, '', '#' + hash); return render(); }
  function stopPlayer() { clearInterval(timer); timer = null; player = null; demo = null; }

  /* Nothing is fetched or saved from YouTube until the privacy notice is accepted. */
  const NOTICE = 1;
  const agreed = () => window.PREVIEW || Store.get('accepted') >= NOTICE;
  const privacyText = () => `<div class="box legal"><h1>Privacy notice</h1>
    <p><b>On this device.</b> Your history, searches, saved videos, playlists, followed channels, learned preferences, settings and API key are stored only in this app. They are not encrypted. The app has no accounts, analytics or advertising of its own, and its maker receives none of this.</p>
    <p><b>Sent to Google.</b> Searches and requests for videos go to the YouTube Data API with your API key. Videos play in YouTube’s player, which may collect data and show ads. Thumbnails load from Google’s servers.</p>
    <p><b>Keeping and deleting.</b> Saved video details older than 30 days are refreshed or deleted when the app opens. Use Settings to clear history, turn on Incognito or erase everything. Uninstalling the app removes its data.</p>
    <p>This app uses YouTube API Services. By using it you agree to the <a href="https://www.youtube.com/t/terms">YouTube Terms of Service</a>. See also the <a href="https://policies.google.com/privacy">Google Privacy Policy</a>.</p></div>`;

  async function render() {
    const mine = ++token;
    let [page, arg] = route();
    // Shorts navigation is blocked: a Short's ID becomes a normal watch page, the feed becomes Home.
    if (page === 'shorts') return redirect(/^[A-Za-z0-9_-]{11}$/.test(arg) ? 'openshort-' + arg : 'home');
    // "open-ID" marks a link the person chose to open.
    if (page === 'open' || page === 'openshort') {
      allowed.add(arg);
      if (page === 'openshort') shortLinks.add(arg);
      return redirect('watch-' + arg);
    }
    stopPlayer(); seen.clear();
    if (!agreed()) page = 'privacy';       // the address is kept, so a shared link opens after agreeing
    nav(page === 'playlist' ? 'library' : page === 'privacy' ? 'prefs' : page);
    $('#nav').hidden = $('#searchForm').hidden = !agreed();
    // The entrance plays when the screen changes, not when a control redraws the same screen.
    const screen = page + '/' + arg;
    view.classList.toggle('enter', screen !== shown);
    shown = screen;
    view.innerHTML = loading();
    window.scrollTo(0, 0);
    try {
      const paint = await (pages[page] || pages.home)(arg);
      if (mine !== token || !paint) return;      // a newer page took over
      paint();
    } catch (err) {
      if (mine !== token) return;
      view.innerHTML = `<div class="empty"><p>${esc(err.message)}</p><button class="btn primary" data-act="retry">Try again</button> <a class="btn" href="#prefs">Open settings</a></div>`;
    }
  }

  function more(next, load, draw) {
    if (!next) return;
    const b = document.createElement('button');
    b.className = 'btn'; b.textContent = 'Load more'; b.style.marginTop = '22px';
    b.onclick = async () => {
      b.disabled = true;
      try {
        const res = await load(next);
        if (!b.isConnected) return;
        b.remove(); draw(res.items); more(res.next, load, draw);
      } catch (err) { b.disabled = false; toast(err.message); }
    };
    view.append(b);
  }
  const appendTo = sel => list => $(sel)?.insertAdjacentHTML('beforeend', list.map(card).join(''));

  /* ---------- pages ---------- */
  let category = 'All', channelTab = 'videos';
  const filters = { order: 'relevance', length: 'any', date: 'any' };
  const FILTERS = {
    order: ['Sort by', [['relevance', 'Relevance'], ['date', 'Newest'], ['viewCount', 'Most viewed']]],
    length: ['Length', [['any', 'Any'], ['short', 'Under 4 min'], ['medium', '4 to 20 min'], ['long', 'Over 20 min']]],
    date: ['Uploaded', [['any', 'Any time'], ['today', 'Last 24 hours'], ['week', 'This week'], ['month', 'This month'], ['year', 'This year']]]
  };
  const filterBar = () => `<div class="filters">${Object.entries(FILTERS).map(([key, [label, opts]]) =>
    `<label>${label}<select data-filter="${key}">${opts.map(([v, t]) => `<option value="${v}"${filters[key] === v ? ' selected' : ''}>${t}</option>`).join('')}</select></label>`).join('')}</div>`;
  const ranked = list => Store.rank(list);
  const ytCard = p => `<article class="card"><a class="thumb" href="#ytlist-${esc(p.id)}">${p.thumb ? `<img src="${esc(p.thumb)}" alt="" loading="lazy">` : Art.draw({ hue: 245 })}${p.count != null ? `<span class="dur">${+p.count} videos</span>` : ''}</a><div><a class="title" href="#ytlist-${esc(p.id)}">${esc(p.title)}</a><div class="sub">${esc(p.channel)}</div></div></article>`;
  const pages = {
    async home() {
      if (!Api.categories().includes(category)) category = 'All';
      const chips = () => `<div class="chips">${Api.categories().map(c => `<button class="chip" data-act="chip" data-id="${c}" aria-pressed="${c === category}">${c}</button>`).join('')}</div>`;
      let res;
      try { res = await Api.home(category); }
      catch (e) {
        if (category === 'All') throw e;
        return () => { view.innerHTML = chips() + empty(esc(e.message)); };     // other categories stay usable
      }
      return () => {
        const list = ranked(res.items);
        view.innerHTML = demoNote() + chips() + `<div class="grid feature" id="feed">${list.map(card).join('')}</div>`
          + (list.length ? '' : empty('No videos here right now. Try another category.'));
        more(res.next, async p => { const r = await Api.home(category, p); return { ...r, items: ranked(r.items) }; }, appendTo('#feed'));
      };
    },

    async explore() {
      const categories = Api.categories().filter(c => c !== 'All');
      const picks = await Promise.allSettled(categories.map(c => Api.home(c)));
      return () => {
        const sections = categories.map((c, i) => {
          const result = picks[i];
          const items = result?.status === 'fulfilled' ? result.value.items.slice(0, 4) : [];
          return `<section class="section explore-section"><header><h2>${esc(c)}</h2><button class="btn" data-act="exploreCategory" data-id="${esc(c)}">See more</button></header>${items.length ? `<div class="row">${items.map(card).join('')}</div>` : empty('No picks available in this category.')}</section>`;
        }).join('');
        view.innerHTML = `${heading('Explore')}<p class="sub">Popular videos, topic by topic.</p><div class="chips">${categories.map(c => `<button class="chip" data-act="exploreCategory" data-id="${esc(c)}">${esc(c)}</button>`).join('')}</div>${sections}`;
      };
    },

    async search(arg) {
      if (arg) { try { query = decodeURIComponent(arg); } catch (e) { query = arg; } }
      $('#q').value = query;
      if (!query) return () => { view.innerHTML = empty('Type something in the search bar.'); };
      const used = { ...filters };
      const res = await Api.search(query, undefined, used);
      // Learned channel preference reorders only the default relevance order, never an explicit sort.
      const order = list => used.order === 'relevance' ? ranked(list) : list;
      return () => {
        const list = order(res.items);
        view.innerHTML = demoNote() + `<div class="section"><h2>Results for “${esc(query)}”</h2></div>${filterBar()}<div class="list" id="results">${list.map(card).join('')}</div>`
          + (list.length ? '' : empty('No videos matched. Try different words or looser filters.'));
        more(res.next, async p => { const r = await Api.search(query, p, used); return { ...r, items: order(r.items) }; }, appendTo('#results'));
      };
    },

    async watch(id) {
      const linkOnly = /^[\w-]{11}$/.test(id);
      let video = null, problem = '';
      if (Api.live() || !linkOnly) {
        try { video = await Api.video(id); } catch (e) { if (!linkOnly) throw e; problem = e.message; }
      }
      const saved = [...Store.get('history'), ...Store.get('later'), ...Store.get('liked')].find(v => v.id === id);
      if (!video && linkOnly) video = saved || { id, title: 'Video from link', channel: '', seconds: 0, hue: 40, thumb: `https://i.ytimg.com/vi/${id}/mqdefault.jpg` };
      if (!video) return () => { view.innerHTML = empty('This video is not available. <a href="#home">Go to Home</a>'); };
      if (shortLinks.has(id)) video = { ...video, isShort: true };
      const short = ShortsZero.isShort(video);
      if (short && !allowed.has(id)) return () => {
        view.innerHTML = empty('Shorts Zero hides this video. <a href="#home">Go to Home</a>');
      };
      return () => {
        seen.set(id, video);
        if (!short) Store.remember(keep(video));
        const start = Store.position(id)?.at || 0;
        view.innerHTML = `<div class="watch"><div style="min-width:0">
          <div class="player" id="activePlayer">${video.demo ? demoPlayer(video) : frame(id, start)}</div>
          <div class="player-bar"><button class="btn" data-act="fullscreen">Full screen</button></div>
          <p class="note" id="playerProblem" hidden></p>
          ${start ? `<div class="resume">Resuming from ${clock(start)} <button class="btn" data-act="restart" data-id="${esc(id)}">Start over</button></div>` : ''}
          <h1>${esc(video.title)}</h1>
          ${video.channelId ? `<div class="channel"><a href="#channel-${esc(video.channelId)}">${avatar(video.channel, video.hue)}</a><a href="#channel-${esc(video.channelId)}"><strong>${esc(video.channel)}</strong></a>${subButton({ id: video.channelId, name: video.channel, hue: video.hue })}</div>` : ''}
          <div class="actions">
            <button class="btn" data-act="liked" data-id="${esc(id)}" aria-pressed="${Store.has('liked', id)}">${icon(ICONS.like)}Like</button>
            <button class="btn" data-act="later" data-id="${esc(id)}" aria-pressed="${Store.has('later', id)}">${icon(ICONS.clock)}Watch later</button>
            <button class="btn" data-act="picker" data-id="${esc(id)}" aria-expanded="false">${icon(ICONS.add)}Save to playlist</button>
            ${video.demo ? '' : `<button class="btn" data-act="share" data-id="${esc(id)}">${icon(ICONS.share)}Copy link</button>
            <a class="btn" href="${esc(ShortsZero.watchUrl(id))}">Open on YouTube</a>`}
          </div>
          <div id="picker" class="box" hidden></div>
          ${problem ? `<p class="note" style="margin-top:14px">${esc(problem)}</p>` : ''}
          ${video.description || video.views ? `<div class="desc"><b>${[video.views ? compact.format(video.views) + ' views' : '', video.published ? ago(video.published) : ''].filter(Boolean).join(' · ')}</b>\n${esc(video.description)}</div>` : ''}
          <section id="comments" style="margin-top:22px"></section>
        </div><aside class="side"><div class="section"><h2>Up next</h2></div><div id="related">${empty(Api.live() ? 'Loading…' : 'Add an API key to see suggestions.')}</div></aside></div>`;
        if (video.demo) startDemo(video, start); else track(id);
        const mine = token;
        if (video.channelId) Api.related(video).then(list => {
          if (mine === token) $('#related').innerHTML = list.length ? stack(list.slice(0, 16)) : empty('No suggestions right now.');
        }).catch(e => { if (mine === token) $('#related').innerHTML = empty(esc(e.message)); });
        else if (Api.live()) $('#related').innerHTML = empty('No suggestions for this video.');
        if (!Api.live()) { $('#comments').innerHTML = empty(window.PREVIEW ? 'Comments show for real videos in the Android app.' : 'Comments appear here once an API key is added.'); return; }
        $('#comments').innerHTML = '<button class="btn" data-act="comments" data-id="' + esc(id) + '">Show comments</button>';
      };
    },

    async subs() {
      const subs = Store.get('subs');
      if (!subs.length) return () => { view.innerHTML = heading('Subscriptions') + empty('You have no subscriptions yet. Open a channel and press Subscribe. <a href="#home">Browse videos</a>'); };
      const mineSubs = subs.filter(s => Api.live() ? !DEMO.channels[s.id] : DEMO.channels[s.id]);
      const res = Api.live() ? await Api.subscriptions(mineSubs)
        : { items: DEMO.videos.filter(v => mineSubs.some(s => s.id === v.channelId)).sort((a, b) => b.published.localeCompare(a.published)) };
      return () => {
        const shown = visible(res.items);
        view.innerHTML = heading('Subscriptions') + `<div class="chips">${subs.map(s => `<a class="chip" href="#channel-${esc(s.id)}">${esc(s.name)}</a>`).join('')}</div>`
          + `<div class="grid" id="feed">${shown.map(card).join('')}</div>` + (shown.length ? '' : empty('Nothing new from these channels.'));
        more(res.next, p => Api.subscriptions(mineSubs, p), appendTo('#feed'));
      };
    },

    async channel(id) {
      const tab = channelTab;
      const res = await Api.channel(id);
      if (!res) return () => { view.innerHTML = empty('Channel not found. <a href="#home">Go to Home</a>'); };
      const lists = tab === 'playlists' ? await Api.channelPlaylists(id) : null;
      return () => {
        const c = res.info;
        const head = `<div class="channel channel-page">${avatar(c.name, c.hue, c.avatar)}<div><strong>${esc(c.name)}</strong>${c.subscribers != null && Number.isFinite(c.subscribers) ? `<span class="sub">${compact.format(c.subscribers)} subscribers</span>` : ''}</div>${subButton(c)}</div>`
          + `<div class="chips">${[['videos', 'Videos'], ['playlists', 'Playlists']].map(([k, t]) => `<button class="chip" data-act="channelTab" data-id="${k}" aria-pressed="${tab === k}">${t}</button>`).join('')}</div>`;
        const shown = lists ? lists.items : res.items;
        view.innerHTML = head + `<div class="grid" id="feed">${shown.map(lists ? ytCard : card).join('')}</div>`
          + (shown.length ? '' : empty(esc(res.problem && !lists ? res.problem : lists ? (Api.live() ? 'No playlists to show.' : 'Playlists load once an API key is added.') : 'No videos to show.')));
        if (lists) more(lists.next, p => Api.channelPlaylists(id, p), list => $('#feed')?.insertAdjacentHTML('beforeend', list.map(ytCard).join('')));
        else more(res.next, p => Api.channel(id, p), appendTo('#feed'));
      };
    },

    async ytlist(id) {
      if (!Api.live()) return () => { view.innerHTML = empty('YouTube playlists load once an API key is added. <a href="#prefs">Open settings</a>'); };
      const res = await Api.playlist(id);
      if (!res) return () => { view.innerHTML = empty('Playlist not found or private. <a href="#home">Go to Home</a>'); };
      return () => {
        view.innerHTML = `<div class="section"><h2>${esc(res.info.title)}</h2><div class="sub">${esc(res.info.channel)}</div></div><div class="list" id="results">${res.items.map(card).join('')}</div>`
          + (res.items.length ? '' : empty('No videos to show in this playlist.'));
        more(res.next, p => Api.playlist(id, p), appendTo('#results'));
      };
    },

    async playlist(id) {
      return () => {
        const p = Store.playlist(id);
        if (!p) { view.innerHTML = empty('Playlist not found. <a href="#library">Go to Library</a>'); return; }
        const list = visible(p.items);
        view.innerHTML = `<div class="section"><header><h2>${esc(p.name)}</h2><div class="actions">${list.length ? `<a class="btn primary" href="#watch-${esc(list[0].id)}">Play first</a>` : ''}<button class="btn" data-act="dropList" data-id="${esc(id)}">Delete playlist</button></div></header></div>`
          + (list.length ? `<div class="list">${list.map(v => `<div>${card(v)}<button class="btn" data-act="unlist" data-id="${esc(v.id)}" data-list="${esc(id)}">Remove</button></div>`).join('')}</div>` : empty('No videos to show in this playlist.'));
      };
    },

    async library() {
      return () => {
        const lists = Store.get('playlists');
        view.innerHTML = heading('Library') + `<section class="section"><header><h2>Playlists</h2></header>${lists.length
          ? `<div class="chips">${lists.map(p => `<a class="chip" href="#playlist-${esc(p.id)}">${esc(p.name)} · ${visible(p.items).length}</a>`).join('')}</div>`
          : empty('Make a playlist with “Save to playlist” under any video.')}</section>`
          + [['history', 'History'], ['later', 'Watch later'], ['liked', 'Liked videos']].map(([key, label]) => {
            const list = visible(Store.get(key));
            return `<section class="section"><header><h2>${label}</h2>${Store.get(key).length ? `<button class="btn" data-act="clear" data-id="${key}">Clear</button>` : ''}</header>
              ${list.length ? `<div class="row">${list.map(card).join('')}</div>` : empty('Nothing here yet.')}</section>`;
          }).join('');
      };
    },

    async privacy() {
      return () => { view.innerHTML = `<div class="prefs">${privacyText()}${agreed() ? '<a class="btn" href="#prefs">Back to settings</a>' : '<div class="actions"><button class="btn primary" data-act="accept">Agree and continue</button></div>'}</div>`; };
    },

    async prefs() {
      return () => {
        const opt = (value, label, current) => `<option value="${value}"${String(value) === String(current) ? ' selected' : ''}>${label}</option>`;
        view.innerHTML = `<div class="prefs">${heading('Settings')}
          <div class="box"${window.PREVIEW ? ' hidden' : ''}><h2>YouTube API key</h2>
            <p>${Api.live() ? 'A key is saved. Real videos are showing.' : 'Without a key the app shows sample videos.'} Create one in Google Cloud Console by enabling “YouTube Data API v3”. It is stored only on this device and sent only to Google’s API.</p>
            <input id="apiKey" type="password" placeholder="Paste your API key" value="${esc(Store.get('apiKey'))}" autocomplete="off" aria-label="API key">
            <div class="actions"><button class="btn primary" data-act="saveKey">Save key</button>${Api.live() ? '<button class="btn" data-act="dropKey">Remove key</button>' : ''}</div></div>
          <div class="box"><h2>Playback and display</h2>
            <label>Start videos automatically <select id="autoplay">${opt('yes', 'Yes', Store.get('autoplay') ? 'yes' : 'no')}${opt('no', 'No', Store.get('autoplay') ? 'yes' : 'no')}</select></label>
            <label>Theme <select id="theme">${['system', 'light', 'dark'].map(t => opt(t, t[0].toUpperCase() + t.slice(1), Store.get('theme'))).join('')}</select></label>
            <label>Country <select id="region">${[['IN', 'India'], ['US', 'United States'], ['GB', 'United Kingdom'], ['JP', 'Japan']].map(([a, b]) => opt(a, b, Store.get('region'))).join('')}</select></label></div>
          <div class="box"><h2>Personal recommendations</h2>
            <p>Optional on-device ranking learns only from video opens, likes, Watch later saves and channel subscriptions. It never uploads a profile or changes YouTube's own recommendations.</p>
            <button class="switch" role="switch" data-act="personalization" aria-checked="${Store.get('personalization')}"><span>Personalize Home and Search</span><i></i></button>
            <button class="switch" role="switch" data-act="learningPaused" aria-checked="${Store.get('learningPaused')}"><span>Pause learning</span><i></i></button>
            <button class="switch" role="switch" data-act="incognito" aria-checked="${Store.get('incognito')}"><span>Incognito mode (don't save watch/search history or learn)</span><i></i></button>
            <p>${Store.get('signals').length} channel preference${Store.get('signals').length === 1 ? '' : 's'} stored on this device.</p>
            <div class="actions"><button class="btn" data-act="resetLearning">Reset learned preferences</button></div>
          </div>
          <div class="box"><h2>Appearance</h2>
            <label>Accent colour <select id="accent">${[['amber','Marigold'],['blue','Blue'],['violet','Violet'],['mint','Mint'],['rose','Rose']].map(([a,b]) => opt(a,b,Store.get('accent'))).join('')}</select></label>
            <button class="switch" role="switch" data-act="oled" aria-checked="${Store.get('oled')}"><span>Pure black OLED background</span><i></i></button>
            <button class="switch" role="switch" data-act="compact" aria-checked="${Store.get('compact')}"><span>Compact video cards</span><i></i></button>
          </div>
          <div class="box"><h2>Your data</h2><p>Backup text covers history, saved videos, playlists, followed channels and settings. The API key is left out.</p>
            <input id="backup" placeholder="Backup text" aria-label="Backup text">
            <div class="actions"><button class="btn" data-act="export">Copy backup</button><button class="btn" data-act="import">Restore</button><button class="btn" data-act="reset">Erase everything</button></div></div>
          <div class="box"><h2>Shorts Zero</h2><p>Always on. Short-form videos are left out of every screen and Shorts links open as normal videos. YouTube does not label Shorts for apps, so a few may still slip through.</p></div>
          <div class="box legal"><h2>About</h2><p>This app uses YouTube API Services. By using it you agree to the <a href="https://www.youtube.com/t/terms">YouTube Terms of Service</a>. See the <a href="https://policies.google.com/privacy">Google Privacy Policy</a>. <a href="#privacy">AY+ VidPlay privacy notice</a>.</p></div>
          <p class="sub">AY+ VidPlay is a personal project and is not affiliated with YouTube or Google. The app has no ads of its own. Videos play in YouTube's official player, which may show YouTube's ads.</p>
        </div>`;
      };
    }
  };

  /* ---------- players ---------- */
  function frame(id, start = 0) {
    const params = new URLSearchParams({ autoplay: Store.get('autoplay') ? 1 : 0, playsinline: 1, rel: 0, enablejsapi: 1 });
    if (start) params.set('start', start);
    if (location.origin.startsWith('http')) params.set('origin', location.origin);
    return `<iframe src="https://www.youtube.com/embed/${encodeURIComponent(id)}?${esc(params)}" title="Video player" referrerpolicy="strict-origin-when-cross-origin" allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen" allowfullscreen></iframe>`;
  }
  let apiReady;
  function playerApi() {      // YouTube's official IFrame Player API, loaded once
    return apiReady ||= new Promise((resolve, reject) => {
      if (window.YT?.Player) return resolve(window.YT);
      window.onYouTubeIframeAPIReady = () => resolve(window.YT);
      const s = document.createElement('script');
      s.src = 'https://www.youtube.com/iframe_api';
      s.onerror = () => { s.remove(); apiReady = null; reject(new Error('Player API unavailable')); };
      document.head.append(s);
    });
  }
  const PLAYER_ERRORS = { 2: 'This video link is not valid.', 5: 'The player could not play this video.', 100: 'This video was removed or is private.', 101: 'The owner does not allow this video to play in other apps. Use “Open on YouTube”.', 150: 'The owner does not allow this video to play in other apps. Use “Open on YouTube”.', 153: 'YouTube could not identify the app (error 153). Update Android System WebView and try again.' };
  function track(id) {
    const mine = token;
    playerApi().then(YT => {
      const el = $('#activePlayer iframe');
      if (mine !== token || !el) return;
      const current = new YT.Player(el, { events: {
        onReady() { if (document.hidden) current.pauseVideo(); },
        onStateChange(event) {
          if (mine !== token) return;
          if (event.data === 1 && document.hidden) return current.pauseVideo();
          // A suggestion tapped inside the player goes through our watch page, so Shorts Zero checks it.
          const playing = ShortsZero.parseLink(current.getVideoUrl?.() || '');
          if (event.data === 1 && playing?.kind === 'video' && playing.id !== id) { current.stopVideo(); return go('watch-' + playing.id); }
          if (event.data === 2) savePosition(id);
          // Return to the thumbnail at the end, which clears the player's end-screen suggestions.
          if (event.data === 0) { Store.setPosition(id, 0, 0); current.cueVideoById(id); }
        },
        onError(event) {
          const note = $('#playerProblem');
          if (mine === token && note) { note.textContent = PLAYER_ERRORS[event.data] || 'The player reported error ' + event.data + '.'; note.hidden = false; }
        }
      } });
      player = current;
      timer = setInterval(() => { if (current.getPlayerState?.() === 1) savePosition(id); }, 5000);
    }).catch(() => { /* the video still plays; only resume and the in-player check are skipped */ });
  }
  function savePosition(id) {
    if (player?.getCurrentTime) Store.setPosition(id, player.getCurrentTime(), player.getDuration());
  }
  const demoPlayer = v => `<div class="demo">${picture(v)}<small>Demo video, no sound</small><button aria-label="Play">▶</button><span class="bar"></span></div>`;
  function startDemo(v, start) {
    let at = start, playing = Store.get('autoplay');
    const draw = () => { const b = $('.demo button'); if (!b) return; b.textContent = playing ? '❚❚' : '▶'; b.setAttribute('aria-label', playing ? 'Pause' : 'Play'); $('.demo .bar').style.width = Math.min(100, at / v.seconds * 100) + '%'; };
    $('.demo button').onclick = () => { playing = !playing; if (at >= v.seconds) at = 0; draw(); };
    demo = { pause() { playing = false; draw(); } };
    timer = setInterval(() => { if (playing && at < v.seconds) { at++; if (at >= v.seconds) playing = false; Store.setPosition(v.id, at, v.seconds); draw(); } }, 1000);
    draw();
  }
  /* The Android app calls this when it leaves the screen: nothing plays in the background. */
  let parked = null;          // an iframe unloaded because its controls were not ready yet
  window.AppHost = Object.freeze({ pause() {
    demo?.pause();
    if (player?.pauseVideo) return player.pauseVideo();
    const el = $('#activePlayer iframe');
    if (el && !parked) { parked = { el, src: el.src }; el.src = 'about:blank'; }
  } });
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) return window.AppHost.pause();
    if (parked?.el.isConnected) { parked.el.src = parked.src.replace('autoplay=1', 'autoplay=0'); }
    parked = null;
  });

  const subButton = c => { seen.set('ch:' + c.id, { id: c.id, name: c.name, hue: c.hue }); const on = Store.has('subs', c.id); return `<button class="btn${on ? '' : ' primary'}" data-act="sub" data-id="${esc(c.id)}">${on ? 'Subscribed' : 'Subscribe'}</button>`; };

  /* ---------- actions ---------- */
  let toastTimer;
  function toast(text) { const t = $('#toast'); t.textContent = text; t.classList.add('show'); clearTimeout(toastTimer); toastTimer = setTimeout(() => t.classList.remove('show'), 2600); }
  async function copy(text, done, field) {
    try { await navigator.clipboard.writeText(text); toast(done); }
    catch (e) { if (field) { field.value = text; field.select(); toast('Select and copy the text'); } else toast(text); }
  }
  function theme() { const root = document.documentElement, t = Store.get('theme'); if (t === 'system') delete root.dataset.theme; else root.dataset.theme = t; root.dataset.accent = Store.get('accent') || 'amber'; root.dataset.oled = String(!!Store.get('oled')); root.dataset.compact = String(!!Store.get('compact')); }

  let armed = null;
  function confirmed(button) {          // second press confirms
    if (armed === button) { armed = null; return true; }
    armed = button; const old = button.textContent; button.textContent = 'Press again to confirm';
    setTimeout(() => { if (button.isConnected) button.textContent = old; if (armed === button) armed = null; }, 3000);
    return false;
  }

  const actions = {
    personalization() { Store.set('personalization', !Store.get('personalization')); render(); },
    learningPaused() { Store.set('learningPaused', !Store.get('learningPaused')); render(); },
    incognito() { const next = !Store.get('incognito'); Store.set('incognito', next); if (next) { Store.set('history', []); Store.set('searches', []); Store.set('positions', []); } forgetSession(); render(); toast(next ? 'Incognito on — local histories cleared' : 'Incognito off'); },
    oled() { Store.set('oled', !Store.get('oled')); theme(); render(); },
    compact() { Store.set('compact', !Store.get('compact')); theme(); render(); },
    resetLearning(_, b) { if (confirmed(b)) { Store.resetLearning(); render(); toast('Learned preferences reset'); } },
    chip(id) { category = id; render(); },
    exploreCategory(id) { category = id; go('home'); },
    searchSuggestion(value, button) { hideSuggestions(); if (button?.dataset.kind === 'Topic') { category = value; return go('home'); } $('#q').value = value; query = value; Store.rememberSearch(value); go('search-' + encodeURIComponent(value)); },
    fullscreen() { const player = $('#activePlayer'); if (!player) return; const request = player.requestFullscreen || player.webkitRequestFullscreen; if (request) Promise.resolve(request.call(player)).catch(() => toast('Fullscreen is not available here')); else toast('Fullscreen is not available on this device'); },
    retry() { render(); },
    accept() { Store.set('accepted', NOTICE); refresh(); if (route()[0] === 'privacy') go('home'); else render(); },
    later(id, b) { save('later', id, b, 'Saved to Watch later', 'Removed from Watch later'); },
    liked(id, b) { save('liked', id, b, 'Added to Liked videos', 'Removed from Liked videos'); },
    sub(id, b) { const channel = seen.get('ch:' + id); const on = Store.toggle('subs', channel); if (on) Store.learn({ channelId: id }, 4); b.textContent = on ? 'Subscribed' : 'Subscribe'; b.classList.toggle('primary', !on); },
    share(id) { copy('https://youtu.be/' + id, 'Link copied'); },
    clear(key, b) { if (confirmed(b)) { Store.set(key, []); if (key === 'history') Store.set('positions', []); render(); } },
    channelTab(tab) { channelTab = tab; render(); },
    restart(id) { player = null; Store.setPosition(id, 0, 0); render(); },
    picker(id, b) {
      const box = $('#picker');
      box.hidden = !box.hidden; b.setAttribute('aria-expanded', !box.hidden);
      if (!box.hidden) drawPicker(id);
    },
    newList(id) {
      const name = $('#listName').value.trim(), item = seen.get(id);
      if (!name || !item) return toast('Type a playlist name first');
      Store.setInPlaylist(Store.createPlaylist(name), keep(item), true);
      drawPicker(id); toast('Saved to ' + name);
    },
    unlist(videoId, b) { Store.setInPlaylist(b.dataset.list, { id: videoId }, false); render(); },
    dropList(id, b) { if (confirmed(b)) { Store.deletePlaylist(id); go('library'); } },
    async comments(id, b) {
      const box = $('#comments'); b.disabled = true;
      await loadComments(box, id);
    },
    async moreComments(id, b) { b.disabled = true; await loadComments($('#comments'), id, b.dataset.page, b); },
    async replies(parent, b) {
      const box = b.parentElement; b.disabled = true;
      try {
        const res = await Api.replies(parent, b.dataset.page);
        if (!box.isConnected) return;
        if (!b.dataset.page) box.querySelectorAll('.comment').forEach(c => c.remove());
        b.insertAdjacentHTML('beforebegin', res.items.map(comment).join(''));
        if (res.next) { b.dataset.page = res.next; b.textContent = 'More replies'; b.disabled = false; } else b.remove();
      } catch (e) { b.disabled = false; toast(e.message); }
    },
    saveKey() { const v = $('#apiKey').value.trim(); if (!v) return toast('Paste a key first'); Store.set('apiKey', v); Api.clearCache(); category = 'All'; toast('Key saved'); refresh(); go('home'); },
    dropKey() { Store.set('apiKey', ''); Api.clearCache(); category = 'All'; render(); },
    export() { copy(Store.export(), 'Backup copied', $('#backup')); },
    import() { try { const text = $('#backup').value; if (!text.trim().startsWith('{')) throw 0; Store.import(text); forgetSession(); theme(); render(); toast('Backup restored'); } catch (e) { toast('That is not valid backup text'); } },
    reset(_, b) { if (confirmed(b)) { Store.reset(); forgetSession(); category = 'All'; theme(); render(); toast('Everything erased'); } }
  };
  const comment = c => `<div class="comment">${avatar(c.author, c.hue)}<div><b>${esc(c.author)}</b> <span class="sub">${ago(c.published)}</span><div class="text">${esc(c.text)}</div></div></div>`;
  const thread = c => comment(c) + (c.replyCount ? `<div class="replies">${c.replies.map(comment).join('')}${c.replyCount > c.replies.length ? `<button class="btn" data-act="replies" data-id="${esc(c.id)}">All ${+c.replyCount} replies</button>` : ''}</div>` : '');
  async function loadComments(box, id, page, button) {
    try {
      const res = await Api.comments(id, page);
      if (!box.isConnected) return;
      if (!page) box.innerHTML = '<h2>Comments</h2>' + (res.items.length ? '' : empty('No comments yet.'));
      button?.remove();
      box.insertAdjacentHTML('beforeend', res.items.map(thread).join('') + (res.next ? `<button class="btn" data-act="moreComments" data-id="${esc(id)}" data-page="${esc(res.next)}" style="margin-top:14px">More comments</button>` : ''));
    } catch (e) {
      if (!box.isConnected) return;
      if (page) { button.disabled = false; toast(e.message); } else box.innerHTML = empty(esc(e.message));
    }
  }
  function drawPicker(id) {
    $('#picker').innerHTML = Store.get('playlists').map(p => `<label class="check"><input type="checkbox" data-playlist="${esc(p.id)}" data-video="${esc(id)}"${p.items.some(x => x.id === id) ? ' checked' : ''}><span>${esc(p.name)}</span></label>`).join('')
      + `<div class="actions"><input id="listName" maxlength="60" placeholder="New playlist name" aria-label="New playlist name"><button class="btn primary" data-act="newList" data-id="${esc(id)}">Create and save</button></div>`;
  }
  /* Drops everything held outside the saved profile: cached API responses and this session's trail. */
  function forgetSession() { Api.clearCache(); allowed.clear(); shortLinks.clear(); query = ''; $('#q').value = ''; }
  function save(list, id, button, added, removed) {
    const item = seen.get(id) || Store.get(list).find(v => v.id === id);
    if (!item) return;
    const on = Store.toggle(list, keep(item));
    if (on) Store.learn(item, list === 'liked' ? 3 : 2);
    button.setAttribute('aria-pressed', on); toast(on ? added : removed);
  }

  document.addEventListener('click', e => {
    if (!e.target.closest('#searchForm')) hideSuggestions();
    const b = e.target.closest('[data-act]');
    if (b && actions[b.dataset.act]) actions[b.dataset.act](b.dataset.id, b);
  });
  view.addEventListener('change', e => {
    const { id, value } = e.target;
    const { filter, playlist } = e.target.dataset;
    if (filter) { filters[filter] = value; return render(); }
    if (playlist) {
      const item = seen.get(e.target.dataset.video);
      if (item) { Store.setInPlaylist(playlist, keep(item), e.target.checked); toast(e.target.checked ? 'Added to playlist' : 'Removed from playlist'); }
      return;
    }
    if (id === 'theme' || id === 'region' || id === 'accent') { Store.set(id, value); theme(); }
    else if (id === 'autoplay') Store.set(id, value === 'yes');
    else return;
    theme(); toast('Saved');
  });
  function hideSuggestions() {
    const box = $('#searchSuggestions'); if (!box) return;
    box.hidden = true; box.innerHTML = ''; $('#q').setAttribute('aria-expanded', 'false');
  }
  function showSuggestions() {
    const box = $('#searchSuggestions'), input = $('#q');
    const term = input.value.trim().toLowerCase();
    const recent = Store.get('searches').filter(q => !term || q.toLowerCase().includes(term)).slice(0, 6);
    const topics = Api.categories().filter(c => c !== 'All' && (!term || c.toLowerCase().includes(term))).slice(0, 5);
    const rows = [...recent.map(q => ({ label: q, type: 'Recent search' })), ...topics.map(q => ({ label: q, type: 'Topic' }))];
    if (!rows.length) return hideSuggestions();
    box.innerHTML = rows.map(r => `<button type="button" role="option" class="suggestion" data-act="searchSuggestion" data-kind="${esc(r.type)}" data-id="${esc(r.label)}"><span>${esc(r.label)}</span><small>${r.type}</small></button>`).join('');
    box.hidden = false; input.setAttribute('aria-expanded', 'true');
  }

  $('#q').addEventListener('focus', showSuggestions);
  $('#q').addEventListener('input', showSuggestions);
  $('#searchSuggestions').addEventListener('pointerdown', e => { if (e.target.closest('[data-act=searchSuggestion]')) e.preventDefault(); });
  $('#searchForm').addEventListener('submit', e => {
    e.preventDefault();
    const text = $('#q').value.trim();
    if (!text) return;
    const link = ShortsZero.findLink(text);
    $('#q').blur();
    if (link && window.PREVIEW) return toast('YouTube links open in the Android app, not in this preview');
    if (link) { $('#q').value = ''; hideSuggestions(); return go((link.kind === 'playlist' ? 'ytlist-' : link.fromShorts ? 'openshort-' : 'open-') + link.id); }
    query = text; Store.rememberSearch(text); hideSuggestions(); go('search-' + encodeURIComponent(text));
  });
  $('#searchForm button').innerHTML = icon(ICONS.search);
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') hideSuggestions();
    if (e.key === '/' && !/INPUT|SELECT|TEXTAREA/.test(document.activeElement.tagName)) { e.preventDefault(); $('#q').focus(); }
  });
  window.addEventListener('hashchange', () => { channelTab = 'videos'; render(); });
  ShortsZero.guard(view);
  /* Runs once per launch, after agreement. Redraws saved lists if their details changed. */
  function refresh() {
    const stale = Store.stale();
    if (!stale.videos.length && !stale.channels.length) return;
    Api.refreshSaved().then(() => { if (['library', 'playlist', 'subs'].includes(route()[0])) render(); }).catch(() => {});
  }
  theme(); render();
  if (agreed()) refresh();
})();
