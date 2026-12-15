#!/usr/bin/env python3
# Puzzle — Minecraft 1.21.1 mod loader
# Copyright (C) 2026 OMS Work!
# SPDX-License-Identifier: AGPL-3.0-or-later
# WIP / experimental: this project is incomplete; do not use for daily play.
# Commercial license: see COMMERCIAL.md.
#
# make_logo.py — regenerates the Puzzle logo assets in docs/logo/.
# Requirements: Python 3 with Pillow + numpy. Fonts are downloaded on demand
# (Minecrafter / Minecraftia from fonts.cdnfonts.com; rendered text uses these
# pixel fonts, the font files themselves are not redistributed).
# Chinese banner lines use the macOS system font "Hiragino Sans GB" when present,
# and fall back to English-only lines otherwise.
#
# Usage:  python3 docs/logo/make_logo.py

import os
import sys
import urllib.request

import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

FONT_DIR = os.path.join(os.environ.get("TMPDIR", "/tmp"), "puzzle-logo-fonts")
FONT_URLS = {
    "Minecrafter.woff": "https://fonts.cdnfonts.com/s/118846/Minecrafter-MA3Dw.woff",
    "Minecraftia.woff": "https://fonts.cdnfonts.com/s/31977/Minecraftia.woff",
}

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

ensure_fonts()
FONT_MC = os.path.join(FONT_DIR, "Minecrafter.woff")
FONT_UI = os.path.join(FONT_DIR, "Minecraftia.woff")

OUT = os.path.dirname(os.path.abspath(__file__))
ZH_FONT = "/System/Library/Fonts/Hiragino Sans GB.ttc"

import numpy as np



def hexrgb(h):
    h = h.lstrip("#"); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))

def ink(text, font, size, thresh=110):
    f = ImageFont.truetype(font, size)
    im = Image.new("L", (size*len(text)+120, size*4), 0)
    ImageDraw.Draw(im).text((16, 16), text, font=f, fill=255)
    a = np.array(im) > thresh
    ys, xs = np.where(a)
    return a[ys.min():ys.max()+1, xs.min():xs.max()+1]

def upscale(m, u):
    return np.repeat(np.repeat(m, u, axis=0), u, axis=1)

def shift(m, dx, dy):
    out = np.zeros_like(m); h, w = m.shape
    xs_src = slice(max(0, -dx), min(w, w - dx)); ys_src = slice(max(0, -dy), min(h, h - dy))
    xs_dst = slice(max(0, dx), min(w, w + dx)); ys_dst = slice(max(0, dy), min(h, h + dy))
    out[ys_dst, xs_dst] = m[ys_src, xs_src]
    return out

def dilate8(m):
    out = np.zeros_like(m)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            out |= shift(m, dx, dy)
    return out

def fill(mask, color, alpha=255):
    rgba = np.zeros(mask.shape + (4,), np.uint8)
    rgba[mask, 0] = color[0]; rgba[mask, 1] = color[1]; rgba[mask, 2] = color[2]; rgba[mask, 3] = alpha
    return rgba

def over(dst, src):
    d = dst.astype(np.float32) / 255.0; s = src.astype(np.float32) / 255.0
    sa = s[..., 3:4]; da = d[..., 3:4]
    oa = sa + da * (1 - sa)
    rgb = (s[..., :3] * sa + d[..., :3] * da * (1 - sa)) / np.maximum(oa, 1e-6)
    out = np.concatenate([rgb, oa], axis=-1)
    return np.clip(out * 255.0 + 0.5, 0, 255).astype(np.uint8)

def trim(rgba):
    a = rgba[..., 3] > 0
    ys, xs = np.where(a)
    return rgba[ys.min():ys.max()+1, xs.min():xs.max()+1]

def h3(x, y, seed=0):
    return (x * 73856093 ^ y * 19349663 ^ seed * 83492791) & 0xFFFF

# ================= ICON (pixel-grid, 24 + 4 pad cells, upscaled by u) =================
def icon_cells():
    G = 24
    def in_shape(x, y):
        if (x-10)**2 + (y-2)**2 <= 3.3**2: return False   # top socket
        if (x-2)**2 + (y-10)**2 <= 3.3**2: return False   # left socket
        if 2 <= x <= 18 and 2 <= y <= 18: return True      # body
        if 8.2 <= x <= 11.8 and 17.8 <= y <= 19.6: return True
        if (x-10)**2 + (y-19.0)**2 <= 3.2**2: return True  # bottom knob
        if 17.8 <= x <= 19.6 and 8.2 <= y <= 11.8: return True
        if (x-19.0)**2 + (y-10)**2 <= 3.2**2: return True  # right knob
        return False
    S = 12
    m = np.zeros((G, G), bool)
    for j in range(G):
        for i in range(G):
            cov = 0
            for sy in range(S):
                for sx in range(S):
                    if in_shape(i + (sx+0.5)/S, j + (sy+0.5)/S): cov += 1
            m[j, i] = cov * 2 >= S*S
    P = 4
    M = np.zeros((G + 2*P, G + 2*P), bool)
    M[P:P+G, P:P+G] = m
    return m, M

