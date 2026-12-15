#!/usr/bin/env python3
# Puzzle — Minecraft 1.21.1 mod loader
# Copyright (C) 2026 OMS Work!
# SPDX-License-Identifier: AGPL-3.0-or-later
# WIP / experimental: this project is incomplete; do not use for daily play.
# Commercial license: see COMMERCIAL.md.
#
# make_logo.py — regenerates the Puzzle logo assets in docs/logo/.
# Requirements: Python 3 with Pillow + numpy. Fonts are downloaded on demand
# (Minecrafter / Minecraftia from fonts.cdnfonts.com; produced text is rendered
# with these pixel fonts, the font files themselves are not redistributed).
# Chinese banner line uses the macOS system font "Hiragino Sans GB" when present.
#
# Usage:  python3 docs/logo/make_logo.py

import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

from PIL import Image, ImageDraw, ImageFont, ImageFilter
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




def blit(canvas, layer, x, y):
    H, W = canvas.shape[:2]; lh, lw = layer.shape[:2]
    x0 = max(0, x); y0 = max(0, y); x1 = min(W, x + lw); y1 = min(H, y + lh)
    if x0 >= x1 or y0 >= y1: return
    sub = layer[y0 - y:y1 - y, x0 - x:x1 - x]
    canvas[y0:y1, x0:x1] = over(canvas[y0:y1, x0:x1], sub)

def dark_bg(W, H, center=(25, 29, 23), edge=(8, 10, 9)):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    cx, cy = W * 0.48, H * 0.42
    d = np.sqrt(((xx - cx) / (W * 0.62)) ** 2 + ((yy - cy) / (H * 0.72)) ** 2)
    d = np.clip(d, 0, 1.3)[..., None]
    c = np.array(center, np.float32) * (1 - d) + np.array(edge, np.float32) * d
    rgb = np.clip(c, 0, 255).astype(np.uint8)
    a = np.full((H, W, 1), 255, np.uint8)
    return np.concatenate([rgb, a], axis=-1)

def add_glow(canvas, center_xy, radius, color, strength=70):
    """soft radial color glow over canvas (RGBA uint8)"""
    H, W = canvas.shape[:2]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    cx, cy = center_xy
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / radius
    g = np.clip(1 - d, 0, 1) ** 2 * strength
    g = g[..., None] / 255.0
    col = np.array(color, np.float32) / 255.0
    rgb = canvas[..., :3].astype(np.float32) / 255.0
    rgb = rgb * (1 - g) + col * g
    out = canvas.copy()
    out[..., :3] = np.clip(rgb * 255.0 + 0.5, 0, 255).astype(np.uint8)
    return out

def text_layer(text, font, size, color, outline=None, shadow=None, pad=6, index=0):
    f = ImageFont.truetype(font, size, index=index)
    tmp = Image.new("L", (2000, 300), 0)
    d = ImageDraw.Draw(tmp)
    d.text((50, 50), text, font=f, fill=255)
    bbox = tmp.getbbox()
    tmp = tmp.crop(bbox)
    w, h = tmp.size
    W, H = w + 2 * pad, h + 2 * pad
    m = np.zeros((H, W), bool)
    m[pad:pad + h, pad:pad + w] = np.array(tmp) > 110
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    if shadow:
        sh = shift(m, 1, 1)
        rgb[sh] = hexrgb(shadow); alpha[sh] = 255
    if outline:
        o = dilate8(m) & ~m
        rgb[o] = hexrgb(outline); alpha[o] = 255
    rgb[m] = hexrgb(color); alpha[m] = 255
    return np.dstack([rgb, alpha])

