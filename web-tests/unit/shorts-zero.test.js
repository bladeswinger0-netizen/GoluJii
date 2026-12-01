'use strict';
const test = require('node:test'), assert = require('node:assert'), fs = require('node:fs'), path = require('node:path');
const { ShortsZero: Z, root } = require('./helpers');

const base = { seconds: 45, published: '2026-01-01T00:00:00Z', title: 'Clip' };
const cases = [
  ['vertical and short', { ...base, width: 203, height: 360 }, true],
  ['square and short', { ...base, width: 360, height: 360 }, true],
  ['vertical, exactly 180 s', { ...base, seconds: 180, width: 203, height: 360 }, true],
  ['vertical, 181 s', { ...base, seconds: 181, width: 203, height: 360 }, false],
  ['landscape short-duration video is kept', { ...base, width: 640, height: 360 }, false],
  ['landscape with #shorts is kept', { ...base, width: 640, height: 360, title: 'A #shorts story' }, false],
  ['duration alone is not evidence', { ...base }, false],
  ['one second, no other evidence', { ...base, seconds: 1 }, false],
  ['title tag, shape unknown', { ...base, title: 'Wow #Shorts' }, true],
  ['singular tag', { ...base, title: '#short clip' }, true],
  ['description tag', { ...base, description: 'x\n#shorts #fun' }, true],
  ['video tags list', { ...base, tags: ['cooking', '#Shorts'] }, true],
  ['plain "shorts" tag (clothing)', { ...base, tags: ['shorts'] }, false],
  ['word shorts without hashtag', { ...base, title: 'Best running shorts review' }, false],
  ['#shortstory is another word', { ...base, title: 'My #shortstory' }, false],
  ['hash inside a word', { ...base, title: 'C#shorts' }, false],
  ['long video mentioning #shorts', { ...base, seconds: 600, title: 'How #shorts work' }, false],
  ['live stream', { ...base, live: true, title: '#shorts live', width: 203, height: 360 }, false],
  ['old vertical video over 60 s is long-form', { ...base, seconds: 90, published: '2024-01-01T00:00:00Z', width: 203, height: 360 }, false],
  ['old vertical video up to 60 s', { ...base, seconds: 60, published: '2024-01-01T00:00:00Z', width: 203, height: 360 }, true],
  ['new vertical video at 90 s', { ...base, seconds: 90, width: 203, height: 360 }, true],
  ['unknown duration, vertical, untagged', { title: 'x', width: 203, height: 360 }, false],
  ['earlier decision true wins', { isShort: true }, true],
  ['earlier decision false wins', { ...base, isShort: false, title: '#shorts' }, false],
  ['nothing', null, false]
];
for (const [name, meta, expected] of cases) test('classify: ' + name, () => assert.strictEqual(Z.isShort(meta), expected));

test('filter keeps order, is idempotent and does not change the input', () => {
  const list = [{ id: 'a', isShort: false }, { id: 'b', isShort: true }, { id: 'c', seconds: 20, title: 'ok' }];
  const once = Z.filter(list);
  assert.deepStrictEqual(once.map(v => v.id), ['a', 'c']);
  assert.deepStrictEqual(Z.filter(once), once);
  assert.strictEqual(list.length, 3);
  assert.deepStrictEqual(Z.filter(undefined), []);
});

const rows = fs.readFileSync(path.join(root, 'shared/link-cases.tsv'), 'utf8').split('\n').filter(Boolean).map(l => l.split('\t'));
for (const [input, expected] of rows) {
  test('link: ' + input, () => {
    const link = Z.parseLink(input);
    const got = !link ? 'none' : link.kind === 'playlist' ? 'playlist:' + link.id : (link.fromShorts ? 'short:' : 'video:') + link.id;
    assert.strictEqual(got, expected);
  });
}

test('Shorts links become watch links', () => {
  assert.strictEqual(Z.toWatchUrl('https://youtube.com/shorts/dQw4w9WgXcQ?x=1'), 'https://www.youtube.com/watch?v=dQw4w9WgXcQ');
  assert.strictEqual(Z.toWatchUrl('https://youtube.com/shorts'), null);
  assert.strictEqual(Z.toWatchUrl('https://youtube.com/shorts/bad'), null);
  assert.strictEqual(Z.toWatchUrl('https://example.com/shorts/x'), 'https://example.com/shorts/x');
  assert.strictEqual(Z.toWatchUrl('https://youtu.be/dQw4w9WgXcQ'), 'https://youtu.be/dQw4w9WgXcQ');
});

test('finds a link inside shared text', () => {
  assert.strictEqual(Z.findLink('Look (https://youtube.com/shorts/dQw4w9WgXcQ).').id, 'dQw4w9WgXcQ');
  assert.strictEqual(Z.findLink('nothing here https://example.com'), null);
});
