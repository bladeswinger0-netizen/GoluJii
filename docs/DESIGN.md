# Design: "Marigold night"
- Colour: indigo-ink surfaces (`#0e0c1a` dark, `#f6f4fb` light) with a marigold-to-orange accent.
  Four other accents and a pure black option. All colours are tokens at the top of `styles.css`.
- Type: DM Sans, bundled in `assets/www/fonts`. Hindi and other scripts use the system font.
- Layout: frosted header, floating dock on phones, side rail from 800 px, large first video on Home,
  edge-to-edge player on phones.
- Artwork: `js/art.js` draws original shapes for entries without a thumbnail. Real thumbnails are
  shown unchanged.
- Motion: entrance on screen change, press feedback, loading placeholders. Off with reduced motion.
- Rule: nothing is drawn over the YouTube player. The glow sits behind it.
