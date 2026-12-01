/* Original geometric artwork for entries without a thumbnail (the demo catalogue and saved links). */
(function () {
  // Shapes sit on a 320×180 stage. `a`, `b`, `c` are light, mid and deep tones of the entry's hue.
  const SCENES = {
    Food: (a, b, c) => `<ellipse cx="220" cy="150" rx="120" ry="26" fill="${c}" opacity=".6"/><circle cx="222" cy="92" r="70" fill="${b}"/><circle cx="222" cy="92" r="52" fill="${c}"/><circle cx="222" cy="92" r="34" fill="${a}"/><path d="M62 38q22 22 0 44t0 44M98 26q22 22 0 44t0 44" fill="none" stroke="${a}" stroke-width="7" stroke-linecap="round" opacity=".7"/>`,
    Tech: (a, b, c) => `<g fill="none" stroke="${b}" stroke-width="2" opacity=".7"><path d="M0 44h96l30 30h60M0 138h70l34-34h58M320 30h-64l-26 26v38M320 150h-90l-22-22"/></g><rect x="150" y="48" width="104" height="84" rx="16" fill="${c}" stroke="${a}" stroke-width="3"/><rect x="176" y="70" width="52" height="40" rx="8" fill="${a}"/><g fill="${a}"><circle cx="96" cy="44" r="6"/><circle cx="104" cy="104" r="6"/><circle cx="208" cy="128" r="6"/></g>`,
    Education: (a, b, c) => `<circle cx="236" cy="54" r="30" fill="${a}"/><path d="M60 142V70q54-22 100 10 46-32 100-10v72q-54-18-100 10-46-28-100-10z" fill="${b}"/><path d="M160 80v72M82 90q30-6 54 8M82 112q30-6 54 8M184 98q24-14 54-8M184 120q24-14 54-8" fill="none" stroke="${c}" stroke-width="5" stroke-linecap="round"/>`,
    Sports: (a, b, c) => `<ellipse cx="160" cy="190" rx="230" ry="80" fill="${c}"/><ellipse cx="160" cy="190" rx="150" ry="48" fill="none" stroke="${b}" stroke-width="4"/><path d="M52 128Q120 6 246 64" fill="none" stroke="${a}" stroke-width="4" stroke-dasharray="2 12" stroke-linecap="round"/><circle cx="246" cy="64" r="22" fill="${a}"/><path d="M232 50q20 14 8 34" fill="none" stroke="${c}" stroke-width="3"/>`,
    Music: (a, b, c) => `<circle cx="224" cy="90" r="74" fill="${c}"/><g fill="none" stroke="${b}" stroke-width="2"><circle cx="224" cy="90" r="60"/><circle cx="224" cy="90" r="46"/></g><circle cx="224" cy="90" r="24" fill="${a}"/><circle cx="224" cy="90" r="5" fill="${c}"/><g stroke="${a}" stroke-width="9" stroke-linecap="round"><path d="M30 80v22M48 62v58M66 44v94M84 70v42M102 54v74M120 82v18"/></g>`,
    Travel: (a, b, c) => `<circle cx="214" cy="62" r="34" fill="${a}"/><path d="M0 140l76-70 52 46 50-34 142 72v30H0z" fill="${b}"/><path d="M0 164q80-34 170-12t150-8v36H0z" fill="${c}"/><path d="M150 180q-24-24 12-34t10-30" fill="none" stroke="${a}" stroke-width="4" stroke-dasharray="8 8" stroke-linecap="round"/>`,
    Other: (a, b, c) => `<circle cx="226" cy="80" r="86" fill="${c}"/><circle cx="226" cy="80" r="54" fill="${b}"/><path d="M206 52l50 28-50 28z" fill="${a}"/>`
  };
  window.Art = Object.freeze({
    draw(entry) {
      const h = (Number(entry.hue) || 0) % 360;
      const tone = (shift, s, l) => `hsl(${(h + shift) % 360} ${s}% ${l}%)`;
      const scene = SCENES[Object.hasOwn(SCENES, entry.category) ? entry.category : 'Other'];
      return `<span class="art" style="--h:${h}" aria-hidden="true"><svg viewBox="0 0 320 180" preserveAspectRatio="xMidYMid slice">${scene(tone(38, 95, 72), tone(8, 62, 48), tone(-18, 58, 20))}</svg></span>`;
    }
  });
})();