def render_icon(u=16, with_shadow=True):
    m, M = icon_cells()
    P = 4
    H, W = M.shape
    E1 = shift(M, 1, 1); E2 = shift(M, 2, 2); E3 = shift(M, 3, 3)
    U = M | E1 | E2 | E3
    O = dilate8(U) & ~U
    Y, X = np.indices((H, W))
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    rgb[O] = hexrgb("#0c130a"); alpha[O] = 255
    for E, col in ((E3, "#2b1c0e"), (E2, "#3c2714"), (E1, "#513319")):
        mask = E & ~M
        rgb[mask] = hexrgb(col); alpha[mask] = 255
    jag = [0, 1, 2, 1, 0, 2, 1, 0, 2, 2, 1, 0, 1, 2, 2, 0, 1, 2, 1, 0, 2, 1, 0, 1]
    def is_grass(x, y):
        return y <= 8 + jag[x % len(jag)]
    g_base, g_light, g_dark, g_fringe = [hexrgb(c) for c in ("#65a53e", "#97d65f", "#4b8530", "#3a6d26")]
    d_base, d_light, d_dark, d_deep = [hexrgb(c) for c in ("#8b5a33", "#a16c40", "#6f4626", "#59371d")]
    face = M.copy()
    for y in range(H):
        for x in range(W):
            if not face[y, x]: continue
            if is_grass(x, y):
                r = h3(x, y, 1) % 10
                c = g_light if r <= 1 else (g_dark if r <= 3 else g_base)
                if not is_grass(x, y+1): c = g_fringe
                rgb[y, x] = c
            else:
                r = h3(x, y, 2) % 13
                c = d_light if r <= 1 else (d_dark if r <= 3 else (d_deep if r == 4 else d_base))
                rgb[y, x] = c
    for (sx, sy, col) in ((13, 16, "#8a8a8a"), (17, 18, "#777777"), (9, 20, "#8f8f8f"), (15, 21, "#6e6e6e"), (19, 14, "#7c7c7c"), (7, 15, "#747474")):
        X0, Y0 = sx + P, sy + P
        if face[Y0, X0]: rgb[Y0, X0] = hexrgb(col)
    for y in range(H):
        for x in range(W):
            if not face[y, x]: continue
            up = face[y-1, x] if y > 0 else False
            left = face[y, x-1] if x > 0 else False
            down = face[y+1, x] if y+1 < H else False
            right = face[y, x+1] if x+1 < W else False
            c = rgb[y, x]
            if not up or not left:
                rgb[y, x] = tuple(min(255, int(v*1.26 + 24)) for v in c)
            elif not down or not right:
                rgb[y, x] = tuple(max(0, int(v*0.70 - 4)) for v in c)
    alpha[face] = 255
    rgba = np.dstack([rgb, alpha])
    rgba = upscale(rgba, u)
    out = rgba
    if with_shadow:
        # soft dark shadow offset down-right
        sh = fill(upscale(shift(U, 2, 3), u), (0, 0, 0), 150)
        pad = 80
        canvas = np.zeros((rgba.shape[0] + 2*pad, rgba.shape[1] + 2*pad, 4), np.uint8)
        canvas[pad+0:pad+rgba.shape[0], pad+0:pad+rgba.shape[1]] = sh
        # blur shadow
        shadow_img = Image.fromarray(canvas, "RGBA")
        shadow_img = shadow_img.filter(ImageFilter.GaussianBlur(10))
        out = np.zeros_like(canvas)
        out = np.array(shadow_img)
        b = pad
        # composite icon over shadow
        sub = out[b:b+rgba.shape[0], b:b+rgba.shape[1]]
        out[b:b+rgba.shape[0], b:b+rgba.shape[1]] = over(sub, rgba)
    return trim(out) if not with_shadow else trim(out)

