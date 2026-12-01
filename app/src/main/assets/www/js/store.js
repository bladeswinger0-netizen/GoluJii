/* Everything the person saves stays in this app's local storage. */
(function () {
  const KEY = 'yadavjiivid.v1';
  const defaults = () => ({
    theme: 'system', region: 'IN', apiKey: '', autoplay: true,
    incognito: false, personalization: true, learningPaused: false, oled: false, compact: false, accent: 'amber',
    accepted: 0, signals: [], history: [], later: [], liked: [], subs: [], searches: [], playlists: [], positions: []
  });
  const CHOICES = { theme: ['system', 'light', 'dark'], region: ['IN', 'US', 'GB', 'JP'], accent: ['amber', 'blue', 'violet', 'mint', 'rose'] };
  const ID = /^[A-Za-z0-9_-]{1,64}$/;
  let state = defaults();
  /* YouTube's developer policy: saved API data older than this is refreshed or deleted. */
  const MAX_AGE = 30 * 864e5;
  const stamp = item => ({ ...item, at: item.at ?? Date.now() });

  const text = (v, max) => (typeof v === 'string' ? v.slice(0, max) : '');
  const number = v => (Number.isFinite(v) && v >= 0 ? v : 0);

  /* Rebuilds a saved video or channel from known fields only, so imported data cannot add anything else. */
  function cleanItem(x) {
    if (!x || typeof x.id !== 'string' || !ID.test(x.id)) return null;
    const out = { id: x.id };
    for (const k of ['title', 'name', 'channel', 'published', 'category']) if (typeof x[k] === 'string') out[k] = x[k].slice(0, 300);
    for (const k of ['seconds', 'hue', 'width', 'height', 'at']) if (k in x) out[k] = number(x[k]);
    for (const k of ['live', 'demo', 'isShort']) if (typeof x[k] === 'boolean') out[k] = x[k];
    if (typeof x.channelId === 'string' && ID.test(x.channelId)) out.channelId = x.channelId;
    if (/^https:\/\//.test(x.thumb || '')) out.thumb = text(x.thumb, 500);
    out.at = number(x.at);      // 0 means "age unknown", which counts as old
    return out;
  }
  const items = (list, max) => (Array.isArray(list) ? list.map(cleanItem).filter(Boolean).slice(0, max) : []);

  function clean(raw) {
    const out = defaults();
    if (!raw || typeof raw !== 'object') return out;
    for (const k of Object.keys(out)) if (!Array.isArray(out[k]) && typeof raw[k] === typeof out[k]) out[k] = raw[k];
    for (const [k, allowed] of Object.entries(CHOICES)) if (!allowed.includes(out[k])) out[k] = defaults()[k];
    out.history = items(raw.history, 100);
    out.later = items(raw.later, 500);
    out.liked = items(raw.liked, 500);
    out.subs = items(raw.subs, 200);
    out.searches = (Array.isArray(raw.searches) ? raw.searches : []).filter(x => typeof x === 'string' && x.trim()).map(x => x.slice(0, 200)).slice(0, 12);
    out.signals = (Array.isArray(raw.signals) ? raw.signals : []).filter(x => x && ID.test(x.channelId || '') && Number.isFinite(x.score)).slice(0, 300);
    out.playlists = (Array.isArray(raw.playlists) ? raw.playlists : [])
      .filter(p => p && ID.test(p.id || '') && typeof p.name === 'string').slice(0, 100)
      .map(p => ({ id: p.id, name: p.name.slice(0, 60), items: items(p.items, 500) }));
    out.positions = (Array.isArray(raw.positions) ? raw.positions : [])
      .filter(p => p && ID.test(p.id || '') && Number.isFinite(p.at) && Number.isFinite(p.of) && p.of > 0).slice(0, 200);
    if (out.incognito) { out.history = []; out.searches = []; out.positions = []; }
    return out;
  }
  try { state = clean(JSON.parse(localStorage.getItem(KEY))); } catch (e) { /* storage blocked: keep defaults */ }

  let healthy = true;
  function save() { try { localStorage.setItem(KEY, JSON.stringify(state)); healthy = true; } catch (e) { healthy = false; } }

  window.Store = {
    get: k => state[k],
    set(k, v) { state[k] = v; save(); },
    saved: () => healthy,
    has: (list, id) => state[list].some(x => x.id === id),
    toggle(list, item) {
      const on = !this.has(list, item.id);
      this.set(list, on ? [stamp(item), ...state[list]] : state[list].filter(x => x.id !== item.id));
      return on;
    },
    remember(item) { if (state.incognito) return; this.set('history', [stamp(item), ...state.history.filter(x => x.id !== item.id)].slice(0, 100)); this.learn(item, 1); },
    learn(item, weight = 1) {
      if (state.incognito || !state.personalization || state.learningPaused || !item?.channelId) return;
      const old = state.signals.find(x => x.channelId === item.channelId);
      const next = { channelId: item.channelId, score: Math.min(100, (old?.score || 0) + weight), updatedAt: Date.now() };
      this.set('signals', [next, ...state.signals.filter(x => x.channelId !== item.channelId)].slice(0, 300));
    },
    rank(list) {
      if (!state.personalization || state.learningPaused || !state.signals.length) return list;
      const scores = new Map(state.signals.map(x => [x.channelId, x.score]));
      return list.map((item, index) => ({ item, index, score: scores.get(item.channelId) || 0 }))
        .sort((a, b) => b.score - a.score || a.index - b.index).map(x => x.item);
    },
    rememberSearch(query) { if (state.incognito) return; const q = String(query || '').trim(); if (q) this.set('searches', [q, ...state.searches.filter(x => x.toLowerCase() !== q.toLowerCase())].slice(0, 12)); },
    createPlaylist(name) {
      const list = { id: 'pl' + Date.now().toString(36) + Math.random().toString(36).slice(2, 5), name: name.slice(0, 60), items: [] };
      this.set('playlists', [...state.playlists, list]);
      return list.id;
    },
    playlist: id => state.playlists.find(p => p.id === id),
    setInPlaylist(pid, item, on) {
      this.set('playlists', state.playlists.map(p => p.id !== pid ? p
        : { ...p, items: [...p.items.filter(x => x.id !== item.id), ...(on ? [stamp(item)] : [])] }));
    },
    deletePlaylist(pid) { this.set('playlists', state.playlists.filter(p => p.id !== pid)); },
    position: id => state.positions.find(p => p.id === id),
    /* Keeps a resume point only when it is useful: past the first 10 s and before the last 15 s. */
    setPosition(id, at, of) {
      if (state.incognito) return;
      const old = state.positions.find(p => p.id === id);
      const useful = at > 10 && of > 0 && at < of - 15;
      if (!useful && !old) return;
      if (useful && old && Math.floor(at) === old.at) return;
      const rest = state.positions.filter(p => p.id !== id);
      this.set('positions', useful ? [{ id, at: Math.floor(at), of: Math.floor(of) }, ...rest].slice(0, 200) : rest);
    },
    /* IDs of saved videos and followed channels whose details are older than 30 days. */
    stale(now = Date.now()) {
      const old = x => !x.demo && !/^(d\d+|c\d)$/.test(x.id) && now - (x.at || 0) > MAX_AGE;
      const videos = [...state.history, ...state.later, ...state.liked, ...state.playlists.flatMap(p => p.items)];
      return { videos: [...new Set(videos.filter(old).map(x => x.id))], channels: state.subs.filter(old).map(x => x.id) };
    },
    /*
     * results maps an ID to fresh details, to null (gone from YouTube: remove it) or to undefined
     * (could not check: delete the old details, keep the ID and try again next time).
     */
    refresh(kind, ids, results) {
      const wanted = new Set(ids);
      const update = list => list.flatMap(x => {
        if (!wanted.has(x.id)) return [x];
        const fresh = results.get(x.id);
        if (fresh === null) return [];
        if (fresh) return [cleanItem({ ...fresh, at: Date.now() })];
        return [kind === 'channels' ? { id: x.id, name: 'Saved channel', at: 0 } : { id: x.id, title: 'Saved video', at: 0, ...(x.isShort ? { isShort: true } : {}) }];
      });
      if (kind === 'channels') return this.set('subs', update(state.subs));
      for (const key of ['history', 'later', 'liked']) state[key] = update(state[key]);
      this.set('playlists', state.playlists.map(p => ({ ...p, items: update(p.items) })));
    },
    export() { const { apiKey, accepted, ...rest } = state; return JSON.stringify(rest); },
    import(json) {
      const raw = JSON.parse(json);
      if (!raw || typeof raw !== 'object' || Array.isArray(raw)) throw new Error('not a backup');
      const { apiKey, accepted } = state; state = clean(raw); Object.assign(state, { apiKey, accepted }); save();
    },
    resetLearning() { this.set('signals', []); this.set('learningPaused', false); },
    reset() { state = defaults(); save(); }
  };
})();
