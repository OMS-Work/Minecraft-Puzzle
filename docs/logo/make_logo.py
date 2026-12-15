#!/usr/bin/env python3
# Puzzle — Minecraft 1.21.1 mod loader
# Copyright (C) 2026 OMS Work!
# SPDX-License-Identifier: AGPL-3.0-or-later
# WIP / experimental: this project is incomplete; do not use for daily play.
# Commercial license: see COMMERCIAL.md.
#
# make_logo.py — regenerates Puzzle's minimalist, transparent logo assets.
#
# Design:
#   icon     — 11x11 pixel grid: one solid-green jigsaw piece with a socket
#              on the top/left and a tab on the bottom/right
#   wordmark — "PUZZLE." in Minecrafter, dark/off-white, with a grass-green
#              square period as the only accent
#   style    — transparent background, flat colour, no outlines, gradients,
#              textures or drop shadows
#
# Requirements: Python 3 with Pillow + numpy. Minecrafter is fetched on demand
# from cdnfonts; the font itself is not redistributed in this repository and
# every distributed asset has the glyphs flattened to pixels / vector paths.
#
# Usage:  python3 docs/logo/make_logo.py

import os
import sys
import urllib.request

import numpy as np
from PIL import Image, ImageDraw, ImageFont

FONT_DIR = os.path.join(os.environ.get("TMPDIR", "/tmp"), "puzzle-logo-fonts")
FONT_URLS = {
    "Minecrafter.woff": "https://fonts.cdnfonts.com/s/118846/Minecrafter-MA3Dw.woff",
}

OUT = os.path.dirname(os.path.abspath(__file__))

# Canvas and layout (all values are in output pixels).
CANVAS_W, CANVAS_H = 1600, 360
ICON_CELL = 21
WORD_CELL = 21
ICON_GAP = 60
DOT_CELLS = 2
DOT_GAP = 2 * WORD_CELL

# Colours. The icon is shared by both lockups and uses a single solid colour.
GRASS = (95, 174, 61, 255)          # #5FAE3D
WORD_DARK = (24, 28, 25, 255)       # #181C19
WORD_WHITE = (245, 245, 240, 255)   # #F5F5F0
DOT_ON_LIGHT = (78, 158, 52, 255)   # #4E9E34
DOT_ON_DARK = (120, 209, 90, 255)   # #78D15A

# Light/dark UI backgrounds used only by the preview sheet.
PREVIEW_LIGHT = (250, 250, 248)
PREVIEW_DARK = (18, 20, 18)


def ensure_fonts():
    os.makedirs(FONT_DIR, exist_ok=True)
    for name, url in FONT_URLS.items():
        path = os.path.join(FONT_DIR, name)
        if os.path.exists(path) and os.path.getsize(path) > 1000:
            continue
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
            with urllib.request.urlopen(req, timeout=30) as r, open(path, "wb") as f:
                f.write(r.read())
            print(f"downloaded {name} ({os.path.getsize(path)} bytes)")
        except Exception as e:
            print(f"font download failed for {name}: {e}", file=sys.stderr)
            raise


def text_mask(text, font, size, thresh):
    """Bitmap of text, thresholded to its native pixel grid, trimmed."""
    f = ImageFont.truetype(font, size)
    im = Image.new("L", (size * len(text) + 160, size * 4), 0)
    ImageDraw.Draw(im).text((20, 20), text, font=f, fill=255)
    a = np.array(im) > thresh
    ys, xs = np.where(a)
    return a[ys.min():ys.max() + 1, xs.min():xs.max() + 1]


def word_mask():
    return text_mask("PUZZLE", os.path.join(FONT_DIR, "Minecrafter.woff"), 16, 110)


def icon_mask():
    """11x11 jigsaw piece: sockets on top/left, tabs on bottom/right."""
    m = np.zeros((11, 11), bool)
    m[0:9, 0:9] = True        # 9x9 body
    m[0:2, 3:6] = False       # top socket
    m[3:6, 0:2] = False       # left socket
    m[9:11, 3:6] = True       # bottom tab
    m[3:6, 9:11] = True       # right tab
    return m


def upscale(mask, cell):
    return np.repeat(np.repeat(mask, cell, axis=0), cell, axis=1)


def colorize(mask, color):
    rgba = np.zeros(mask.shape + (4,), np.uint8)
    rgba[mask] = color
    return rgba


def over(dst, src):
    d = dst.astype(np.float32) / 255.0
    s = src.astype(np.float32) / 255.0
    sa = s[..., 3:4]
    da = d[..., 3:4]
    oa = sa + da * (1.0 - sa)
    rgb = (s[..., :3] * sa + d[..., :3] * da * (1.0 - sa)) / np.maximum(oa, 1e-6)
    return np.clip(np.concatenate([rgb, oa], axis=-1) * 255.0 + 0.5, 0, 255).astype(np.uint8)


def blit(canvas, layer, x, y):
    h, w = layer.shape[:2]
    canvas[y:y + h, x:x + w] = over(canvas[y:y + h, x:x + w], layer)


