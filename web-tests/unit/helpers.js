'use strict';
const fs = require('node:fs'), path = require('node:path'), vm = require('node:vm');
const WWW = path.resolve(__dirname, '../../app/src/main/assets/www/js');
const ShortsZero = require(path.join(WWW, 'shorts-zero.js'));

/* Loads the app's browser scripts into an isolated context with fake storage and network. */
function load({ stored, fetch } = {}) {
  const memory = new Map(stored ? [['yadavjiivid.v1', JSON.stringify(stored)]] : []);
  const localStorage = { getItem: k => (memory.has(k) ? memory.get(k) : null), setItem: (k, v) => memory.set(k, String(v)), removeItem: k => memory.delete(k) };
  const context = { localStorage, fetch, URL, URLSearchParams, ShortsZero, console };
  context.window = context;
  vm.createContext(context);
  for (const file of ['data.js', 'store.js', 'api.js']) vm.runInContext(fs.readFileSync(path.join(WWW, file), 'utf8'), context, { filename: file });
  return { ...context, memory, Store: context.window.Store, Api: context.window.Api, DEMO: context.window.DEMO };
}

const ID = n => ('video' + n).padEnd(11, 'x').slice(0, 11);
function resource(n, { duration = 'PT10M', width = 640, height = 360, title = 'Video ' + n, description = '', tags, published = '2026-01-01T00:00:00Z', broadcast = 'none' } = {}) {
  return { id: ID(n), snippet: { title, description, tags, channelId: 'UCmock', channelTitle: 'Mock', publishedAt: published, liveBroadcastContent: broadcast, thumbnails: {} },
    contentDetails: { duration }, statistics: { viewCount: '5' }, player: width ? { embedWidth: String(width), embedHeight: String(height) } : {} };
}
const SHORT = { duration: 'PT45S', width: 203, height: 360 };
const reply = (body, status = 200) => ({ ok: status < 400, status, json: async () => body });
module.exports = { ShortsZero, load, resource, reply, ID, SHORT, root: path.resolve(__dirname, '../..') };