# ================= WORDMARK =================
def render_word(u=16, style="stone", cracks=True):
    cel = ink("Puzzle", FONT_MC, 16)
    h, w = cel.shape
    pad = 4
    H, W = h + 2*pad + 4, w + 2*pad + 4
    M = np.zeros((H, W), bool)
    M[pad:pad+h, pad:pad+w] = cel
    E1 = shift(M, 1, 1); E2 = shift(M, 2, 2); E3 = shift(M, 3, 3)
    U = M | E1 | E2 | E3
    O = dilate8(U) & ~U
    if style == "stone":
        c_outline = "#0e0f10"; c_ext = ("#242628", "#303335", "#3d4143")
        c_hi = "#ffffff"; c_lo = "#9c9c9c"
        top = hexrgb("#f6f6f6"); bot = hexrgb("#c7c7c7")
    else:
        c_outline = "#1a1004"; c_ext = ("#4a2e07", "#6a4209", "#8c580d")
        c_hi = "#fff6c6"; c_lo = "#c98a13"
        top = hexrgb("#ffe37e"); bot = hexrgb("#f0ac22")
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    rgb[O] = hexrgb(c_outline); alpha[O] = 255
    for E, col in zip((E3, E2, E1), c_ext):
        mask = E & ~M
        rgb[mask] = hexrgb(col); alpha[mask] = 255
    # face gradient across glyph rows
    ys, xs = np.where(M)
    y0, y1 = ys.min(), ys.max()
    for (y, x) in zip(ys, xs):
        t = (y - y0) / max(1, (y1 - y0))
        rgb[y, x] = tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3))
    # bevel
    for (y, x) in zip(ys, xs):
        up = M[y-1, x] if y > 0 else False
        left = M[y, x-1] if x > 0 else False
        down = M[y+1, x] if y+1 < H else False
        right = M[y, x+1] if x+1 < W else False
        if not up or not left:
            rgb[y, x] = hexrgb(c_hi)
        elif not down or not right:
            rgb[y, x] = hexrgb(c_lo)
    if cracks and style == "stone":
        crack_col = hexrgb("#a9a9a9")
        for (cx, cy) in ((2, 5), (3, 6), (1, 7), (11, 2), (12, 3), (13, 4), (19, 6), (20, 7), (21, 8), (34, 7), (35, 8), (42, 5), (43, 6), (27, 3), (28, 4)):
            X0, Y0 = cx + pad, cy + pad
            if 0 <= Y0 < H and 0 <= X0 < W and M[Y0, X0]:
                # keep bevel edges clean
                up = M[Y0-1, X0] if Y0 > 0 else False
                left = M[Y0, X0-1] if X0 > 0 else False
                down = M[Y0+1, X0] if Y0+1 < H else False
                right = M[Y0, X0+1] if X0+1 < W else False
                if up and left and down and right:
                    rgb[Y0, X0] = crack_col
    alpha[M] = 255
    rgba = upscale(np.dstack([rgb, alpha]), u)
    return trim(rgba)

# ================= SUBTITLE =================
def render_subtitle(text="MINECRAFT 1.21.1 MOD LOADER", k=6, color="#8fe05a"):
    cel = ink(text, FONT_UI, 8)
    M = cel
    pad = 2
    H, W = M.shape[0] + 2*pad, M.shape[1] + 2*pad
    P = np.zeros((H, W), bool); P[pad:pad+M.shape[0], pad:pad+M.shape[1]] = M
    sh = shift(P, 1, 1)
    O = dilate8(P) & ~P
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    rgb[sh] = hexrgb("#081006"); alpha[sh] = 255
    rgb[O & ~sh] = hexrgb("#12210d"); alpha[O & ~sh] = 255
    col = hexrgb(color)
    rgb[P] = col; alpha[P] = 255
    # top highlight / bottom shade on face
    for y in range(H):
        for x in range(W):
            if not P[y, x]: continue
            up = P[y-1, x] if y > 0 else False
            down = P[y+1, x] if y+1 < H else False
            if not up:
                rgb[y, x] = tuple(min(255, int(v*1.25 + 22)) for v in col)
            elif not down:
                rgb[y, x] = tuple(max(0, int(v*0.72)) for v in col)
    rgba = upscale(np.dstack([rgb, alpha]), k)
    return trim(rgba)


WHITE = hexrgb("#ffffff")
ZH_FONT = "/System/Library/Fonts/Hiragino Sans GB.ttc"

def blit(canvas, layer, x, y):
    H, W = canvas.shape[:2]; lh, lw = layer.shape[:2]
    x0 = max(0, x); y0 = max(0, y); x1 = min(W, x + lw); y1 = min(H, y + lh)
    if x0 >= x1 or y0 >= y1: return
    canvas[y0:y1, x0:x1] = over(canvas[y0:y1, x0:x1], layer[y0 - y:y1 - y, x0 - x:x1 - x])

