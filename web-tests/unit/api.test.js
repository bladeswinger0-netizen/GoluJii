'use strict';
const test = require('node:test'), assert = require('node:assert');
const { load, resource, reply, ID, SHORT } = require('./helpers');

/* A fake Data API holding two normal videos (one very short) and two Shorts. */
function youtube(overrides = {}) {
  const videos = [resource(1), resource(2, SHORT), resource(3, { duration: 'PT30S' }), resource(4, { duration: 'PT20S', width: 0, title: 'x #shorts' })];
  const calls = [];
  const fetch = async url => {
    const u = new URL(url), name = u.pathname.split('/').pop(), q = u.searchParams;
    calls.push({ name, q });
    if (overrides[name]) return overrides[name](q);
    if (name === 'videos') { const ids = q.get('id')?.split(','); return reply({ items: ids ? videos.filter(v => ids.includes(v.id)) : videos }); }
    if (name === 'search') return reply({ items: videos.map(v => ({ id: { videoId: v.id } })) });
    if (name === 'playlistItems') return reply({ items: videos.map(v => ({ contentDetails: { videoId: v.id } })) });
    if (name === 'channels') return reply({ items: [{ snippet: { title: 'Mock', thumbnails: {} }, statistics: {}, contentDetails: { relatedPlaylists: { uploads: 'UUmock' } } }] });
    if (name === 'playlists') return reply({ items: ['Recipes', 'My Shorts', 'Shorts', 'Clips #shorts', 'Film shorts festival'].map((title, i) => ({ id: 'PL' + i, snippet: { title, thumbnails: {} }, contentDetails: { itemCount: 2 } })) });
    return reply({ items: [] });
  };
  return { fetch, calls };
}
const live = fetch => load({ stored: { apiKey: 'k' }, fetch });
const ids = r => (r.items || r).map(v => v.id).join();
const NORMAL = [ID(1), ID(3)].join();

test('every video surface excludes Shorts and keeps ordinary short videos', async () => {
  const { Api } = live(youtube().fetch);
  assert.strictEqual(ids(await Api.home('All')), NORMAL, 'home');
  assert.strictEqual(ids(await Api.search('a')), NORMAL, 'search');
  assert.strictEqual(ids(await Api.channel('UCmock')), NORMAL, 'channel');
  assert.strictEqual(ids(await Api.playlist('PLabc')), NORMAL, 'playlist');
  assert.strictEqual(ids(await Api.subscriptions([{ id: 'UCmock' }])), NORMAL, 'subscriptions');
  assert.strictEqual(ids(await Api.related({ id: ID(1), channelId: 'UCmock' })), ID(3), 'related');
});

test('asks the API for the video shape', async () => {
  const y = youtube(); await live(y.fetch).Api.home('All');
  assert.match(y.calls[0].q.get('part'), /player/);
  assert.ok(Number(y.calls[0].q.get('maxHeight')) >= 72);
});

test('Shorts playlists are left out, other playlists stay', async () => {
  const res = await live(youtube().fetch).Api.channelPlaylists('UCmock');
  assert.strictEqual(res.items.map(p => p.title).join('|'), 'Recipes|Film shorts festival');
});

test('a page of only Shorts is followed by at most two more requests', async () => {
  let n = 0;
  const only = resource(2, SHORT);
  const { Api } = live(youtube({ videos: () => { n++; return reply({ items: [only], nextPageToken: 't' + n }); } }).fetch);
  const res = await Api.home('All');
  assert.strictEqual(res.items.length, 0); assert.strictEqual(n, 3); assert.strictEqual(res.next, 't3');
});

test('order of search results is preserved', async () => {
  const { Api } = live(youtube({ search: () => reply({ items: [ID(3), ID(1)].map(videoId => ({ id: { videoId } })) }) }).fetch);
  assert.strictEqual(ids(await Api.search('z')), [ID(3), ID(1)].join());
});

test('a search that is all Shorts spends only one search call', async () => {
  const y = youtube({ search: () => reply({ items: [{ id: { videoId: ID(2) } }], nextPageToken: 'n' }) });
  const res = await live(y.fetch).Api.search('x');
  assert.strictEqual(res.items.length, 0); assert.strictEqual(res.next, 'n');
  assert.strictEqual(y.calls.filter(c => c.name === 'search').length, 1);
});

test('followed channels load 20 at a time, all reachable', async () => {
  const { Api } = live(youtube().fetch);
  const subs = Array.from({ length: 45 }, (_, i) => ({ id: 'UC' + i }));
  assert.strictEqual((await Api.subscriptions(subs)).next, 20);
  assert.strictEqual((await Api.subscriptions(subs, 20)).next, 40);
  assert.strictEqual((await Api.subscriptions(subs, 40)).next, undefined);
});

