'use strict';
const test = require('node:test'), assert = require('node:assert');
const { load } = require('./helpers');

test('0.2.0 data is kept and the old Shorts settings are dropped', () => {
  const { Store } = load({ stored: { shorts: true, shortMax: 180, apiKey: 'k', history: [{ id: 'abc', title: 'Old', seconds: 20 }], accent: 'mint' } });
  assert.strictEqual(Store.get('history').length, 1);
  assert.strictEqual(Store.get('accent'), 'mint');
  assert.strictEqual(Store.get('shorts'), undefined);
  assert.ok(!Store.export().includes('shortMax'));
});

test('imported data is rebuilt from known fields', () => {
  const { Store } = load({ stored: { apiKey: 'mine' } });
  Store.import(JSON.stringify({ apiKey: 'theirs', theme: '"><x', region: 'ZZ', evil: 1,
    history: [{ id: '"><img>', title: 'bad id' }, { id: 'ok1', thumb: 'javascript:x', seconds: 'NaN', onclick: 'x' }],
    playlists: [{ id: 'pl1', name: 'n', items: [null, { id: 'ok2' }] }, { id: 'pl2' }] }));
  assert.strictEqual(Store.get('apiKey'), 'mine');
  assert.strictEqual(Store.get('theme'), 'system'); assert.strictEqual(Store.get('region'), 'IN');
  assert.strictEqual(JSON.stringify(Store.get('history')), JSON.stringify([{ id: 'ok1', seconds: 0, at: 0 }]));
  assert.strictEqual(Store.get('playlists').length, 1); assert.strictEqual(Store.get('playlists')[0].items.length, 1);
  assert.throws(() => Store.import('[1]')); assert.throws(() => Store.import('{broken'));
});

test('saved statistics are dropped', () => {
  const { Store } = load({ stored: { history: [{ id: 'a', views: 9 }] } });
  assert.ok(!('views' in Store.get('history')[0]));
});

test('saving stamps the time; copying an old item keeps its age', () => {
  const { Store } = load();
  Store.toggle('later', { id: 'new' }); Store.toggle('liked', { id: 'old', at: 0 });
  assert.ok(Store.get('later')[0].at > 0); assert.strictEqual(Store.get('liked')[0].at, 0);
});

test('agreement is neither exported nor imported', () => {
  const { Store } = load();
  assert.ok(!Store.export().includes('accepted'));
  Store.import('{"accepted":99}'); assert.strictEqual(Store.get('accepted'), 0);
});

test('export never contains the API key', () => {
  assert.ok(!load({ stored: { apiKey: 'SECRET' } }).Store.export().includes('SECRET'));
});

test('incognito writes no history, search or resume point', () => {
  const { Store } = load({ stored: { incognito: true } });
  Store.remember({ id: 'a', channelId: 'c' }); Store.rememberSearch('x'); Store.setPosition('a', 100, 500);
  assert.strictEqual(Store.get('history').length + Store.get('searches').length + Store.get('positions').length + Store.get('signals').length, 0);
});

test('resume points: useful ones kept, finished ones removed', () => {
  const { Store } = load();
  Store.setPosition('a', 5, 500); assert.ok(!Store.position('a'));
  Store.setPosition('a', 100, 500); assert.strictEqual(Store.position('a').at, 100);
  Store.setPosition('a', 490, 500); assert.ok(!Store.position('a'));
});

test('playlists add, remove and delete', () => {
  const { Store } = load();
  const id = Store.createPlaylist('Mix');
  Store.setInPlaylist(id, { id: 'a' }, true); Store.setInPlaylist(id, { id: 'a' }, true);
  assert.strictEqual(Store.playlist(id).items.length, 1);
  Store.setInPlaylist(id, { id: 'a' }, false); assert.strictEqual(Store.playlist(id).items.length, 0);
  Store.deletePlaylist(id); assert.ok(!Store.playlist(id));
});