# ======================= puzzle piece geometry (32 grid) =======================
G = 32
def piece_mask():
    cnt = 14
    def mask_from(fn):
        m = np.zeros((G, G), bool)
        for y in range(G):
            for x in range(G):
                cov = 0
                for sy in range(cnt):
                    for sx in range(cnt):
                        px = x + (sx + 0.5) / cnt; py = y + (sy + 0.5) / cnt
                        if fn(px, py): cov += 1
                if cov >= cnt * cnt / 2: m[y, x] = True
        return m
    def disc(cx, cy, r):
        return mask_from(lambda px, py: (px - cx) ** 2 + (py - cy) ** 2 <= r * r)
    def rrect(x0, y0, x1, y1, rad):
        def f(px, py):
            if not (x0 <= px <= x1 and y0 <= py <= y1): return False
            cx = min(max(px, x0 + rad), x1 - rad); cy = min(max(py, y0 + rad), y1 - rad)
            return (px - cx) ** 2 + (py - cy) ** 2 <= rad * rad
        return mask_from(f)
    body = rrect(5, 5, 27, 27, 3.4)
    top_knob = disc(16, 4.8, 4.7) | rrect(13.6, 4.8, 18.4, 8, 0.6)
    right_knob = disc(27.2, 16, 4.7) | rrect(24.5, 13.6, 27.6, 18.4, 0.6)
    bot_sock = disc(16, 27.3, 4.5) | rrect(13.7, 24, 18.3, 28, 0.6)
    left_sock = disc(4.7, 16, 4.5) | rrect(4, 13.7, 8, 18.3, 0.6)
    return (body & ~bot_sock & ~left_sock) | top_knob | right_knob

def icon_new(u=10, style="grass", with_shadow=True, shadow_alpha=0.42):
    M = piece_mask()
    ys = np.where(M.any(1))[0]; xs = np.where(M.any(0))[0]
    y0, y1, x0, x1 = ys[0], ys[-1], xs[0], xs[-1]
    h, w = y1 - y0 + 1, x1 - x0 + 1
    pad = 2
    H, W = h + 2 * pad, w + 2 * pad
    inM = np.zeros((H, W), bool); inM[pad:pad + h, pad:pad + w] = M[y0:y1 + 1, x0:x1 + 1]
    yy, xx = np.mgrid[0:H, 0:W]
    ry = yy - pad; rx = xx - pad
    rgb = np.zeros((H, W, 3), np.uint8)
    C = hexrgb
    if style == "grass":
        dirt = C("#a5703e"); dirt_hi = C("#b6804e"); dirt_lo = C("#8a5a30"); dirt_dk = C("#744a26")
        g_base = C("#5fbf46"); g_hi = C("#82df5c"); g_lo = C("#49a637"); g_dk = C("#3b8a2e")
        rgb[inM] = dirt
        for (dx, dy, c) in ((5, 15, dirt_hi), (8, 16, dirt_hi), (12, 15, dirt_hi), (16, 16, dirt_hi), (19, 15, dirt_hi), (22, 16, dirt_hi),
                             (4, 20, dirt_hi), (9, 20, dirt_hi), (14, 21, dirt_hi), (18, 20, dirt_hi), (21, 21, dirt_hi),
                             (6, 18, dirt_dk), (11, 19, dirt_dk), (15, 20, dirt_dk), (20, 19, dirt_dk), (13, 23, dirt_lo), (17, 24, dirt_lo), (8, 23, dirt_lo), (22, 24, dirt_lo)):
            if 0 <= dy < h and 0 <= dx < w and inM[pad + dy, pad + dx]:
                rgb[pad + dy, pad + dx] = c
        for (dx, dy) in ((6, 17), (15, 18), (20, 17)):
            if inM[pad + dy, pad + dx]: rgb[pad + dy, pad + dx] = C("#929792")
        gmask = ry <= 9
        teeth = (ry == 10) & ((rx % 4) < 2)
        teeth2 = (ry == 11) & (((rx + 2) % 4) < 2)
        ing = inM & (gmask | teeth | teeth2)
        rgb[ing] = g_base
        rgb[ing & (ry <= 2)] = g_hi
        rgb[inM & gmask & (ry >= 8)] = g_lo
        under = inM & (((ry == 12) & ((rx % 4) < 2)) | ((ry == 13) & (((rx + 2) % 4) < 2)))
        rgb[under] = dirt_lo
    elif style == "mono":
        base = C("#333835"); hi = C("#4c524e"); lo = C("#2a2e2c")
        rgb[inM] = base
        rgb[inM & (ry <= 2)] = hi
        rgb[inM & (ry >= 22)] = lo
        # zigzag seam line
        zig = inM & (((ry == 10) & ((rx % 4) < 2)) | ((ry == 11) & ((rx % 4) >= 2)))
        rgb[zig] = C("#232725")
    # bevel rim
    up = np.zeros_like(inM); up[1:, :] = ~inM[:-1, :]
    left = np.zeros_like(inM); left[:, 1:] = ~inM[:, :-1]
    down = np.zeros_like(inM); down[:-1, :] = ~inM[1:, :]
    right = np.zeros_like(inM); right[:, :-1] = ~inM[:, 1:]
    rim_l = inM & (up | left); rim_d = inM & (down | right)
    rgb[rim_l] = np.clip(rgb[rim_l].astype(np.float32) * 1.18 + 10, 0, 255).astype(np.uint8)
    rgb[rim_d] = (rgb[rim_d].astype(np.float32) * 0.78).astype(np.uint8)
    alpha = np.zeros((H, W), np.uint8); alpha[inM] = 255
    O = dilate8(inM) & ~inM
    rgb[O] = C("#26251f") if style != "mono" else C("#1c1f1d"); alpha[O] = 255
    rgba = upscale(np.dstack([rgb, alpha]), u)
    if not with_shadow:
        return rgba
    offx, offy = int(u * 1.1), int(u * 1.9)
    al = rgba[..., 3]
    shm = np.zeros((rgba.shape[0] + offy, rgba.shape[1] + offx), np.uint8)
    shm[offy:, offx:] = al
    sharr = np.dstack([np.full(shm.shape + (3,), 0, np.uint8) + np.array(C("#26301f"), np.uint8), (shm.astype(np.float32) * shadow_alpha).astype(np.uint8)])
    sharr = np.array(Image.fromarray(sharr, "RGBA").filter(ImageFilter.GaussianBlur(u * 0.85)))
    H2, W2 = max(rgba.shape[0], sharr.shape[0]), max(rgba.shape[1], sharr.shape[1])
    out = np.zeros((H2, W2, 4), np.uint8)
    out[:sharr.shape[0], :sharr.shape[1]] = sharr
    top = np.zeros((H2, W2, 4), np.uint8); top[:rgba.shape[0], :rgba.shape[1]] = rgba
    return over(out, top)