const old = id => ({ id, title: 'Old title', channel: 'Old', thumb: 'https://i.ytimg.com/x.jpg', at: 1 });

test('old saved details are refreshed; removed videos are dropped; fresh ones untouched', async () => {
  const y = youtube();
  const app = load({ stored: { apiKey: 'k', history: [old(ID(1)), old('gone1234567'), { ...old(ID(3)), at: Date.now() }], playlists: [{ id: 'pl1', name: 'p', items: [old(ID(1))] }] }, fetch: y.fetch });
  await app.Api.refreshSaved();
  const history = app.Store.get('history');
  assert.strictEqual(history.map(v => v.id).join(), [ID(1), ID(3)].join());
  assert.strictEqual(history[0].title, 'Video 1'); assert.strictEqual(history[1].title, 'Old title');
  assert.ok(!('views' in history[0]) && history[0].at > 1);
  assert.strictEqual(app.Store.get('playlists')[0].items[0].title, 'Video 1');
  assert.strictEqual(app.Store.stale().videos.length, 0);
});

test('a refreshed video that is a Short is marked and so hidden', async () => {
  const app = load({ stored: { apiKey: 'k', later: [old(ID(2))] }, fetch: youtube().fetch });
  await app.Api.refreshSaved();
  assert.strictEqual(app.Store.get('later')[0].isShort, true);
});

for (const [name, key, fetch] of [['without a key', '', undefined], ['when offline', 'k', async () => { throw new Error('offline'); }]]) {
  test('old details are deleted ' + name + ', the saved ID is kept for later', async () => {
    const app = load({ stored: { apiKey: key, liked: [old(ID(1))], subs: [{ id: 'UCmock', name: 'Old', at: 1 }] }, fetch });
    await app.Api.refreshSaved();
    assert.strictEqual(JSON.stringify(app.Store.get('liked')), JSON.stringify([{ id: ID(1), title: 'Saved video', at: 0 }]));
    assert.strictEqual(app.Store.get('subs')[0].name, 'Saved channel');
    assert.strictEqual(app.Store.stale().videos.length, 1);
  });
}

test('expired cached responses are removed from storage at start', () => {
  const app = load();
  app.memory.set('yadavjiivid.public-cache.v1', JSON.stringify([['x', { at: 1, data: { secret: 'OLDDATA' } }]]));
  const fs = require('node:fs'), vm = require('node:vm'), path = require('node:path'), { root } = require('./helpers');
  vm.runInNewContext(fs.readFileSync(path.join(root, 'app/src/main/assets/www/js/api.js'), 'utf8'), { window: {}, localStorage: app.localStorage, Store: app.Store, ShortsZero: app.ShortsZero });
  assert.strictEqual(app.memory.get('yadavjiivid.public-cache.v1'), '[]');
});

test('quota error is explained', async () => {
  const { Api } = live(async () => reply({ error: { errors: [{ reason: 'quotaExceeded' }] } }, 403));
  await assert.rejects(Api.home('All'), /quota/);
});

test('responses are cached; key change clears; the key is not stored in the cache', async () => {
  const y = youtube(); const app = load({ stored: { apiKey: 'SECRETKEY123' }, fetch: y.fetch });
  await app.Api.home('All'); await app.Api.home('All');
  assert.strictEqual(y.calls.length, 1);
  assert.ok(!app.memory.get('yadavjiivid.public-cache.v1').includes('SECRETKEY123'));
  app.Api.clearCache(); await app.Api.home('All');
  assert.strictEqual(y.calls.length, 2);
});

test('incognito does not write the response cache', async () => {
  const app = load({ stored: { apiKey: 'k', incognito: true }, fetch: youtube().fetch });
  await app.Api.search('private');
  assert.ok(!app.memory.has('yadavjiivid.public-cache.v1'));
});

test('comments keep their continuation token and replies', async () => {
  const snippet = { authorDisplayName: 'A', textDisplay: 'hi #shorts', publishedAt: '2026-01-01T00:00:00Z' };
  const { Api } = live(youtube({ commentThreads: q => reply({ nextPageToken: q.get('pageToken') ? undefined : 'p2', items: [{ id: 't1', snippet: { totalReplyCount: 1, topLevelComment: { snippet } }, replies: { comments: [{ snippet }] } }] }) }).fetch);
  const first = await Api.comments(ID(1));
  assert.strictEqual(first.next, 'p2'); assert.strictEqual(first.items[0].replies.length, 1);
  assert.strictEqual(first.items[0].text, 'hi #shorts', 'comment text is never filtered');
  assert.strictEqual((await Api.comments(ID(1), 'p2')).next, undefined);
});

test('demo catalogue contains no Shorts', async () => {
  const { Api } = load();
  assert.strictEqual((await Api.home('All')).items.length, 12);
});