def layout():
    """Return the shared placement for icon, wordmark and period."""
    icon_w = icon_mask().shape[1] * ICON_CELL
    icon_h = icon_mask().shape[0] * ICON_CELL
    word_h, word_w = word_mask().shape
    word_w *= WORD_CELL
    word_h *= WORD_CELL
    dot_side = DOT_CELLS * WORD_CELL

    content_w = icon_w + ICON_GAP + word_w + DOT_GAP + dot_side
    content_h = max(icon_h, word_h)
    x0 = (CANVAS_W - content_w) // 2
    y0 = (CANVAS_H - content_h) // 2
    word_x = x0 + icon_w + ICON_GAP
    return {
        "icon": (x0, y0, icon_w, icon_h),
        "word": (word_x, y0, word_w, word_h),
        "dot": (word_x + word_w + DOT_GAP, y0 + word_h - dot_side, dot_side, dot_side),
    }


def render_lockup(word_color, dot_color):
    pos = layout()
    canvas = np.zeros((CANVAS_H, CANVAS_W, 4), np.uint8)

    ix, iy, _, _ = pos["icon"]
    blit(canvas, colorize(upscale(icon_mask(), ICON_CELL), GRASS), ix, iy)

    wx, wy, _, _ = pos["word"]
    blit(canvas, colorize(upscale(word_mask(), WORD_CELL), word_color), wx, wy)

    dx, dy, dot_w, dot_h = pos["dot"]
    dot_mask = np.ones((dot_h // WORD_CELL, dot_w // WORD_CELL), bool)
    blit(canvas, colorize(upscale(dot_mask, WORD_CELL), dot_color), dx, dy)
    return canvas


def render_mark(canvas_side, cell):
    icon = np.zeros((11 * cell, 11 * cell, 4), np.uint8)
    blit(icon, colorize(upscale(icon_mask(), cell), GRASS), 0, 0)
    out = np.zeros((canvas_side, canvas_side, 4), np.uint8)
    x = (canvas_side - icon.shape[1]) // 2
    y = (canvas_side - icon.shape[0]) // 2
    blit(out, icon, x, y)
    return out


def mask_runs(mask):
    """Yield (x, y, width) horizontal runs of True pixels."""
    h, w = mask.shape
    for y in range(h):
        x = 0
        while x < w:
            if not mask[y, x]:
                x += 1
                continue
            x0 = x
            while x < w and mask[y, x]:
                x += 1
            yield x0, y, x - x0


def svg_path(mask, cell, ox, oy):
    parts = []
    for x, y, run in mask_runs(mask):
        parts.append(f"M{ox + x * cell} {oy + y * cell}h{run * cell}v{cell}h{-run * cell}z")
    return "".join(parts)


def write_svg(path, word_color, dot_color):
    pos = layout()
    ix, iy, _, _ = pos["icon"]
    wx, wy, _, _ = pos["word"]
    dx, dy, dw, dh = pos["dot"]
    word = word_mask()
    icon = icon_mask()
    dot = np.ones((dh // WORD_CELL, dw // WORD_CELL), bool)
    fills = {
        "grass": "#%02x%02x%02x" % GRASS[:3],
        "word": "#%02x%02x%02x" % word_color[:3],
        "dot": "#%02x%02x%02x" % dot_color[:3],
    }
    svg = f'''<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="{CANVAS_W}" height="{CANVAS_H}" viewBox="0 0 {CANVAS_W} {CANVAS_H}" role="img" aria-label="Puzzle — Minecraft mod loader">
  <title>Puzzle — Minecraft mod loader</title>
  <g shape-rendering="crispEdges">
    <path fill="{fills['grass']}" d="{svg_path(icon, ICON_CELL, ix, iy)}"/>
    <path fill="{fills['word']}" d="{svg_path(word, WORD_CELL, wx, wy)}"/>
    <path fill="{fills['dot']}" d="{svg_path(dot, WORD_CELL, dx, dy)}"/>
  </g>
</svg>
'''
    with open(path, "w", encoding="utf-8") as f:
        f.write(svg)


def write_preview(light_lockup, dark_lockup):
    out = np.zeros((CANVAS_H * 2, CANVAS_W, 3), np.uint8)
    out[:CANVAS_H, :, :] = PREVIEW_LIGHT
    out[CANVAS_H:, :, :] = PREVIEW_DARK

    def put(y_off, lockup):
        bg = np.zeros((CANVAS_H, CANVAS_W, 4), np.uint8)
        bg[..., :3] = out[y_off:y_off + CANVAS_H]
        bg[..., 3] = 255
        merged = over(bg, lockup)
        out[y_off:y_off + CANVAS_H] = merged[..., :3]

    put(0, light_lockup)
    put(CANVAS_H, dark_lockup)
    Image.fromarray(out).save(os.path.join(OUT, "puzzle-logo-preview.png"))


def main():
    ensure_fonts()

    light_lockup = render_lockup(WORD_DARK, DOT_ON_LIGHT)
    dark_lockup = render_lockup(WORD_WHITE, DOT_ON_DARK)

    Image.fromarray(light_lockup).save(os.path.join(OUT, "puzzle-logo-light.png"), optimize=True)
    Image.fromarray(dark_lockup).save(os.path.join(OUT, "puzzle-logo-dark.png"), optimize=True)
    Image.fromarray(render_mark(512, 44)).save(os.path.join(OUT, "puzzle-mark.png"), optimize=True)
    Image.fromarray(render_mark(256, 22)).save(os.path.join(OUT, "puzzle-favicon.png"), optimize=True)

    write_svg(os.path.join(OUT, "puzzle-logo-light.svg"), WORD_DARK, DOT_ON_LIGHT)
    write_svg(os.path.join(OUT, "puzzle-logo-dark.svg"), WORD_WHITE, DOT_ON_DARK)
    write_preview(light_lockup, dark_lockup)
    print("all done")


if __name__ == "__main__":
    main()