# ======================= wordmark =======================
def word_mc(u=15, style="stone", cracks=True, shadow_alpha=48):
    cel = ink("Puzzle", FONT_MC, 16)
    H0, W0 = cel.shape
    pad = 1; ext = 3; sh = 2
    H = H0 + 2 * pad + ext + sh; W = W0 + 2 * pad + ext + sh
    M = np.zeros((H, W), bool); M[pad:pad + H0, pad:pad + W0] = cel
    yy, xx = np.mgrid[0:H, 0:W]
    t = np.clip((yy - pad) / max(1, H0 - 1), 0, 1)[..., None]
    C = hexrgb
    if style == "stone":
        top = np.array(C("#f7f7f7"), np.float32); bot = np.array(C("#b2b2b2"), np.float32)
        outline = C("#1c1f1e"); hi = C("#ffffff"); lo = C("#8c8f8e")
        ext_cols = [C("#4a4d4b"), C("#373a39"), C("#282b2a")]
        shadow_col = C("#343734"); crack_col = C("#d4d4d4")
    elif style == "gold":
        top = np.array(C("#fff4b8"), np.float32); bot = np.array(C("#e8a81c"), np.float32)
        outline = C("#382405"); hi = C("#fffbe8"); lo = C("#c98c16")
        ext_cols = [C("#6e470a"), C("#4d3107"), C("#2e1c03")]
        shadow_col = C("#4a3a16"); crack_col = C("#ffe9a0")
    elif style == "mono":
        top = np.array(C("#4d5350"), np.float32); bot = np.array(C("#2b2f2d"), np.float32)
        outline = C("#16201b") if False else C("#171a19"); hi = C("#737a76"); lo = C("#3a3f3c")
        ext_cols = [C("#262a28"), C("#1c1f1d"), C("#121413")]
        shadow_col = C("#2b2f2d"); crack_col = C("#6a706c")
    face_rgb = top[None, None, :] * (1 - t) + bot[None, None, :] * t
    up = np.zeros_like(M); up[1:, :] = ~M[:-1, :]
    left = np.zeros_like(M); left[:, 1:] = ~M[:, :-1]
    down = np.zeros_like(M); down[:-1, :] = ~M[1:, :]
    right = np.zeros_like(M); right[:, :-1] = ~M[:, 1:]
    hl = M & (up | left); sd = M & (down | right)
    face_hi = np.array(hi, np.float32); face_lo = np.array(lo, np.float32)
    face_rgb[M & hl] = face_rgb[M & hl] * 0.35 + face_hi * 0.65
    face_rgb[M & sd] = face_rgb[M & sd] * 0.35 + face_lo * 0.65
    if cracks:
        for (cx, cy) in ((2, 5), (3, 6), (11, 2), (12, 3), (19, 6), (20, 7), (34, 7), (35, 8), (42, 5), (27, 3)):
            X, Y = cx + pad, cy + pad
            if 0 <= X < W and 0 <= Y < H and M[Y, X] and not (hl[Y, X] or sd[Y, X]):
                face_rgb[Y, X] = face_rgb[Y, X] * 0.45 + np.array(crack_col, np.float32) * 0.55
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    for k in range(ext, 0, -1):
        extm = np.zeros((H, W), bool); extm[k:, k:] = M[:H - k, :W - k]
        rgb[extm] = ext_cols[min(k - 1, len(ext_cols) - 1)]; alpha[extm] = 255
    O = dilate8(M) & ~M
    rgb[O] = outline; alpha[O] = 255
    rgb[M] = np.clip(face_rgb, 0, 255).astype(np.uint8)[M]; alpha[M] = 255
    rgba = upscale(np.dstack([rgb, alpha]), u)
    offx, offy = int(u * 1.3), int(u * 2.0)
    al = rgba[..., 3]
    shm = np.zeros((rgba.shape[0] + offy, rgba.shape[1] + offx), np.uint8)
    shm[offy:, offx:] = al
    sharr = np.dstack([np.full(shm.shape + (3,), 0, np.uint8) + np.array(shadow_col, np.uint8), (shm.astype(np.float32) * shadow_alpha).astype(np.uint8)])
    sharr = np.array(Image.fromarray(sharr, "RGBA").filter(ImageFilter.GaussianBlur(u * 0.6)))
    H2, W2 = max(rgba.shape[0], sharr.shape[0]), max(rgba.shape[1], sharr.shape[1])
    out = np.zeros((H2, W2, 4), np.uint8)
    out[:sharr.shape[0], :sharr.shape[1]] = sharr
    top = np.zeros((H2, W2, 4), np.uint8); top[:rgba.shape[0], :rgba.shape[1]] = rgba
    return over(out, top)

