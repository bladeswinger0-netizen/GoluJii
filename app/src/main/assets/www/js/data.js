/* Sample catalogue for demo mode. Every channel and video here is made up. */
(function () {
  const channels = [
    ['c1', 'Demo Kitchen', 32], ['c2', 'Demo Tech Desk', 215], ['c3', 'Demo Study Room', 265],
    ['c4', 'Demo Cricket Corner', 135], ['c5', 'Demo Music Box', 330], ['c6', 'Demo Travel Diary', 185]
  ];
  const rows = [
    // channel, title, seconds, category, views, days ago
    ['c1', 'Paneer butter masala at home', 742, 'Food', 184000, 3],
    ['c2', 'Speed up a slow laptop in 6 steps', 615, 'Tech', 92000, 8],
    ['c3', 'Indian polity: Fundamental Rights', 1860, 'Education', 411000, 40],
    ['c4', 'Cover drive practice drills', 508, 'Sports', 67000, 2],
    ['c5', 'Lo-fi evening mix for studying', 3605, 'Music', 920000, 120],
    ['c6', 'One day in Varanasi ghats', 934, 'Travel', 153000, 15],
    ['c2', 'MS Excel formulas for beginners', 1275, 'Education', 238000, 22],
    ['c1', '3 tiffin recipes under 15 minutes', 689, 'Food', 76000, 1],
    ['c3', 'Typing practice: reach 50 wpm', 820, 'Education', 54000, 11],
    ['c5', 'Flute and tabla morning session', 1490, 'Music', 31000, 6],
    ['c6', 'Azamgarh to Lucknow by road', 1103, 'Travel', 12000, 4],
    ['c4', 'Fielding warm up routine', 431, 'Sports', 8800, 9],
  ];
  const byId = Object.fromEntries(channels.map(([id, name, hue]) => [id, { id, name, hue }]));
  const videos = rows.map(([c, title, seconds, category, views, age], i) => ({
    id: 'd' + (i + 1), title, seconds, category, views,
    channelId: c, channel: byId[c].name, hue: (byId[c].hue + i * 17) % 360,
    published: new Date(Date.now() - age * 864e5).toISOString(),
    description: 'Sample entry for demo mode. Add your API key in Settings to browse and play real videos.',
    demo: true
  }));
  window.DEMO = { channels: byId, videos };
})();
