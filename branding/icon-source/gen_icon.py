#!/usr/bin/env python3
"""AY+ VidPlay icon generator. One geometry, many outputs.

Canvas = Android adaptive-icon canvas, 108 x 108 dp. Safe zone = centre 66 dp.
Palette = "Marigold night" from docs/DESIGN.md.
"""
import math, os, sys
from playwright.sync_api import sync_playwright

OUT = sys.argv[1] if len(sys.argv) > 1 else "out"
os.makedirs(OUT, exist_ok=True)

# ---------- geometry ----------
W, H = 42.0, 50.0            # play triangle bbox
CX, CY = 54.0, 54.0
X0 = CX - W / 3.0            # centroid sits on canvas centre (optical centring)
X2 = X0 + W
Y0, Y1 = CY - H / 2, CY + H / 2
TL, BL, R = (X0, Y0), (X0, Y1), (X2, CY)
RAD = 6.8


def rounded_poly(pts, r):
    n = len(pts)
    segs = []
    for i in range(n):
        p0, p1, p2 = pts[i - 1], pts[i], pts[(i + 1) % n]
        v1 = (p0[0] - p1[0], p0[1] - p1[1]); v2 = (p2[0] - p1[0], p2[1] - p1[1])
        l1, l2 = math.hypot(*v1), math.hypot(*v2)
        u1 = (v1[0] / l1, v1[1] / l1); u2 = (v2[0] / l2, v2[1] / l2)
        ang = math.acos(max(-1, min(1, u1[0] * u2[0] + u1[1] * u2[1])))
        d = r / math.tan(ang / 2)
        a = (p1[0] + u1[0] * d, p1[1] + u1[1] * d)
        b = (p1[0] + u2[0] * d, p1[1] + u2[1] * d)
        cross = u1[0] * u2[1] - u1[1] * u2[0]
        sweep = 1 if cross < 0 else 0
        segs.append((a, b, sweep))
    d = "M%.3f %.3f" % segs[0][0]
    for i, (a, b, sw) in enumerate(segs):
        if i: d += " L%.3f %.3f" % a
        d += " A%.3f %.3f 0 0 %d %.3f %.3f" % (r, r, sw, b[0], b[1])
    return d + " Z"


TRI = rounded_poly([TL, BL, R], RAD)

# crease: slightly tilted fold from the left edge to the tip
YC = CY + 5.0
def line_y(x):
    return YC + (CY - YC) * (x - X0) / (X2 - X0)
UPPER = "M%.2f %.2f L%.2f %.2f L%.2f %.2f L%.2f %.2f Z" % (
    X0 - 20, line_y(X0 - 20), X2 + 20, line_y(X2 + 20), X2 + 20, Y0 - 20, X0 - 20, Y0 - 20)
CREASE = "M%.2f %.2f L%.2f %.2f" % (X0 + 1.2, line_y(X0 + 1.2), X2 - 3.6, line_y(X2 - 3.6))


def sparkle(cx, cy, L, c):
    return ("M%.3f %.3f Q%.3f %.3f %.3f %.3f Q%.3f %.3f %.3f %.3f "
            "Q%.3f %.3f %.3f %.3f Q%.3f %.3f %.3f %.3f Z") % (
        cx, cy - L, cx + c, cy - c, cx + L, cy, cx + c, cy + c, cx, cy + L,
        cx - c, cy + c, cx - L, cy, cx - c, cy - c, cx, cy - L)

PX, PY, PA, PT = 69.0, 32.0, 6.6, 3.5   # plus centre, half-arm, thickness
def plus_rects(fill):
    h = PT / 2
    return ('<rect x="%.2f" y="%.2f" width="%.2f" height="%.2f" rx="%.2f" fill="%s"/>'
            '<rect x="%.2f" y="%.2f" width="%.2f" height="%.2f" rx="%.2f" fill="%s"/>') % (
        PX - PA, PY - h, 2 * PA, PT, h, fill, PX - h, PY - PA, PT, 2 * PA, h, fill)

# ---------- svg parts ----------
DEFS_BG = """
<linearGradient id="bgl" x1="0.15" y1="0" x2="0.85" y2="1">
  <stop offset="0" stop-color="#2a2358"/><stop offset=".55" stop-color="#16122e"/><stop offset="1" stop-color="#0a0815"/>
</linearGradient>
<radialGradient id="glow" cx="56" cy="57" r="46" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#ff8a2e" stop-opacity=".78"/>
  <stop offset=".35" stop-color="#f0486a" stop-opacity=".34"/>
  <stop offset=".7" stop-color="#7b3cff" stop-opacity=".12"/>
  <stop offset="1" stop-color="#7b3cff" stop-opacity="0"/>
</radialGradient>
<radialGradient id="core" cx="58" cy="56" r="24" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#ffd25a" stop-opacity=".5"/><stop offset="1" stop-color="#ffb21e" stop-opacity="0"/>
</radialGradient>
<radialGradient id="vig" cx="54" cy="54" r="76" gradientUnits="userSpaceOnUse">
  <stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".55"/>
</radialGradient>
"""