def build_lockup(W, H, style="stone", u=16):
    ic = render_icon(u)
    w = render_word(u, style)
    sub = render_subtitle()
    canvas = np.zeros((H, W, 4), np.uint8)
    gap = 44
    block_w = ic.shape[1] + gap + w.shape[1]
    x0 = (W - block_w) // 2
    text_h = w.shape[0] + 26 + sub.shape[0]
    ty = (H - text_h) // 2
    blit(canvas, ic, x0, (H - ic.shape[0]) // 2)
    tx = x0 + ic.shape[1] + gap
    blit(canvas, w, tx, ty)
    blit(canvas, sub, tx + (w.shape[1] - sub.shape[1]) // 2, ty + w.shape[0] + 26)
    return canvas, (x0, tx, ty, ic.shape, w.shape, sub.shape)


# ================= FONT SETUP / MAIN =================
import os, sys, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = HERE
FONT_DIR = os.path.join(os.environ.get("TMPDIR", "/tmp"), "puzzle-logo-fonts")

FONTS = {
    "Minecrafter.woff": "https://fonts.cdnfonts.com/s/118846/Minecrafter-MA3Dw.woff",
    "Minecraftia.woff": "https://fonts.cdnfonts.com/s/31977/Minecraftia.woff",
}

def ensure_fonts():
    os.makedirs(FONT_DIR, exist_ok=True)
    for name, url in FONTS.items():
        path = os.path.join(FONT_DIR, name)
        if not os.path.exists(path):
            print("downloading", name)
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
            with urllib.request.urlopen(req, timeout=30) as r, open(path, "wb") as f:
                f.write(r.read())

ensure_fonts()
FONT_MC = os.path.join(FONT_DIR, "Minecrafter.woff")
FONT_UI = os.path.join(FONT_DIR, "Minecraftia.woff")

def shape_mask():
    G = 24
    ar = np.arange(G)
    body = (ar[None, :] >= 2) & (ar[None, :] <= 18) & (ar[:, None] >= 2) & (ar[:, None] <= 18)
    yy, xx = np.mgrid[0:G, 0:G].astype(float)
    def disc(cx, cy, r, cnt=12):
        R = int(np.ceil(r)); m = np.zeros((G, G), bool)
        for dy in range(-R, R + 1):
            for dx in range(-R, R + 1):
                cov = 0
                for sy in range(cnt):
                    for sx in range(cnt):
                        px = cx - 0.5 + (sx + 0.5) / cnt + dx
                        py = cy - 0.5 + (sy + 0.5) / cnt + dy
                        if (px - cx) ** 2 + (py - cy) ** 2 <= r * r:
                            cov += 1
                if cov >= cnt * cnt / 2:
                    m[dy + R, dx + R] = True
        return m
    top = disc(10, 2, 3.3); left = disc(2, 10, 3.3)
    bot = disc(10, 19, 3.2) | ((yy >= 16) & (yy <= 20) & (xx >= 9) & (xx <= 11))
    right = disc(19, 10, 3.2) | ((xx >= 16) & (xx <= 20) & (yy >= 9) & (yy <= 11))
    return (body & ~top & ~left) | bot | right

def icon_flat(u=16, variant="green"):
    M = shape_mask()
    ys = np.where(M.any(1))[0]; xs = np.where(M.any(0))[0]
    y0, y1, x0, x1 = ys[0], ys[-1], xs[0], xs[-1]
    h, w = y1 - y0 + 1, x1 - x0 + 1
    pad = 2
    H, W = h + 2 * pad, w + 2 * pad
    inM = np.zeros((H, W), bool); inM[pad:pad + h, pad:pad + w] = M[y0:y1 + 1, x0:x1 + 1]
    rgb = np.zeros((H, W, 3), np.uint8)
    yy, xx = np.mgrid[0:H, 0:W]
    ry = yy - pad; rx = xx - pad
    if variant == "green":
        base = hexrgb("#5aa84a"); dark = hexrgb("#479540"); lt = hexrgb("#7cc466")
        rgb[inM] = base
        # grass edge zigzag separating top light band from darker body
        darkm = inM & ((ry >= 11) | ((ry == 10) & ((rx % 4) < 2)) | ((ry == 9) & ((rx % 4) == 0)))
        rgb[darkm] = dark
        rgb[inM & (ry <= 1)] = lt
    elif variant == "mono":
        rgb[inM] = hexrgb("#2f3330")
        rgb[inM & (ry <= 1)] = hexrgb("#4a504c")
    elif variant == "grass":
        dirt = hexrgb("#a5703e"); dirt_d = hexrgb("#8a5a30"); grass = hexrgb("#6cbf4c"); grass_d = hexrgb("#57a63c"); grass_lt = hexrgb("#8ed86a")
        rgb[inM] = dirt
        rgb[inM & (ry >= 9) & (ry <= 10)] = dirt_d
        g = (ry >= 0) & (ry <= 5)
        zig = (ry == 6) & ((rx % 4) < 3)
        zig2 = (ry == 7) & ((rx + 2) % 4 < 1)
        ing = inM & (g | zig | zig2)
        rgb[ing] = grass
        rgb[ing & (ry >= 3)] = grass_d
        rgb[ing & (ry == 0)] = grass_lt
    alpha = np.zeros((H, W), np.uint8); alpha[inM] = 255
    return upscale(np.dstack([rgb, alpha]), u)

def word_clean(u=16, variant="dark"):
    cel = ink("Puzzle", FONT_MC, 16)
    H0, W0 = cel.shape
    pad, P = 1, 2
    H, W = H0 + 2 * pad + P, W0 + 2 * pad + P
    M = np.zeros((H, W), bool); M[pad:pad + H0, pad:pad + W0] = cel
    Sm = np.zeros((H, W), bool); Sm[P:P + H0, P:P + W0] = cel
    rgb = np.zeros((H, W, 3), np.uint8); alpha = np.zeros((H, W), np.uint8)
    face = hexrgb("#2f3330"); shc = hexrgb("#d7dbd7")
    if variant == "stone":
        face = hexrgb("#7f8582"); hi = hexrgb("#b9bfbb"); lo = hexrgb("#5e6461"); out = hexrgb("#262a28")
    rgb[Sm & ~M] = shc; alpha[Sm & ~M] = 255
    rgb[M] = face; alpha[M] = 255
    if variant == "stone":
        O = dilate8(M) & ~M
        rgb[O] = out; alpha[O] = 255
        top = M.copy(); top[1:, :] &= ~M[:-1, :]; top[0, :] = False
        left = M.copy(); left[:, 1:] &= ~M[:, :-1]; left[:, 0] = False
        bot = M.copy(); bot[:-1, :] &= ~M[1:, :]; bot[-1, :] = False
        right = M.copy(); right[:, :-1] &= ~M[:, 1:]; right[:, -1] = False
        rgb[M & (top | left)] = hi; rgb[M & (bot | right)] = lo
    a = alpha > 0
    ys = np.where(a.any(1))[0]; xs = np.where(a.any(0))[0]
    rgba = np.dstack([rgb, alpha])[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1]
    return upscale(rgba, u)

def sub_clean(k=4, color="#4a9e3f", shadow="#cfe4c8", text="MINECRAFT 1.21.1 MOD LOADER"):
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
    rgba = np.dstack([rgb, alpha])[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1]
    return upscale(rgba, k)

WHITE = hexrgb("#ffffff")
ZH_FONT = "/System/Library/Fonts/Hiragino Sans GB.ttc"

def compose(W, H, bg, icon, word, sub, gap=44):
    canvas = np.zeros((H, W, 4), np.uint8)
    if bg is not None:
        canvas[..., :3] = bg; canvas[..., 3] = 255
    block_w = icon.shape[1] + gap + word.shape[1]
    x0 = (W - block_w) // 2
    text_h = word.shape[0] + 26 + sub.shape[0]
    ty = (H - text_h) // 2
    blit(canvas, icon, x0, (H - icon.shape[0]) // 2)
    tx = x0 + icon.shape[1] + gap
    blit(canvas, word, tx, ty)
    blit(canvas, sub, tx + (word.shape[1] - sub.shape[1]) // 2, ty + word.shape[0] + 26)
    return canvas

def main_light():
    ic = icon_flat(16, "green")
    wd = word_clean(16, "dark")
    sb = sub_clean()
    lock = compose(1600, 600, WHITE, ic, wd, sb)
    Image.fromarray(lock).convert("RGB").save(f"{OUT_DIR}/puzzle-logo-light.png")
    # transparent
    lock_t = compose(1600, 600, None, ic, wd, sb)
    Image.fromarray(lock_t).save(f"{OUT_DIR}/puzzle-logo-light-transparent.png")
    # mono variant
    icm = icon_flat(16, "mono")
    sbm = sub_clean(color="#5b615b", shadow=None)
    lockm = compose(1600, 600, WHITE, icm, wd, sbm)
    Image.fromarray(lockm).convert("RGB").save(f"{OUT_DIR}/puzzle-logo-light-mono.png")

    # ---------- light app icon 1024 ----------
    S = 1024
    card = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(card).rounded_rectangle((24, 24, S - 24, S - 24), radius=190, fill=(246, 248, 245, 255))
    bg = np.array(card)
    card2 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(card2).rounded_rectangle((24, 24, S - 24, S - 24), radius=190, outline=(214, 224, 213, 255), width=10)
    bg = over(bg, np.array(card2))
    mark = ic
    target_h = 690
    sc = target_h / mark.shape[0]
    mw, mh = int(mark.shape[1] * sc), target_h
    mi = np.array(Image.fromarray(mark).resize((mw, mh), Image.LANCZOS))
    # soft shadow (offset below/right of the piece)
    xo = (S - mw) // 2
    py = 34 + (S - 70 - mh) // 2 - 40
    sh = np.zeros((S, S, 4), np.uint8)
    sxo, syo = xo + 18, py + 28
    sh[syo:syo + mh, sxo:sxo + mw, 3] = (mi[..., 3].astype(np.uint16) * 70 // 255).astype(np.uint8)
    sh[..., :3] = hexrgb("#2a3a26")
    sh = np.array(Image.fromarray(sh).filter(ImageFilter.GaussianBlur(22)))
    bg = over(bg, sh)
    blit(bg, mi, xo, py)
    Image.fromarray(bg).save(f"{OUT_DIR}/puzzle-icon-light.png")

    # ---------- light banner 1600x900 ----------
    W, H = 1600, 900
    base = np.zeros((H, W, 4), np.uint8); base[..., :3] = WHITE; base[..., 3] = 255
    # very subtle top-left light green wash
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    d = np.sqrt(((xx - W * 0.2) / (W * 0.75)) ** 2 + ((yy - H * 0.3) / (H * 0.8)) ** 2)
    g = np.clip(1 - d, 0, 1)[..., None] ** 2 * 0.35
    wash = np.array([232, 243, 228], np.float32)
    rgb = base[..., :3].astype(np.float32) * (1 - g) + wash * g
    base[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)

    lock = compose(W, 432, None, ic, wd, sb)  # 1600x432
    blit(base, lock, 0, 70)

    tag = sub_clean(k=6, color="#2f3330", shadow="#d7dbd7", text="FABRIC  ·  NEOFORGE  ·  FORGE")
    blit(base, tag, (W - tag.shape[1]) // 2, 606)

    if os.path.exists(ZH_FONT):
        PAD = 8
        z1 = text_layer("不修改模组文件", ZH_FONT, 46, "#2f3330", pad=PAD, index=2)
        z2 = text_layer("·  未完成（WIP）", ZH_FONT, 46, "#c98a1a", pad=PAD, index=2)
        w1 = z1.shape[1] - 2 * PAD; w2 = z2.shape[1] - 2 * PAD
        gapz = 20
        x1 = (W - (w1 + gapz + w2)) // 2 - PAD
        blit(base, z1, x1, 694)
        blit(base, z2, x1 + w1 + gapz, 694)
    else:
        zf = sub_clean(k=5, color="#2f3330", shadow="#d7dbd7", text="DO NOT MODIFY MODS  ·  WORK IN PROGRESS")
        blit(base, zf, (W - zf.shape[1]) // 2, 700)

    url = sub_clean(k=5, color="#3d8a33", shadow="#d3e6cf", text="GITHUB.COM/SODIUMMC/PUZZLE")
    blit(base, url, (W - url.shape[1]) // 2, 790)
    if os.path.exists(ZH_FONT):
        lic = text_layer("AGPL-3.0-or-later + 商业双许可  ·  Copyright (C) 2026 OMS Work!", ZH_FONT, 26, "#6b716b", pad=4, index=0)
        blit(base, lic, (W - lic.shape[1]) // 2, 852)
    else:
        lic = sub_clean(k=3, color="#6b716b", shadow=None, text="AGPL-3.0-OR-LATER + COMMERCIAL  ·  COPYRIGHT (C) 2026 OMS WORK!")
        blit(base, lic, (W - lic.shape[1]) // 2, 860)
    Image.fromarray(base).convert("RGB").save(f"{OUT_DIR}/puzzle-banner-light.png")
    print("light assets done")


def main():
    # ---------- main lockups (1600x600) ----------
    for style, name in (("stone", "puzzle-logo-dark"), ("gold", "puzzle-logo-gold")):
        W, H = 1600, 600
        bg = dark_bg(W, H)
        lock, _ = build_lockup(W, H, style)
        # word soft shadow: blur lock alpha shifted
        sh = np.zeros_like(lock)
        a = lock[..., 3]
        sa = shift(a, 8, 12)
        sh[..., 3] = (sa.astype(np.uint16) * 110 // 255).astype(np.uint8)
        sh[..., :3] = 0
        sh_img = np.array(Image.fromarray(sh).filter(ImageFilter.GaussianBlur(9)))
        out = over(bg, sh_img)
        out = over(out, lock)
        Image.fromarray(out).convert("RGB").save(f"{OUT_DIR}/{name}.png")

    # transparent logo
    W, H = 1600, 600
    lock, _ = build_lockup(W, H, "stone")
    Image.fromarray(lock).save(f"{OUT_DIR}/puzzle-logo.png")

    # ---------- icon / mark ----------
    mark = render_icon(16, with_shadow=True)
    Image.fromarray(mark).save(f"{OUT_DIR}/puzzle-mark.png")
    print("mark", mark.shape)

    S = 1024
    bg = np.zeros((S, S, 4), np.uint8)
    # rounded square dark bg
    card = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle((24, 24, S - 24, S - 24), radius=190, fill=(17, 20, 16, 255))
    # subtle radial glow inside
    bg = np.array(card)
    bg = add_glow(bg, (S * 0.5, S * 0.42), S * 0.62, (46, 78, 36), 80)
    # border
    card2 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(card2).rounded_rectangle((24, 24, S - 24, S - 24), radius=190, outline=(58, 72, 50, 255), width=10)
    bg = over(bg, np.array(card2))
    # piece centered
    target_h = 690
    sc = target_h / mark.shape[0]
    mw, mh = int(mark.shape[1] * sc), target_h
    mi = Image.fromarray(mark).resize((mw, mh), Image.LANCZOS)
    mi_arr = np.array(mi)
    # soft shadow
    sh = np.zeros((S, S, 4), np.uint8)
    yo = 52; xo = (S - mw) // 2
    sh[yo:yo + mh, xo:xo + mw, 3] = (mi_arr[..., 3].astype(np.uint16) * 140 // 255).astype(np.uint8)
    sh = np.array(Image.fromarray(sh).filter(ImageFilter.GaussianBlur(18)))
    bg = over(bg, sh)
    blit(bg, mi_arr, xo, 34 + (S - 70 - mh) // 2 - 40)
    Image.fromarray(bg).save(f"{OUT_DIR}/puzzle-icon.png")

    # favicon 256
    ic = render_icon(16, with_shadow=False)
    F = 256
    card = Image.new("RGBA", (F, F), (0, 0, 0, 0))
    ImageDraw.Draw(card).rounded_rectangle((4, 4, F - 4, F - 4), radius=52, fill=(17, 20, 16, 255))
    fb = np.array(card)
    sc = (F - 56) / ic.shape[0]
    mi = np.array(Image.fromarray(ic).resize((int(ic.shape[1] * sc), F - 56), Image.LANCZOS))
    blit(fb, mi, (F - mi.shape[1]) // 2, 28)
    Image.fromarray(fb).save(f"{OUT_DIR}/puzzle-favicon.png")

    # ---------- banner 1600x900 ----------
    W, H = 1600, 900
    bg = dark_bg(W, H, center=(28, 33, 26), edge=(7, 9, 8))
    bg = add_glow(bg, (W * 0.22, H * 0.38), 620, (44, 82, 38), 60)
    # lockup at top
    ic = render_icon(16)
    wm = render_word(16, "stone")
    sub = render_subtitle()
    gap = 44
    block_w = ic.shape[1] + gap + wm.shape[1]
    x0 = (W - block_w) // 2
    text_h = wm.shape[0] + 26 + sub.shape[0]
    ty = 110 + (ic.shape[0] - text_h) // 2
    canvas = np.zeros((H, W, 4), np.uint8)
    blit(canvas, ic, x0, 110)
    tx = x0 + ic.shape[1] + gap
    blit(canvas, wm, tx, ty)
    blit(canvas, sub, tx + (wm.shape[1] - sub.shape[1]) // 2, ty + wm.shape[0] + 26)
    # soft shadow under lockup
    a = canvas[..., 3]
    sh = np.zeros_like(canvas)
    sh[..., 3] = (shift(a, 8, 12).astype(np.uint16) * 110 // 255).astype(np.uint8)
    sh = np.array(Image.fromarray(sh).filter(ImageFilter.GaussianBlur(9)))
    bg = over(bg, sh)
    bg = over(bg, canvas)

    # tagline (pixel font): FABRIC · NEOFORGE · FORGE
    tag = render_subtitle("FABRIC  ·  NEOFORGE  ·  FORGE", k=6, color="#ffd34d")
    blit(bg, tag, (W - tag.shape[1]) // 2, 620)

    # Chinese line: white part + yellow WIP part (falls back to English pixel line without macOS CJK font)
    ZH_FONT = "/System/Library/Fonts/Hiragino Sans GB.ttc"
    if os.path.exists(ZH_FONT):
        PAD = 10
        zh1 = text_layer("不修改模组文件", ZH_FONT, 46, "#e9ead9", outline="#12140f", shadow="#0a0b08", pad=PAD, index=2)
        zh2 = text_layer("·  未完成（WIP）", ZH_FONT, 46, "#ffd34d", outline="#12140f", shadow="#0a0b08", pad=PAD, index=2)
        w1 = zh1.shape[1] - 2 * PAD; w2 = zh2.shape[1] - 2 * PAD
        gapz = 20
        x1 = (W - (w1 + gapz + w2)) // 2 - PAD
        blit(bg, zh1, x1, 696)
        blit(bg, zh2, x1 + w1 + gapz, 696)
    else:
        zf = render_subtitle("DO NOT MODIFY MODS  ·  WORK IN PROGRESS", k=5, color="#e9ead9")
        blit(bg, zf, (W - zf.shape[1]) // 2, 700)

    # URL line
    url_px = render_subtitle("GITHUB.COM/SODIUMMC/PUZZLE", k=5, color="#8fe05a")
    blit(bg, url_px, (W - url_px.shape[1]) // 2, 792)
    if os.path.exists(ZH_FONT):
        lic = text_layer("AGPL-3.0-or-later + 商业双许可  ·  Copyright (C) 2026 OMS Work!", ZH_FONT, 26, "#9aa08e", pad=4, index=0)
        blit(bg, lic, (W - lic.shape[1]) // 2, 852)
    else:
        lic = render_subtitle("AGPL-3.0-OR-LATER + COMMERCIAL  ·  COPYRIGHT (C) 2026 OMS WORK!", k=3, color="#9aa08e")
        blit(bg, lic, (W - lic.shape[1]) // 2, 860)
    Image.fromarray(bg).convert("RGB").save(f"{OUT_DIR}/puzzle-banner.png")
    print("done")

if __name__ == "__main__":
    main()
    main_light()

if __name__ == "__main__":
    main()
    main_light()