def sub_px(k=4, color="#3f8f37", shadow="#d9ecd5", text="MINECRAFT 1.21.1 MOD LOADER"):
    cel = ink(text, FONT_UI, 8)
    H0, W0 = cel.shape
    pad, P = 1, 1
    H, W = H0 + 2 * pad + P, W0 + 2 * pad + P
    M = np.zeros((H, W), bool); M[pad:pad + H0, pad:pad + W0] = cel
    Sm = np.zeros((H, W), bool); Sm[P:P + H0, P:P + W0] = cel
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    if shadow:
        rgb[Sm & ~M] = hexrgb(shadow); alpha[Sm & ~M] = 255
    rgb[M] = hexrgb(color); alpha[M] = 255
    a = alpha > 0
    ys = np.where(a.any(1))[0]; xs = np.where(a.any(0))[0]
    return upscale(np.dstack([rgb, alpha])[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1], k)

def text_layer(text, font, size, color, pad=6, index=0):
    f = ImageFont.truetype(font, size, index=index)
    tmp = Image.new("L", (2400, 300), 0)
    ImageDraw.Draw(tmp).text((50, 50), text, font=f, fill=255)
    bbox = tmp.getbbox(); tmp = tmp.crop(bbox)
    w, h = tmp.size
    W, H = w + 2 * pad, h + 2 * pad
    m = np.zeros((H, W), bool); m[pad:pad + h, pad:pad + w] = np.array(tmp) > 110
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    rgb[m] = hexrgb(color); alpha[m] = 255
    return np.dstack([rgb, alpha])