BG = """
<rect width="108" height="108" fill="url(#bgl)"/>
<rect width="108" height="108" fill="url(#glow)"/>
<g fill="none" stroke="#ffc15a" transform="translate(%.2f %.2f)">
  <circle r="31" stroke-opacity=".13" stroke-width=".4"/>
  <circle r="42" stroke-opacity=".07" stroke-width=".35"/>
</g>
<rect width="108" height="108" fill="url(#core)"/>
<rect width="108" height="108" fill="url(#vig)"/>
""" % (CX + 2, CY)


DEFS_FG = f"""
<linearGradient id="lo" x1="{X0}" y1="{Y1}" x2="{X2}" y2="{Y0}" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#ff5f48"/><stop offset=".55" stop-color="#ff8a33"/><stop offset="1" stop-color="#ffa224"/>
</linearGradient>
<linearGradient id="up" x1="{X0}" y1="{Y0}" x2="{X2}" y2="{CY+3}" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#ffe680"/><stop offset=".55" stop-color="#ffc233"/><stop offset="1" stop-color="#ffab1f"/>
</linearGradient>
<linearGradient id="hi" x1="{X0}" y1="{Y0}" x2="{X0+W*0.8}" y2="{CY+8}" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#ffffff" stop-opacity=".95"/><stop offset=".5" stop-color="#fff6cf" stop-opacity=".25"/><stop offset="1" stop-color="#fff6cf" stop-opacity="0"/>
</linearGradient>
<linearGradient id="sh" x1="0" y1="{Y1}" x2="{X2}" y2="{Y1-14}" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#7a1a2a" stop-opacity=".55"/><stop offset="1" stop-color="#7a1a2a" stop-opacity="0"/>
</linearGradient>
<radialGradient id="gloss" cx="{X0+9}" cy="{Y0+8}" r="22" gradientUnits="userSpaceOnUse">
  <stop offset="0" stop-color="#fff" stop-opacity=".5"/><stop offset="1" stop-color="#fff" stop-opacity="0"/>
</radialGradient>
<linearGradient id="spk2" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fffdf2"/><stop offset="1" stop-color="#ffd978"/></linearGradient>
<clipPath id="tri"><path d="{TRI}"/></clipPath>
<filter id="b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="b2" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="6"/></filter>
<filter id="b3" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation="2.2"/></filter>
"""

FG = f"""
<g>
  <path d="{TRI}" fill="#ff6a3d" opacity=".6" filter="url(#b2)" transform="translate(0 2)"/>
  <path d="{TRI}" fill="#05030d" opacity=".6" filter="url(#b1)" transform="translate(1.4 3.6)"/>
  <path d="{TRI}" fill="url(#lo)"/>
  <g clip-path="url(#tri)">
    <path d="{UPPER}" fill="url(#up)"/>
    <rect x="{X0-2}" y="{Y0-2}" width="{W+4}" height="{H+4}" fill="url(#gloss)"/>
    <path d="{CREASE}" stroke="#a83a12" stroke-opacity=".30" stroke-width="1" stroke-linecap="round" fill="none" transform="translate(0 .8)"/>
    <path d="{CREASE}" stroke="#fff6d8" stroke-opacity=".6" stroke-width=".5" stroke-linecap="round" fill="none"/>
    <path d="{TRI}" fill="none" stroke="url(#sh)" stroke-width="2.6"/>
    <path d="{TRI}" fill="none" stroke="url(#hi)" stroke-width="1.1"/>
  </g>
  <g filter="url(#b3)" opacity=".85">{plus_rects("#ffc94a")}</g>
  <g>{plus_rects("url(#spk2)")}</g>
</g>
"""

MONO = f"""
<g fill="#fff">
  <path d="{TRI}"/>
  {plus_rects("#fff")}
</g>
"""


def svg(inner, defs="", vb="0 0 108 108", size=108, clip=None):
    clipdef, clipattr = "", ""
    if clip == "squircle":
        clipdef = '<clipPath id="mask"><rect x="18" y="18" width="72" height="72" rx="17"/></clipPath>'
        clipattr = ' clip-path="url(#mask)"'
    elif clip == "circle":
        clipdef = '<clipPath id="mask"><circle cx="54" cy="54" r="36"/></clipPath>'
        clipattr = ' clip-path="url(#mask)"'
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{vb}">'
            f'<defs>{defs}{clipdef}</defs><g{clipattr}>{inner}</g></svg>')


FULL_DEFS = DEFS_BG + DEFS_FG
variants = {
    "background": svg(BG, DEFS_BG),
    "foreground": svg(FG, DEFS_FG),
    "monochrome": svg(MONO),
    "composite": svg(BG + FG, FULL_DEFS),
    "legacy": svg(BG + FG, FULL_DEFS, vb="18 18 72 72", clip="squircle"),
    "legacy_round": svg(BG + FG, FULL_DEFS, vb="18 18 72 72", clip="circle"),
    "store": svg(BG + FG, FULL_DEFS, vb="18 18 72 72"),
}
for k, v in variants.items():
    open(f"{OUT}/{k}.svg", "w").write(v)
print("svg written", list(variants))
