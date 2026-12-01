/*
 * Shorts Zero: the single place that decides what a Short is and keeps Shorts out of AY+ VidPlay.
 * No dependencies. Loads in the browser (window.ShortsZero) and in Node (require) for tests.
 * It has no on/off switch on purpose.
 */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory();
  else root.ShortsZero = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  const MAX_SECONDS = 180;
  /* Uploads from before this date count as Shorts only up to 60 s (YouTube Help 15424877). */
  const THREE_MINUTE_ERA = Date.parse('2024-10-15T00:00:00Z');
  const HASHTAG = /(^|[^\p{L}\p{N}_])#shorts?(?![\p{L}\p{N}_])/iu;
  const VIDEO_ID = /^[A-Za-z0-9_-]{11}$/;
  const PLAYLIST_ID = /^(PL|UU|OL|FL)[A-Za-z0-9_-]{10,62}$/;

  /*
   * True only on positive evidence. A short duration alone is never enough.
   * meta: { isShort?, live?, seconds?, published?, width?, height?, title?, description?, tags? }
   */
  function isShort(meta) {
    if (!meta) return false;
    if (typeof meta.isShort === 'boolean') return meta.isShort;   // decided earlier from full metadata
    if (meta.live) return false;
    const seconds = Number(meta.seconds) || 0;
    if (seconds > MAX_SECONDS) return false;
    const published = Date.parse(meta.published || '');
    if (published < THREE_MINUTE_ERA && seconds > 60) return false;   // NaN compares false
    const width = Number(meta.width) || 0, height = Number(meta.height) || 0;
    if (width > 0 && height > 0 && seconds > 0) return height >= width;   // square or vertical
    const tagged = Array.isArray(meta.tags) && meta.tags.some(t => /^#shorts?$/i.test(String(t).trim()));
    return tagged || HASHTAG.test(meta.title || '') || HASHTAG.test(meta.description || '');
  }

  /* Idempotent: filtering a filtered list returns the same items. */
  const filter = list => (Array.isArray(list) ? list.filter(item => !isShort(item)) : []);

  function toUrl(text) {
    const raw = String(text || '').trim();
    if (!raw || /\s/.test(raw)) return null;
    if (/^[a-z][a-z0-9+.-]*:/i.test(raw) && !/^https?:\/\//i.test(raw)) return null;
    try { return new URL(/^https?:\/\//i.test(raw) ? raw : 'https://' + raw); } catch (e) { return null; }
  }

  /* Returns {kind:'video', id, fromShorts} | {kind:'playlist', id} | null. */
  function parseLink(text) {
    const url = toUrl(text);
    if (!url || url.username || url.password || url.port) return null;
    const host = url.hostname.toLowerCase().replace(/^(www|m|music)\./, '');
    const parts = url.pathname.split('/').filter(Boolean);
    let id = null, fromShorts = false;
    if (host === 'youtu.be') id = parts[0];
    else if (host === 'youtube.com' || host === 'youtube-nocookie.com') {
      if (parts[0] === 'watch') id = url.searchParams.get('v');
      else if (['shorts', 'embed', 'live', 'v'].includes(parts[0])) { id = parts[1]; fromShorts = parts[0] === 'shorts'; }
      else if (parts[0] === 'playlist') {
        const list = url.searchParams.get('list') || '';
        return PLAYLIST_ID.test(list) ? { kind: 'playlist', id: list } : null;
      }
    } else return null;
    return VIDEO_ID.test(id || '') ? { kind: 'video', id, fromShorts } : null;
  }

  /* First YouTube link inside shared text such as "Look at this https://youtu.be/…". */
  function findLink(text) {
    for (const word of String(text || '').slice(0, 4000).split(/\s+/)) {
      const link = parseLink(word.replace(/^[(<"']+|[)>"'.,!?]+$/g, ''));
      if (link) return link;
    }
    return null;
  }

  const watchUrl = id => 'https://www.youtube.com/watch?v=' + id;

  /* A Shorts URL becomes a normal watch URL; one without a valid ID becomes null. Other URLs pass through. */
  function toWatchUrl(href) {
    const url = toUrl(href);
    if (!url || !isShortsUrl(href)) return href;
    const link = parseLink(href);
    return link ? watchUrl(link.id) : null;
  }

  function isShortsUrl(href) {
    const url = toUrl(href);
    if (!url) return false;
    const host = url.hostname.toLowerCase().replace(/^(www|m|music)\./, '');
    return (host === 'youtube.com' || host === 'youtube-nocookie.com') && /^\/shorts(\/|$)/i.test(url.pathname);
  }

  /* Second line of defence on rendered nodes. Only touches flagged cards and Shorts links. */
  function sweep(node) {
    if (!node || node.nodeType !== 1) return;
    const each = (selector, fn) => { if (node.matches(selector)) fn(node); node.querySelectorAll(selector).forEach(fn); };
    each('[data-short="true"]', el => el.remove());
    each('a[href]', a => {
      const href = a.getAttribute('href');
      if (/^#shorts(-|$)/.test(href)) a.remove();
      else if (/^(https?:)?\/\//i.test(href) && isShortsUrl(href.replace(/^\/\//, 'https://'))) {
        const safe = toWatchUrl(href.replace(/^\/\//, 'https://'));
        if (safe) a.setAttribute('href', safe); else a.removeAttribute('href');
      }
    });
  }

  /* Watches one container, batches added nodes, and sweeps each batch once. Returns a stop function. */
  function guard(container, delay = 50) {
    const pending = new Set();
    let timer = null;
    const flush = () => { timer = null; const batch = [...pending]; pending.clear(); batch.forEach(n => { if (n.isConnected) sweep(n); }); };
    const observer = new MutationObserver(records => {
      for (const record of records) {
        if (record.type === 'attributes') pending.add(record.target);
        else record.addedNodes.forEach(n => { if (n.nodeType === 1) pending.add(n); });
      }
      if (pending.size && timer === null) timer = setTimeout(flush, delay);
    });
    observer.observe(container, { childList: true, subtree: true, attributes: true, attributeFilter: ['href', 'data-short'] });
    sweep(container);
    return () => { observer.disconnect(); clearTimeout(timer); pending.clear(); };
  }

  return Object.freeze({ MAX_SECONDS, isShort, filter, parseLink, findLink, toWatchUrl, isShortsUrl, watchUrl, sweep, guard });
});