def lockup(W, H, icon, word, sub, gap=44, oy=0):
    canvas = np.zeros((H, W, 4), np.uint8)
    tw = word.shape[1]
    block_w = icon.shape[1] + gap + tw
    x0 = (W - block_w) // 2
    text_h = word.shape[0] + 22 + sub.shape[0]
    ty = (H - text_h) // 2 + 4 + oy
    blit(canvas, icon, x0, (H - icon.shape[0]) // 2 - 6 + oy)
    tx = x0 + icon.shape[1] + gap
    blit(canvas, word, tx, ty)
    blit(canvas, sub, tx + (tw - sub.shape[1]) // 2, ty + word.shape[0] + 22)
    return canvas

def dark_bg(W, H, center=(25, 29, 23), edge=(8, 10, 9)):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    cx, cy = W * 0.48, H * 0.42
    d = np.sqrt(((xx - cx) / (W * 0.62)) ** 2 + ((yy - cy) / (H * 0.72)) ** 2)
    d = np.clip(d, 0, 1.3)[..., None]
    c = np.array(center, np.float32) * (1 - d) + np.array(edge, np.float32) * d
    rgb = np.clip(c, 0, 255).astype(np.uint8)
    return np.concatenate([rgb, np.full((H, W, 1), 255, np.uint8)], axis=-1)

def add_glow(canvas, center_xy, radius, color, strength=70):
    H, W = canvas.shape[:2]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    cx, cy = center_xy
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / radius
    g = (np.clip(1 - d, 0, 1) ** 2 * strength)[..., None] / 255.0
    col = np.array(color, np.float32) / 255.0
    rgb = canvas[..., :3].astype(np.float32) / 255.0
    out = canvas.copy()
    out[..., :3] = np.clip((rgb * (1 - g) + col * g) * 255.0 + 0.5, 0, 255).astype(np.uint8)
    return out

def white_bg(W, H):
    out = np.zeros((H, W, 4), np.uint8); out[..., :3] = WHITE; out[..., 3] = 255
    return out

def light_wash(bg, W, H):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    d = np.sqrt(((xx - W * 0.2) / (W * 0.75)) ** 2 + ((yy - H * 0.3) / (H * 0.8)) ** 2)
    g = np.clip(1 - d, 0, 1)[..., None] ** 2 * 0.35
    wash = np.array([232, 243, 228], np.float32)
    rgb = bg[..., :3].astype(np.float32) * (1 - g) + wash * g
    out = bg.copy(); out[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    return out

def icon_square(S, piece, dark=True):
    card = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    fill = (17, 20, 16, 255) if dark else (246, 248, 245, 255)
    ImageDraw.Draw(card).rounded_rectangle((24, 24, S - 24, S - 24), radius=190, fill=fill)
    bg = np.array(card)
    if dark:
        bg = add_glow(bg, (S * 0.5, S * 0.42), S * 0.62, (46, 78, 36), 80)
        border = (58, 72, 50, 255)
    else:
        border = (214, 224, 213, 255)
    card2 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(card2).rounded_rectangle((24, 24, S - 24, S - 24), radius=190, outline=border, width=10)
    bg = over(bg, np.array(card2))
    target_h = 690
    sc = target_h / piece.shape[0]
    mw, mh = int(piece.shape[1] * sc), target_h
    mi = np.array(Image.fromarray(piece).resize((mw, mh), Image.LANCZOS))
    xo = (S - mw) // 2; py = 34 + (S - 70 - mh) // 2 - 40
    # shadow
    sh = np.zeros((S, S, 4), np.uint8)
    sox, soy = xo + 18, py + 28
    sh[soy:soy + mh, sox:sox + mw, 3] = (mi[..., 3].astype(np.uint16) * (70 if dark else 70) // 255).astype(np.uint8)
    sh[..., :3] = hexrgb("#2a3a26") if not dark else hexrgb("#000000")
    sh = np.array(Image.fromarray(sh).filter(ImageFilter.GaussianBlur(22)))
    bg = over(bg, sh)
    blit(bg, mi, xo, py)
    return bg

def main():
    # base elements
    ic = icon_new(10, "grass")
    icm = icon_new(10, "mono")
    wd = word_mc(15, "stone")
    wdg = word_mc(15, "gold")
    wdm = word_mc(15, "mono")
    sb = sub_px(color="#3f8f37")

    # ---------- light logo (white bg + transparent) ----------
    lk = lockup(1600, 600, ic, wd, sb)
    canvas = white_bg(1600, 600)
    blit(canvas, lk, 0, 0)
    Image.fromarray(canvas).convert("RGB").save(f"{OUT}/puzzle-logo-light.png")
    Image.fromarray(lk).save(f"{OUT}/puzzle-logo-light-transparent.png")

    # mono light
    lkm = lockup(1600, 600, icm, wdm, sub_px(color="#5b615b", shadow=None))
    canvas = white_bg(1600, 600)
    blit(canvas, lkm, 0, 0)
    Image.fromarray(canvas).convert("RGB").save(f"{OUT}/puzzle-logo-light-mono.png")

    # ---------- dark logo (no soft grey halo; subtle light glow behind wordmark) ----------
    wd_dark = word_mc(15, "stone", shadow_alpha=0)
    wdg_dark = word_mc(15, "gold", shadow_alpha=0)
    bg = dark_bg(1600, 600)
    bg = add_glow(bg, (260, 330), 520, (40, 74, 34), 55)
    bg = add_glow(bg, (1000, 330), 420, (226, 234, 224), 16)
    lk_dark = lockup(1600, 600, ic, wd_dark, sb)
    bg = over(bg, lk_dark)
    Image.fromarray(bg).convert("RGB").save(f"{OUT}/puzzle-logo-dark.png")
    # gold on dark
    bg2 = dark_bg(1600, 600)
    bg2 = add_glow(bg2, (260, 330), 520, (70, 56, 20), 50)
    bg2 = add_glow(bg2, (1000, 330), 420, (255, 236, 190), 14)
    lkg = lockup(1600, 600, ic, wdg_dark, sb)
    bg2 = over(bg2, lkg)
    Image.fromarray(bg2).convert("RGB").save(f"{OUT}/puzzle-logo-gold.png")
    # transparent main (same as light lockup, works on both)
    Image.fromarray(lk).save(f"{OUT}/puzzle-logo.png")
    Image.fromarray(lk_dark).save(f"{OUT}/puzzle-logo-dark-transparent.png")

    # ---------- icons ----------
    Image.fromarray(ic).save(f"{OUT}/puzzle-mark.png")
    Image.fromarray(icon_square(1024, ic, dark=True)).save(f"{OUT}/puzzle-icon.png")
    Image.fromarray(icon_square(1024, ic, dark=False)).save(f"{OUT}/puzzle-icon-light.png")
    # favicon 256 dark
    S = 256
    card = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(card).rounded_rectangle((4, 4, S - 4, S - 4), radius=52, fill=(17, 20, 16, 255))
    fb = np.array(card)
    pi = icon_new(16, "grass", with_shadow=False)
    sc = (S - 48) / pi.shape[0]
    mi = np.array(Image.fromarray(pi).resize((int(pi.shape[1] * sc), S - 48), Image.LANCZOS))
    blit(fb, mi, (S - mi.shape[1]) // 2, 24)
    Image.fromarray(fb).save(f"{OUT}/puzzle-favicon.png")

    # ---------- light banner ----------
    W, H = 1600, 900
    base = light_wash(white_bg(W, H), W, H)
    lk = lockup(W, 432, ic, wd, sb)
    blit(base, lk, 0, 60)
    tag = sub_px(k=6, color="#2f3330", shadow="#d7dbd7", text="FABRIC  ·  NEOFORGE  ·  FORGE")
    blit(base, tag, (W - tag.shape[1]) // 2, 606)
    if os.path.exists(ZH_FONT):
        PAD = 8
        z1 = text_layer("不修改模组文件", ZH_FONT, 46, "#2f3330", pad=PAD, index=2)
        z2 = text_layer("·  未完成（WIP）", ZH_FONT, 46, "#c98a1a", pad=PAD, index=2)
        w1 = z1.shape[1] - 2 * PAD; w2 = z2.shape[1] - 2 * PAD
        gapz = 20
        x1 = (W - (w1 + gapz + w2)) // 2 - PAD
        blit(base, z1, x1, 694); blit(base, z2, x1 + w1 + gapz, 694)
    url = sub_px(k=5, color="#3d8a33", shadow="#d3e6cf", text="GITHUB.COM/SODIUMMC/PUZZLE")
    blit(base, url, (W - url.shape[1]) // 2, 790)
    if os.path.exists(ZH_FONT):
        lic = text_layer("AGPL-3.0-or-later + 商业双许可  ·  Copyright (C) 2026 OMS Work!", ZH_FONT, 26, "#6b716b", pad=4, index=0)
        blit(base, lic, (W - lic.shape[1]) // 2, 852)
    Image.fromarray(base).convert("RGB").save(f"{OUT}/puzzle-banner-light.png")

    # ---------- dark banner ----------
    base = dark_bg(W, H, center=(28, 33, 26), edge=(7, 9, 8))
    base = add_glow(base, (W * 0.22, H * 0.38), 620, (52, 96, 44), 66)
    lk = lockup(W, 432, ic, word_mc(15, "stone", shadow_alpha=0), sb)
    blit(base, lk, 0, 60)
    tag = sub_px(k=6, color="#ffd34d", shadow="#3a2c05", text="FABRIC  ·  NEOFORGE  ·  FORGE")
    blit(base, tag, (W - tag.shape[1]) // 2, 606)
    if os.path.exists(ZH_FONT):
        PAD = 8
        z1 = text_layer("不修改模组文件", ZH_FONT, 46, "#e9ead9", pad=PAD, index=2)
        z2 = text_layer("·  未完成（WIP）", ZH_FONT, 46, "#ffd34d", pad=PAD, index=2)
        w1 = z1.shape[1] - 2 * PAD; w2 = z2.shape[1] - 2 * PAD
        gapz = 20
        x1 = (W - (w1 + gapz + w2)) // 2 - PAD
        blit(base, z1, x1, 694); blit(base, z2, x1 + w1 + gapz, 694)
    url = sub_px(k=5, color="#8fe05a", shadow="#1c2a16", text="GITHUB.COM/SODIUMMC/PUZZLE")
    blit(base, url, (W - url.shape[1]) // 2, 790)
    if os.path.exists(ZH_FONT):
        lic = text_layer("AGPL-3.0-or-later + 商业双许可  ·  Copyright (C) 2026 OMS Work!", ZH_FONT, 26, "#9aa08e", pad=4, index=0)
        blit(base, lic, (W - lic.shape[1]) // 2, 852)
    Image.fromarray(base).convert("RGB").save(f"{OUT}/puzzle-banner.png")
    print("all done")

if __name__ == "__main__":
    main()
