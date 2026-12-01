/*
 * One interface, two sources: the YouTube Data API v3 when a key is saved, sample data otherwise.
 * Every list returned from here has already passed through Shorts Zero.
 */
(function () {
  const BASE = 'https://www.googleapis.com/youtube/v3/';
  const CATEGORIES = { Music: '10', Sports: '17', Gaming: '20', Comedy: '23', Entertainment: '24', News: '25', Education: '27', Tech: '28' };
  const cache = new Map();
  const pending = new Map();
  let cacheEpoch = 0;
  const CACHE_KEY = 'yadavjiivid.public-cache.v1';
  const CACHE_LIMIT = 24;
  const TTL = 10 * 60 * 1000;
  const live = () => !window.PREVIEW && !!Store.get('apiKey');
  const hash = value => { let h = 2166136261; for (let i = 0; i < value.length; i++) h = Math.imul(h ^ value.charCodeAt(i), 16777619); return (h >>> 0).toString(36); };
  function persistCache() {
    try {
      if (Store.get('incognito')) return;
      const rows = [...cache.entries()].slice(-CACHE_LIMIT);
      localStorage.setItem(CACHE_KEY, JSON.stringify(rows));
    } catch (_) { /* storage may be unavailable or full */ }
  }
  try {
    const rows = JSON.parse(localStorage.getItem(CACHE_KEY) || '[]');
    if (Array.isArray(rows)) rows.forEach(([key, value]) => { if (value && Date.now() - value.at < TTL) cache.set(key, value); });
    persistCache();      // expired responses are removed from storage, not just ignored
  } catch (_) { /* start with an empty cache */ }

  async function call(path, params) {
    const query = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== undefined && v !== ''));
    const signature = hash(Store.get('apiKey') + '|' + path + '?' + query);
    const hit = cache.get(signature);
    if (hit && Date.now() - hit.at < TTL) return hit.data;
    if (pending.has(signature)) return pending.get(signature);
    const epoch = cacheEpoch;
    const task = (async () => {
      query.set('key', Store.get('apiKey'));
      let res;
      try { res = await fetch(BASE + path + '?' + query); }
      catch (e) { throw new Error('Could not reach YouTube. Check your internet connection.'); }
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        const reason = data.error?.errors?.[0]?.reason || '';
        if (reason === 'quotaExceeded') throw new Error('Today\'s free API quota is used up. It resets at midnight Pacific time. Pasted video links still play.');
        if (reason === 'commentsDisabled') throw new Error('Comments are turned off for this video.');
        if (reason === 'videoChartNotFound') throw new Error('YouTube has no popular chart for this category in your country.');
        throw new Error(data.error?.message?.replace(/<[^>]+>/g, '') || 'YouTube returned error ' + res.status + '.');
      }
      if (epoch === cacheEpoch) {
        cache.delete(signature); cache.set(signature, { at: Date.now(), data });
        while (cache.size > CACHE_LIMIT) cache.delete(cache.keys().next().value);
        persistCache();
      }
      return data;
    })();
    pending.set(signature, task);
    try { return await task; } finally { if (pending.get(signature) === task) pending.delete(signature); }
  }

  function seconds(iso) {
    const m = /P(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?/.exec(iso || '') || [];
    return (+m[1] || 0) * 86400 + (+m[2] || 0) * 3600 + (+m[3] || 0) * 60 + (+m[4] || 0);
  }
  const thumb = t => (t?.medium || t?.high || t?.default)?.url || '';
  const hueOf = s => [...String(s)].reduce((a, c) => (a * 31 + c.charCodeAt(0)) % 360, 7);
  /* part=player with maxHeight makes the API report the video's shape, which Shorts Zero needs. */
  const VIDEO_PARTS = { part: 'snippet,contentDetails,statistics,player', maxHeight: 360 };
  function toVideo(v) {
    const video = {
      id: v.id, title: v.snippet.title, channel: v.snippet.channelTitle, channelId: v.snippet.channelId,
      published: v.snippet.publishedAt, description: v.snippet.description || '', thumb: thumb(v.snippet.thumbnails),
      seconds: seconds(v.contentDetails?.duration), views: +(v.statistics?.viewCount || 0),
      live: ['live', 'upcoming'].includes(v.snippet.liveBroadcastContent), hue: hueOf(v.snippet.channelId),
      width: +(v.player?.embedWidth || 0), height: +(v.player?.embedHeight || 0)
    };
    // Decided once, while the description and tags are still at hand.
    video.isShort = ShortsZero.isShort({ ...video, tags: v.snippet.tags });
    return video;
  }
  const clean = ShortsZero.filter;

  async function details(ids) {
    if (!ids.length) return [];
    const data = await call('videos', { ...VIDEO_PARTS, id: ids.slice(0, 50).join(',') });
    const byId = new Map(data.items.map(v => [v.id, toVideo(v)]));
    return ids.map(id => byId.get(id)).filter(Boolean);      // keeps the requested order
  }

  /* If Shorts Zero empties a page, look a little further (at most two extra pages, to protect quota). */
  async function fill(load, page) {
    let result = await load(page);
    for (let extra = 0; extra < 2 && !result.items.length && result.next; extra++) result = await load(result.next);
    return result;
  }

  const demoVideos = () => clean(DEMO.videos);
  const toPlaylist = p => ({ id: p.id, title: p.snippet.title, channel: p.snippet.channelTitle, thumb: thumb(p.snippet.thumbnails), count: p.contentDetails?.itemCount });

  async function playlistPage(playlistId, page, size = 24) {
    const data = await call('playlistItems', { part: 'contentDetails', playlistId, maxResults: size, pageToken: page });
    return { items: clean(await details(data.items.map(i => i.contentDetails.videoId))), next: data.nextPageToken };
  }

  const Api = {
    live, seconds, clearCache() { cacheEpoch++; cache.clear(); pending.clear(); try { localStorage.removeItem(CACHE_KEY); } catch (_) {} },
    categories: () => live() ? ['All', ...Object.keys(CATEGORIES)] : ['All', 'Education', 'Food', 'Music', 'Sports', 'Tech', 'Travel'],

    async home(category = 'All', page) {
      if (!live()) return { items: demoVideos().filter(v => category === 'All' || v.category === category) };
      return fill(async token => {
        const data = await call('videos', {
          ...VIDEO_PARTS, chart: 'mostPopular', maxResults: 32,
          regionCode: Store.get('region'), videoCategoryId: CATEGORIES[category], pageToken: token
        });
        return { items: clean(data.items.map(toVideo)), next: data.nextPageToken };
      }, page);
    },

    async search(q, page, filters = {}) {
      const { order = 'relevance', length = 'any', date = 'any' } = filters;
      const days = { today: 1, week: 7, month: 30, year: 365 }[date];
      if (!live()) {
        const words = q.toLowerCase().split(/\s+/).filter(Boolean);
        const fits = { any: () => true, short: s => s < 240, medium: s => s >= 240 && s <= 1200, long: s => s > 1200 }[length];
        const items = demoVideos().filter(v => words.every(w => (v.title + ' ' + v.channel + ' ' + v.category).toLowerCase().includes(w))
          && fits(v.seconds) && (!days || Date.now() - new Date(v.published) <= days * 864e5 + 60000));
        if (order === 'viewCount') items.sort((a, b) => b.views - a.views);
        if (order === 'date') items.sort((a, b) => b.published.localeCompare(a.published));
        return { items };
      }
      const hour = Math.floor(Date.now() / 36e5) * 36e5;   // rounded so repeat searches hit the cache
      // No automatic look-ahead here: YouTube allows only about 100 search calls a day.
      const data = await call('search', {
        part: 'id', type: 'video', q, maxResults: 25, regionCode: Store.get('region'), pageToken: page, order,
        videoDuration: length === 'any' ? undefined : length,
        publishedAfter: days ? new Date(hour - days * 864e5).toISOString() : undefined
      });
      return { items: clean(await details(data.items.map(i => i.id.videoId))), next: data.nextPageToken };
    },

    /* Unfiltered on purpose: the watch page decides what to do with a single video. */
    async video(id) {
      if (!live()) return DEMO.videos.find(v => v.id === id) || null;
      return (await details([id]))[0] || null;
    },

    async channel(id, page) {
      if (!live()) {
        const c = DEMO.channels[id];
        return c ? { info: { id, name: c.name, hue: c.hue }, items: demoVideos().filter(v => v.channelId === id) } : null;
      }
      const data = await call('channels', { part: 'snippet,statistics,contentDetails', id });
      const c = data.items?.[0];
      if (!c) return null;
      const uploads = c.contentDetails.relatedPlaylists.uploads;
      const list = await fill(token => playlistPage(uploads, token), page)
        .catch(e => { if (page) throw e; return { items: [], problem: e.message }; });
      return {
        info: { id, name: c.snippet.title, hue: hueOf(id), avatar: thumb(c.snippet.thumbnails), subscribers: c.statistics?.hiddenSubscriberCount ? null : +c.statistics?.subscriberCount },
        ...list
      };
    },

    async channelPlaylists(channelId, page) {
      if (!live()) return { items: [] };
      const data = await call('playlists', { part: 'snippet,contentDetails', channelId, maxResults: 24, pageToken: page });
      // A playlist that announces itself as Shorts is a Shorts section.
      return { items: data.items.map(toPlaylist).filter(p => !/^\s*(my\s+)?#?shorts\s*$|#shorts?\b/i.test(p.title)), next: data.nextPageToken };
    },

    async playlist(id, page) {
      if (!live()) return null;
      const head = await call('playlists', { part: 'snippet,contentDetails', id });
      const found = head.items?.[0];
      if (!found) return null;
      return { info: toPlaylist(found), ...await fill(token => playlistPage(id, token), page) };
    },

    async related(video) {
      if (!live()) return demoVideos().filter(v => v.id !== video.id).sort((a, b) => (b.category === video.category) - (a.category === video.category));
      const [own, popular] = await Promise.allSettled([this.channel(video.channelId), this.home('All')]);
      if (own.status === 'rejected' && popular.status === 'rejected') throw own.reason;
      const found = [...(own.value?.items || []).slice(0, 10), ...(popular.value?.items || [])];
      const seen = new Set([video.id]);
      return found.filter(v => !seen.has(v.id) && seen.add(v.id));
    },

    /* Followed channels are loaded 20 at a time, to protect the daily quota. */
    async subscriptions(subs, offset = 0) {
      const results = await Promise.allSettled(subs.slice(offset, offset + 20).map(s => this.channel(s.id)));
      const ok = results.filter(r => r.status === 'fulfilled' && r.value);
      if (!ok.length && results[0]?.status === 'rejected') throw results[0].reason;
      const items = ok.flatMap(r => r.value.items.slice(0, 8)).sort((a, b) => b.published.localeCompare(a.published));
      return { items, next: offset + 20 < subs.length ? offset + 20 : undefined };
    },

    /* Refreshes saved details older than 30 days; deletes them when they cannot be checked. */
    async refreshSaved() {
      const stale = Store.stale();
      const run = async (kind, ids, load) => {
        for (let i = 0; i < ids.length; i += 50) {
          const batch = ids.slice(i, i + 50), results = new Map();
          if (live()) {
            try {
              const found = new Map((await load(batch)).map(x => [x.id, x]));
              batch.forEach(id => results.set(id, found.get(id) || null));
            } catch (e) { /* offline or out of quota: results stay undefined */ }
          }
          Store.refresh(kind, batch, results);
        }
      };
      await run('videos', stale.videos, async batch => (await details(batch)).map(({ description, views, ...rest }) => rest));
      await run('channels', stale.channels, async batch => {
        const data = await call('channels', { part: 'snippet', id: batch.join(','), maxResults: 50 });
        return (data.items || []).map(c => ({ id: c.id, name: c.snippet.title, hue: hueOf(c.id) }));
      });
    },

    async comments(id, page) {
      const data = await call('commentThreads', { part: 'snippet,replies', videoId: id, maxResults: 20, order: 'relevance', textFormat: 'plainText', pageToken: page });
      const toComment = s => ({ author: s.authorDisplayName, text: s.textDisplay, published: s.publishedAt, hue: hueOf(s.authorDisplayName) });
      return {
        items: data.items.map(i => ({
          id: i.id, ...toComment(i.snippet.topLevelComment.snippet), replyCount: i.snippet.totalReplyCount || 0,
          replies: (i.replies?.comments || []).map(r => toComment(r.snippet)).reverse()
        })),
        next: data.nextPageToken
      };
    },

    async replies(parentId, page) {
      const data = await call('comments', { part: 'snippet', parentId, maxResults: 50, textFormat: 'plainText', pageToken: page });
      return { items: data.items.map(i => ({ author: i.snippet.authorDisplayName, text: i.snippet.textDisplay, published: i.snippet.publishedAt, hue: hueOf(i.snippet.authorDisplayName) })), next: data.nextPageToken };
    }
  };
  window.Api = Api;
})();
