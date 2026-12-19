#!/usr/bin/env python3
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
#
# Commercial license: see COMMERCIAL.md.
# WIP / experimental: this project is incomplete; do not use for daily play.
"""Render the Puzzle promo film (1920x1080, 30 fps).

The visual language is based on the clean, white, floating-card UI used by
OMS Work!'s Sky Craft Launcher: soft shadows, rounded cards, generous white
space, green primary accents (Puzzle's own brand) and amber for WIP notes.

Usage:
    python3 docs/media/promo.py stills          # write QA stills to /tmp/promo_white
    python3 docs/media/promo.py frame 4.3 out.png
    python3 docs/media/promo.py audio           # write the score to /tmp/promo_music.wav
    python3 docs/media/promo.py film            # render all frames + encode + mux
"""
from __future__ import annotations

import glob
import math
import os
import shutil
import subprocess
import sys
import wave
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H, FPS = 1920, 1080, 30
DURATION = 93.0
FRAMES = int(DURATION * FPS)
BPM = 80.0
BEAT = 60.0 / BPM
BAR = 4 * BEAT

PROJ = Path(__file__).resolve().parents[2]
MEDIA = PROJ / "docs" / "media"
LOGO_DIR = PROJ / "docs" / "logo"
TMP = Path("/tmp/promo_white")
STILLS = TMP / "stills"
FRAME_DIR = TMP / "frames"
MUSIC_WAV = TMP / "promo_music.wav"
OUT_MP4 = MEDIA / "promo-film-1080p.mp4"
OUT_POSTER = MEDIA / "promo-film-poster.png"

# ---------------------------------------------------------------------------
# Palette (white reference: SCL light UI + Puzzle green / warm amber)
# ---------------------------------------------------------------------------
WHITE = (255, 255, 255)
INK = (24, 32, 43)
INK2 = (55, 65, 81)
MUTED = (107, 114, 128)
FAINT = (148, 163, 184)
LINE = (229, 233, 239)
LINE2 = (241, 243, 246)
SOFT = (248, 249, 251)
SOFT2 = (252, 252, 253)
GREEN = (95, 174, 61)
GREEN_D = (55, 128, 41)
GREEN_DD = (42, 102, 31)
GREEN_SOFT = (237, 248, 232)
GREEN_LINE = (199, 230, 189)
AMBER = (242, 184, 75)
AMBER_D = (180, 83, 9)
AMBER_SOFT = (255, 247, 232)
AMBER_LINE = (248, 222, 170)
SHADOW_RGB = (15, 23, 42)

# ---------------------------------------------------------------------------
# Fonts
# ---------------------------------------------------------------------------
def _find_pingfang() -> str | None:
    candidates = [
        "/System/Library/Fonts/PingFang.ttc",
        "/System/Library/Fonts/Supplemental/PingFang.ttc",
        "/System/Library/AssetsV2/com_apple_MobileAsset_Font8/86ba2c91f017a3749571a82f2c6d890ac7ffb2fb.asset/AssetData/PingFang.ttc",
    ]
    candidates += sorted(glob.glob("/System/Library/AssetsV2/com_apple_MobileAsset_Font*/*/AssetData/PingFang.ttc"))
    for p in candidates:
        if os.path.exists(p):
            return p
    return None


PINGFANG = _find_pingfang()
if PINGFANG:
    FONT_PATHS = {
        "sc": (PINGFANG, 3),       # PingFang SC Regular
        "scm": (PINGFANG, 7),      # Medium
        "scb": (PINGFANG, 11),     # Semibold
        "num": ("/System/Library/Fonts/SFNS.ttf", 0),
        "mono": ("/System/Library/Fonts/SFNSMono.ttf", 0),
    }
else:
    # Fallback for non-macOS machines.
    FONT_PATHS = {
        "sc": ("/System/Library/Fonts/Hiragino Sans GB.ttc", 0),
        "scm": ("/System/Library/Fonts/Hiragino Sans GB.ttc", 2),
        "scb": ("/System/Library/Fonts/Hiragino Sans GB.ttc", 2),
        "num": ("/System/Library/Fonts/HelveticaNeue.ttc", 1),
        "mono": ("/System/Library/Fonts/Menlo.ttc", 0),
    }

# Variable-font weight (used for SF NS / SF Mono where available).
FONT_WEIGHTS = {"num": "Semibold", "mono": "Regular"}


@lru_cache(maxsize=None)
def _font(kind: str, size: int) -> ImageFont.FreeTypeFont:
    path, idx = FONT_PATHS[kind]
    f = ImageFont.truetype(path, int(round(size)), index=idx)
    w = FONT_WEIGHTS.get(kind)
    if w:
        try:
            f.set_variation_by_name(w)
        except Exception:
            pass
    return f


# ---------------------------------------------------------------------------
# Small animation helpers
# ---------------------------------------------------------------------------
def clamp(x, a=0.0, b=1.0):
    return max(a, min(b, x))


def ease_out(t):
    t = clamp(t)
    return 1 - (1 - t) ** 3


def ease_io(t):
    t = clamp(t)
    return t * t * (3 - 2 * t)


def ease_expo(t):
    t = clamp(t)
    return 1.0 if t >= 1 else 1 - 2 ** (-10 * t)


def appear(t, t0, dur=0.55):
    return ease_out(clamp((t - t0) / dur))


# ---------------------------------------------------------------------------
# Text / image compositing
# ---------------------------------------------------------------------------
@lru_cache(maxsize=8192)
def text_img(text, kind="sc", size=30, color=INK, tracking=0.0, line_gap=1.35, align="left"):
    if not text:
        return Image.new("RGBA", (1, 1), (0, 0, 0, 0))
    f = _font(kind, int(round(size)))
    ascent, descent = f.getmetrics()
    lines = text.split("\n")

    def line_width(s):
        if not s:
            return 0.0
        if tracking == 0:
            return f.getlength(s)
        return sum(f.getlength(ch) for ch in s) + tracking * (len(s) - 1)

    widths = [line_width(s) for s in lines]
    line_h = int(round(size * line_gap))
    total_h = line_h * (len(lines) - 1) + ascent + descent
    total_w = max(widths) if widths else 0
    pad = 6
    im = Image.new("RGBA", (int(math.ceil(total_w)) + 2 * pad, total_h + 2 * pad), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    fill = tuple(color) + ((255,) if len(color) == 3 else ())
    for i, s in enumerate(lines):
        if align == "center":
            x = pad + (total_w - widths[i]) / 2
        elif align == "right":
            x = pad + total_w - widths[i]
        else:
            x = pad
        y = pad + i * line_h + ascent
        if tracking == 0:
            d.text((x, y), s, font=f, fill=fill, anchor="ls")
        else:
            for ch in s:
                d.text((x, y), ch, font=f, fill=fill, anchor="ls")
                x += f.getlength(ch) + tracking
    bb = im.getbbox()
    if bb:
        im = im.crop(bb)
    return im


def _xy(x, y, w, h, anchor):
    if anchor[0] == "m":
        x -= w / 2
    elif anchor[0] == "r":
        x -= w
    if len(anchor) > 1:
        if anchor[1] == "m":
            y -= h / 2
        elif anchor[1] == "b":
            y -= h
    return int(round(x)), int(round(y))


def put(frame, img, x, y, anchor="lt", alpha=1.0, dx=0, dy=0):
    if alpha <= 0.003 or img is None:
        return
    if alpha < 1.0:
        img = img.copy()
        img.putalpha(img.getchannel("A").point(lambda v, a=alpha: int(v * a)))
    px, py = _xy(x + dx, y + dy, img.width, img.height, anchor)
    frame.alpha_composite(img, (px, py))


def txt(frame, text, x, y, size=30, kind="sc", color=INK, anchor="lt", alpha=1.0,
        tracking=0.0, line_gap=1.35, align="left", dx=0, dy=0):
    if alpha <= 0.003:
        return
    img = text_img(text, kind, size, color, tracking, line_gap, align)
    put(frame, img, x, y, anchor, alpha, dx, dy)


# ---------------------------------------------------------------------------
# Soft cards (white surface + rounded outline + blurred drop shadow)
# ---------------------------------------------------------------------------
# name -> (pad, blur, dy, alpha)
SHADOWS = {
    "none": (0, 0, 0, 0),
    "soft": (48, 14, 6, 16),
    "med": (64, 22, 10, 20),
    "strong": (86, 32, 14, 24),
}


@lru_cache(maxsize=512)
def card_sprite(w, h, r, fill=WHITE, border=LINE, shadow="soft"):
    pad, blur, dy, alpha = SHADOWS[shadow]
    ss = 2
    tw, th = w + 2 * pad, h + 2 * pad
    base = Image.new("RGBA", (tw * ss, th * ss), (0, 0, 0, 0))
    if shadow != "none" and alpha > 0:
        mask = Image.new("L", (tw * ss, th * ss), 0)
        md = ImageDraw.Draw(mask)
        md.rounded_rectangle((pad * ss, (pad + dy) * ss, (pad + w) * ss, (pad + dy + h) * ss),
                             radius=r * ss, fill=alpha)
        mask = mask.filter(ImageFilter.GaussianBlur(blur * ss))
        sh = Image.new("RGBA", base.size, SHADOW_RGB + (255,))
        sh.putalpha(mask)
        base.alpha_composite(sh)
    surface = Image.new("RGBA", base.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(surface)
    box = (pad * ss, pad * ss, (pad + w) * ss, (pad + h) * ss)
    f = None
    if fill is not None:
        f = tuple(fill) + ((255,) if len(fill) == 3 else ())
    o = None
    if border is not None:
        o = tuple(border) + ((255,) if len(border) == 3 else ())
    d.rounded_rectangle(box, radius=r * ss, fill=f, outline=o, width=ss if o else 0)
    base.alpha_composite(surface)
    if ss != 1:
        base = base.resize((tw, th), Image.Resampling.LANCZOS)
    return base


def card(frame, x, y, w, h, r=24, fill=WHITE, border=LINE, shadow="soft", alpha=1.0, dx=0, dy=0):
    pad = SHADOWS[shadow][0]
    spr = card_sprite(int(round(w)), int(round(h)), int(round(r)), tuple(fill) if fill else None,
                      tuple(border) if border else None, shadow)
    put(frame, spr, x - pad + dx, y - pad + dy, "lt", alpha)


def hline(frame, x0, x1, y, color=LINE, width=1):
    ImageDraw.Draw(frame).line([(int(x0), int(y)), (int(x1), int(y))], fill=tuple(color), width=width)


def vline(frame, x, y0, y1, color=LINE, width=1):
    ImageDraw.Draw(frame).line([(int(x), int(y0)), (int(x), int(y1))], fill=tuple(color), width=width)


def arrow_line(frame, p0, p1, color=LINE, width=2, head=10, alpha=1.0):
    if alpha <= 0.003:
        return
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    col = tuple(color) + (int(255 * alpha),)
    d.line([p0, p1], fill=col, width=width)
    ang = math.atan2(p1[1] - p0[1], p1[0] - p0[0])
    for da in (-0.52, 0.52):
        ax = p1[0] - head * math.cos(ang + da)
        ay = p1[1] - head * math.sin(ang + da)
        d.line([p1, (ax, ay)], fill=col, width=width)
    frame.alpha_composite(ov)


@lru_cache(maxsize=512)
def check_icon(size=26, color=GREEN_D, bg=GREEN_SOFT):
    ss = 3
    s = size * ss
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, s - 1, s - 1), fill=tuple(bg) + (255,))
    w = max(2, int(round(s * 0.10)))
    pts = [(s * 0.27, s * 0.52), (s * 0.43, s * 0.68), (s * 0.74, s * 0.34)]
    d.line(pts, fill=tuple(color) + (255,), width=w, joint="curve")
    return im.resize((size, size), Image.Resampling.LANCZOS)


def bullet_check(frame, x, y, size=28, alpha=1.0):
    put(frame, check_icon(size), x, y, "lt", alpha)


@lru_cache(maxsize=256)
def dot_icon(size=10, color=GREEN):
    ss = 3
    im = Image.new("RGBA", (size * ss, size * ss), (0, 0, 0, 0))
    ImageDraw.Draw(im).rounded_rectangle((0, 0, size * ss - 1, size * ss - 1),
                                         radius=3 * ss, fill=tuple(color) + (255,))
    return im.resize((size, size), Image.Resampling.LANCZOS)


@lru_cache(maxsize=256)
def mark_img(size=26):
    im = Image.open(LOGO_DIR / "puzzle-mark.png").convert("RGBA")
    im = im.crop(im.getbbox())
    return im.resize((size, size), Image.Resampling.LANCZOS)


@lru_cache(maxsize=256)
def logo_img(width=1200, dark_bg=False):
    """Full Puzzle lockup. dark_bg=False → for light backgrounds."""
    name = "puzzle-logo-dark.png" if dark_bg else "puzzle-logo-light.png"
    im = Image.open(LOGO_DIR / name).convert("RGBA")
    im = im.crop(im.getbbox())
    return im.resize((int(width), int(round(im.height * width / im.width))), Image.Resampling.LANCZOS)


# ---------------------------------------------------------------------------
# Background: essentially white, with two very faint tinted glows like the
# transparent wallpaper behind SCL's cards.
# ---------------------------------------------------------------------------
@lru_cache(maxsize=None)
def bg_img():
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    arr = np.full((H, W, 3), 255.0, np.float32)

    def glow(cx, cy, rad, color, strength):
        d2 = ((xx - cx) ** 2 + (yy - cy) ** 2) / (rad * rad)
        g = np.exp(-d2 * 1.8) * strength
        return g[..., None] * (np.array(color, np.float32) - 255.0)

    arr += glow(1710, 30, 760, (95, 174, 61), 0.055)
    arr += glow(170, 1060, 680, (242, 184, 75), 0.040)
    arr += glow(960, 520, 1200, (245, 247, 250), 0.70)
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).convert("RGBA")


# ---------------------------------------------------------------------------
# Top bar + floating dock (SCL-inspired app chrome)
# ---------------------------------------------------------------------------
DOCK_ITEMS = [("开场", "play"), ("目标", "target"), ("原理", "layers"), ("进展", "chart")]


@lru_cache(maxsize=64)
def dock_icon(name, color, size=22):
    ss = 3
    s = size * ss
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    col = tuple(color) + (255,)
    w = int(round(ss * 1.9))
    if name == "play":
        d.polygon([(s * 0.32, s * 0.20), (s * 0.76, s * 0.50), (s * 0.32, s * 0.80)], fill=col)
    elif name == "target":
        d.ellipse((s * 0.14, s * 0.14, s * 0.86, s * 0.86), outline=col, width=w)
        d.ellipse((s * 0.40, s * 0.40, s * 0.60, s * 0.60), fill=col)
    elif name == "layers":
        for dy in (-0.14, 0.12):
            pts = [(s * 0.50, s * (0.30 + dy)), (s * 0.84, s * (0.47 + dy)),
                   (s * 0.50, s * (0.64 + dy)), (s * 0.16, s * (0.47 + dy))]
            d.line(pts + [pts[0]], fill=col, width=w, joint="curve")
    elif name == "chart":
        for i, hh in enumerate((0.28, 0.48, 0.68)):
            x = s * (0.20 + i * 0.22)
            d.rounded_rectangle((x, s * (0.84 - hh), x + s * 0.14, s * 0.84),
                                radius=ss * 1.2, fill=col)
    return im.resize((size, size), Image.Resampling.LANCZOS)


def topbar(frame, alpha=1.0, show_line=True):
    if alpha <= 0.003:
        return
    mark = mark_img(25)
    put(frame, mark, 120, 43, "lt", alpha)
    txt(frame, "PUZZLE", 156, 47, 21, "scb", INK, "lt", alpha, tracking=1.1)
    txt(frame, "v0.1.0", 272, 49, 15, "mono", FAINT, "lt", alpha, tracking=0.4)
    txt(frame, "MINECRAFT 1.21.1   ·   MOD LOADER", 1800, 48, 15, "mono", MUTED, "rt", alpha, tracking=0.7)
    if show_line:
        line_alpha = clamp(alpha)
        hline(frame, 120, 1800, 86, tuple(int(255 * (1 - line_alpha) + c * line_alpha) for c in LINE), 1)


def draw_dock(frame, active: int | None, alpha=1.0, dy=0):
    if alpha <= 0.003:
        return
    w, h = 640, 82
    x, y = (W - w) // 2, 962 + dy
    card(frame, x, y, w, h, 41, WHITE, LINE, "strong", alpha)
    if active is not None:
        item_w = (w - 32) / 4
        px = x + 16 + item_w * active + 6
        card(frame, px, y + 12, item_w - 12, h - 24, 29, GREEN_SOFT, None, "none", alpha)
    item_w = (w - 32) / 4
    for i, (label, icon) in enumerate(DOCK_ITEMS):
        cx = x + 16 + item_w * (i + 0.5)
        on = active == i
        col = GREEN_D if on else MUTED
        ic = dock_icon(icon, col, 21)
        tw = text_img(label, "scm", 20, col, 0, 1.35, "left").width
        group = 21 + 9 + tw
        left = cx - group / 2
        put(frame, ic, left, y + h / 2, "lm", alpha)
        txt(frame, label, left + 30, y + h / 2 + 1, 20, "scm", col, "lm", alpha)


def chapter_of(name):
    if name in ("hook", "title"):
        return 0
    if name == "goal":
        return 1
    if name in ("arch", "classload", "adapters", "remap", "mixin", "isolation"):
        return 2
    if name in ("progress_a", "progress_b"):
        return 3
    return None


# ---------------------------------------------------------------------------
# Common scene pieces
# ---------------------------------------------------------------------------
def section_pill(frame, text, x=120, y=118, kind="scm", size=18, fg=GREEN_D, bg=GREEN_SOFT, h=34, alpha=1.0):
    img = text_img(text, kind, size, fg, 0, 1.35, "left")
    w = img.width + 28
    card(frame, x, y, w, h, h // 2, bg, None, "none", alpha)
    txt(frame, text, x + w / 2, y + h / 2, size, kind, fg, "mm", alpha)


def section(frame, t, marker, title, subtitle=None, title_size=64, sub_size=29, title_y=166, sub_y=252):
    a = appear(t, 0.10, 0.55)
    section_pill(frame, marker, 120, 116, alpha=a)
    a = appear(t, 0.22, 0.65)
    txt(frame, title, 120, title_y, title_size, "scb", INK, "lt", a, dy=14 * (1 - a))
    if subtitle:
        a = appear(t, 0.42, 0.7)
        txt(frame, subtitle, 120, sub_y, sub_size, "sc", MUTED, "lt", a, dy=10 * (1 - a))


# ---------------------------------------------------------------------------
# SHOT 0: hook — three loaders, one question
# ---------------------------------------------------------------------------
def shot_hook(frame, t):
    topbar(frame, appear(t, 0.10, 0.6))
    draw_dock(frame, 0, appear(t, 0.35, 0.6))
    a = appear(t, 0.35, 0.65)
    txt(frame, "MINECRAFT 1.21.1   /   MODDING TODAY", 960, 140, 18, "mono", MUTED, "mt", a, tracking=1.8)

    cards = [
        ("01", "FABRIC", "fabric.mod.json", GREEN_D),
        ("02", "NEOFORGE", "neoforge.mods.toml", AMBER_D),
        ("03", "FORGE", "mods.toml", (150, 103, 58)),
    ]
    cw, ch, gap = 370, 180, 40
    total = cw * 3 + gap * 2
    x0 = (W - total) // 2
    for i, (num, name, fname, accent) in enumerate(cards):
        ai = appear(t, 0.55 + i * 0.14, 0.6)
        if ai <= 0:
            continue
        x = x0 + i * (cw + gap)
        y = 228 + 26 * (1 - ai)
        card(frame, x, y, cw, ch, 26, WHITE, LINE, "med", ai)
        # small accent square and number
        card(frame, x + 30, y + 26, 26, 26, 8, accent, None, "none", ai)
        txt(frame, num, x + 43, y + 39, 12, "mono", WHITE, "mm", ai)
        # tiny 2x2 block motif
        for k in range(4):
            bx = x + cw - 78 + (k % 2) * 24
            by = y + 30 + (k // 2) * 24
            card(frame, bx, by, 17, 17, 5, accent if k in (0, 3) else LINE2, None, "none", ai)
        txt(frame, name, x + 30, y + 72, 33, "scb", INK, "lt", ai, tracking=0.5)
        txt(frame, fname, x + 30, y + 126, 15, "mono", MUTED, "lt", ai, tracking=0.1)

    # accent bar + headline
    a = appear(t, 1.65, 0.55)
    if a > 0:
        card(frame, 960 - 40, 498, 80, 8, 4, GREEN_D, None, "none", a)
    a = appear(t, 1.80, 0.75)
    txt(frame, "模组，不该分家。", 960, 586, 96, "scb", INK, "mm", a, dy=22 * (1 - a))
    a = appear(t, 2.65, 0.7)
    txt(frame, "一个模组，为什么只能选一边？", 960, 706, 34, "sc", MUTED, "mm", a, dy=12 * (1 - a))


# ---------------------------------------------------------------------------
# SHOT 1: title — SCL-home inspired hero card
# ---------------------------------------------------------------------------
def shot_title(frame, t):
    topbar(frame, appear(t, 0.05, 0.6))
    draw_dock(frame, 0, appear(t, 0.25, 0.6))

    a = appear(t, 0.15, 0.65)
    card(frame, 150, 132 + 24 * (1 - a), 1620, 760, 34, WHITE, LINE, "strong", a)
    x, y = 150, 132 + int(round(24 * (1 - a)))

    # top row
    a1 = appear(t, 0.35, 0.55)
    txt(frame, "当前版本", x + 70, y + 48, 19, "scm", MUTED, "lt", a1, tracking=0.5)
    # top right badge
    bx = x + 1550 - (text_img("0.1.0  ·  Development Snapshot", "scm", 17, AMBER_D).width + 30)
    card(frame, bx, y + 40, 1550 - (bx - x), 38, 19, AMBER_SOFT, AMBER_LINE, "none", a1)
    txt(frame, "0.1.0  ·  Development Snapshot", bx + 15, y + 59, 17, "scm", AMBER_D, "lm", a1)

    # logotype, clipped reveal
    logo = logo_img(1200)
    lx, ly = x + 62, y + 108
    p = ease_out(clamp((t - 0.45) / 1.15))
    if p > 0:
        crop = logo.crop((0, 0, max(1, int(logo.width * p)), logo.height))
        put(frame, crop, lx, ly, "lt", 1.0)
        if p < 0.999:
            vspan = Image.new("RGBA", (3, logo.height), GREEN_D + (255,))
            frame.alpha_composite(vspan, (lx + crop.width - 1, int(ly)))

    # tagline row
    a2 = appear(t, 0.95, 0.55)
    card(frame, x + 70, y + 335, 150, 38, 19, GREEN_SOFT, None, "none", a2)
    txt(frame, "MC 1.21.1", x + 145, y + 354, 18, "scm", GREEN_D, "mm", a2, tracking=0.2)
    txt(frame, "一个从零实现的模组加载器。", x + 242, y + 354, 28, "scm", INK2, "lm", a2, tracking=0.3)

    a3 = appear(t, 1.25, 0.55)
    hline(frame, x + 70, x + 1550, y + 406,
          tuple(int(255 * (1 - a3) + c * a3) for c in LINE), 1)

    # metadata row (SCL home-style)
    meta = [
        ("游戏版本", "1.21.1"),
        ("加载器", "Puzzle 0.1.0"),
        ("Java", "21+"),
        ("许可", "AGPL-3.0"),
    ]
    for i, (label, value) in enumerate(meta):
        ai = appear(t, 1.45 + i * 0.10, 0.5)
        cx = x + 70 + i * 370
        txt(frame, label, cx, y + 433, 18, "sc", MUTED, "lt", ai)
        txt(frame, value, cx, y + 466, 28, "scb", INK, "lt", ai, tracking=0.2)
        if i > 0:
            vline(frame, cx - 38, y + 430, y + 512,
                  tuple(int(255 * (1 - ai) + c * ai) for c in LINE), 1)

    a4 = appear(t, 1.75, 0.55)
    hline(frame, x + 70, x + 1550, y + 535,
          tuple(int(255 * (1 - a4) + c * a4) for c in LINE), 1)

    # big primary bar, like SCL's launch button but the claim of the project
    a5 = appear(t, 2.0, 0.65)
    bar_y = y + 575
    card(frame, x + 70, bar_y, 1480, 98, 20, GREEN_D, None, "none", a5)
    tri = Image.new("RGBA", (28, 28), (0, 0, 0, 0))
    ImageDraw.Draw(tri).polygon([(7, 4), (24, 14), (7, 24)], fill=(255, 255, 255, 255))
    put(frame, tri, x + 594, bar_y + 49, "lm", a5)
    txt(frame, "从零实现，不是套壳，也不是补丁。", x + 640, bar_y + 49, 31, "scb", WHITE, "lm", a5, tracking=0.3)


# ---------------------------------------------------------------------------
# SHOT 2: goal — one kernel, four mod formats
# ---------------------------------------------------------------------------
def shot_goal(frame, t):
    topbar(frame, 1.0)
    draw_dock(frame, 1, 1.0)
    section(frame, t, "01 / 目标", "一个内核，原生承载四种模组格式。",
            "不是套壳，也不是补丁。让同一份模组，不必改 jar、不必选边。", title_size=62, sub_size=28)

    # left: three hard constraints
    a = appear(t, 0.55, 0.6)
    card(frame, 120, 374, 600, 330, 28, WHITE, LINE, "med", a)
    txt(frame, "三条底线", 156, 402, 19, "scm", MUTED, "lt", a, tracking=0.4)
    items = ["不改模组 jar", "不改原版 jar", "只写 .puzzle 缓存"]
    for i, item in enumerate(items):
        ai = appear(t, 0.80 + i * 0.16, 0.5)
        yy = 462 + i * 68
        bullet_check(frame, 154, yy, 28, ai)
        txt(frame, item, 196, yy + 14, 27, "scm", INK, "lm", ai, tracking=0.2)
    hline(frame, 156, 684, 652, LINE, 1)
    txt(frame, "适配器层为不同生态划清边界，互不污染。", 156, 674, 19, "sc", MUTED, "lt", a)

    # right: kernel → four adapters
    a1 = appear(t, 0.65, 0.6)
    kx, ky, kw, kh = 1000, 358, 650, 120
    card(frame, kx, ky, kw, kh, 24, WHITE, GREEN_LINE, "med", a1)
    # a thin green accent at left
    card(frame, kx + 26, ky + 28, 62, 62, 16, GREEN_SOFT, None, "none", a1)
    put(frame, mark_img(36), kx + 57, ky + 59, "mm", a1)
    txt(frame, "PUZZLE KERNEL", kx + 112, ky + 34, 30, "scb", INK, "lt", a1, tracking=0.3)
    txt(frame, "类加载 · 依赖排序 · 生命周期 · 事件总线", kx + 112, ky + 78, 20, "sc", MUTED, "lt", a1)

    # connectors
    ab = appear(t, 1.25, 0.55)
    if ab > 0:
        bus_y = 566
        cxs = [1044, 1414]
        vline(frame, 1325, ky + kh, bus_y, LINE, 2)
        hline(frame, 1232, 1528, bus_y, LINE, 2)
        for i, cx in enumerate(cxs):
            vline(frame, cx, bus_y, 620, LINE, 2)

    formats = [
        ("NATIVE", "puzzle.mod.json", "原生格式", GREEN_D),
        ("FABRIC", "fabric.mod.json", "重映射", GREEN_D),
        ("NEOFORGE", "neoforge.mods.toml", "API shim", GREEN_D),
        ("FORGE", "mods.toml", "仅识别 · 路线图", AMBER_D),
    ]
    for i, (name, fname, note, accent) in enumerate(formats):
        ai = appear(t, 1.45 + i * 0.15, 0.55)
        cx = 1014 if i % 2 == 0 else 1384
        cy = 620 if i < 2 else 758
        card(frame, cx, cy, 340, 118, 22, WHITE, LINE, "soft", ai)
        card(frame, cx + 22, cy + 22, 10, 10, 3, accent, None, "none", ai)
        txt(frame, name, cx + 42, cy + 16, 26, "scb", INK, "lt", ai, tracking=0.2)
        txt(frame, fname, cx + 22, cy + 58, 15, "mono", MUTED, "lt", ai, tracking=0.1)
        txt(frame, note, cx + 22, cy + 84, 18, "sc", accent, "lt", ai, tracking=0.1)


# ---------------------------------------------------------------------------
# Reusable bits for the principle / progress scenes
# ---------------------------------------------------------------------------
CODE_BLUE = (37, 99, 235)
CODE_KW = (124, 58, 237)
CODE_COMMENT = (148, 163, 184)
CODE_GREEN = (55, 128, 41)
CODE_OK = (15, 123, 79)


def pill(frame, text, x, y, fg=GREEN_D, bg=GREEN_SOFT, size=18, kind="scm", h=34,
         pad=14, border=None, shadow="none", alpha=1.0):
    img = text_img(text, kind, size, fg, 0, 1.35, "left")
    w = img.width + 2 * pad
    hh = max(h, img.height + 10)
    card(frame, x, y, w, hh, hh // 2, bg, border, shadow, alpha)
    txt(frame, text, x + pad, y + hh / 2, size, kind, fg, "lm", alpha)
    return w


def chip_check(frame, text, x, y, size=20, kind="scm", fg=INK, bg=GREEN_SOFT, h=38, alpha=1.0):
    img = text_img(text, kind, size, fg, 0, 1.35, "left")
    w = img.width + 54
    card(frame, x, y, w, h, h // 2, bg, None, "none", alpha)
    put(frame, check_icon(22, GREEN_D, (255, 255, 255)), x + 14, y + h / 2, "lm", alpha)
    txt(frame, text, x + 42, y + h / 2, size, kind, fg, "lm", alpha)
    return w


def warn_icon(size=22):
    ss = 3
    s = size * ss
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, s - 1, s - 1), fill=AMBER_SOFT + (255,))
    d.ellipse((s * 0.42, s * 0.20, s * 0.58, s * 0.62), fill=AMBER_D + (255,))
    d.ellipse((s * 0.43, s * 0.72, s * 0.57, s * 0.84), fill=AMBER_D + (255,))
    return im.resize((size, size), Image.Resampling.LANCZOS)


def poly_arrow(frame, pts, p=1.0, color=LINE, width=2, head=10, alpha=1.0):
    if p <= 0 or alpha <= 0:
        return
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    col = tuple(color) + (int(255 * alpha),)
    segs = []
    total = 0.0
    for a, b in zip(pts, pts[1:]):
        ln = math.hypot(b[0] - a[0], b[1] - a[1])
        segs.append((a, b, ln))
        total += ln
    if total <= 0:
        return
    remain = total * clamp(p)
    last_a, last_b = pts[0], pts[0]
    for a, b, ln in segs:
        if remain <= 0:
            break
        f = min(1.0, remain / ln) if ln > 0 else 1.0
        e = (a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f)
        d.line([a, e], fill=col, width=width)
        last_a, last_b = a, e
        remain -= ln * f
    if p > 0.08:
        ang = math.atan2(last_b[1] - last_a[1], last_b[0] - last_a[0])
        for da in (-0.55, 0.55):
            hx = last_b[0] - head * math.cos(ang + da)
            hy = last_b[1] - head * math.sin(ang + da)
            d.line([last_b, (hx, hy)], fill=col, width=width)
    frame.alpha_composite(ov)


def code_line(frame, spans, x, y, size=22, kind="mono", alpha=1.0):
    cx = x
    for s, c in spans:
        img = text_img(s, kind, size, c)
        put(frame, img, cx, y, "lt", alpha)
        cx += img.width + 1


def num_text(value, size, color=INK, weight="Semibold"):
    """Render a number with SF NS at an explicit weight."""
    f = ImageFont.truetype(FONT_PATHS["num"][0], size)
    try:
        f.set_variation_by_name(weight)
    except Exception:
        try:
            f.set_variation_by_name("Regular")
        except Exception:
            pass
    key = ("__num__", str(value), size, tuple(color), weight)
    key = key + (id(f),)
    im = Image.new("RGBA", (size * (len(str(value)) + 2), int(size * 1.5)), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.text((6, int(size * 1.15)), str(value), font=f, fill=tuple(color) + (255,), anchor="ls")
    bb = im.getbbox()
    if bb:
        im = im.crop(bb)
    return im


def fmt_int(v):
    return f"{int(round(v)):,}"


def draw_topbar_dock(frame, active, alpha=1.0):
    topbar(frame, alpha)
    draw_dock(frame, active, alpha)


# ---------------------------------------------------------------------------
# SHOT 3: architecture — two phases, two JVMs
# ---------------------------------------------------------------------------
def shot_arch(frame, t):
    topbar(frame, 1.0)
    draw_dock(frame, 2, 1.0)
    section(frame, t, "02 / 原理", "两阶段启动，两个 JVM。",
            "可靠的工作目录、独立的 JVM 参数、加载器代码不进入游戏类空间。",
            title_size=62, sub_size=28)

    cw, gap, x0 = 318, 22, 120

    def phase(y, label, jvm, items, t0, accent, titles):
        a = appear(t, t0, 0.5)
        pill(frame, label, x0, y, fg=WHITE, bg=accent, size=15, kind="mono", h=30, pad=12, alpha=a)
        txt(frame, jvm, x0 + 176, y + 15, 23, "scb", INK, "lm", a)
        for i, (title, detail) in enumerate(items):
            ai = appear(t, t0 + 0.22 + i * 0.12, 0.55)
            cx = x0 + i * (cw + gap)
            cy = y + titles
            card(frame, cx, cy, cw, 120, 18, WHITE, LINE, "soft", ai)
            txt(frame, f"{i + 1:02d}", cx + 22, cy + 20, 14, "mono", accent, "lt", ai, tracking=0.4)
            txt(frame, title, cx + 22, cy + 44, 26, "scb", INK, "lt", ai)
            txt(frame, detail, cx + 22, cy + 86, 15, "mono", MUTED, "lt", ai, tracking=0.1)

    phase(330, "PHASE 01", "系统 JVM", [
        ("安装解析", "MinecraftInstall.resolve"),
        ("补库", "libraries + natives"),
        ("去混淆", "proguard → tiny v2"),
        ("缓存", "content-addressed"),
        ("启动子进程", "spawn Game JVM"),
    ], 0.55, GREEN_D, 50)

    # spawn child JVM arrow
    ap = appear(t, 1.85, 0.65)
    poly_arrow(frame, [(1326, 550), (1326, 630)], p=ap, color=GREEN, width=2, head=10)
    txt(frame, "spawn child JVM", 1350, 584, 17, "mono", GREEN_D, "lt", ap, tracking=0.2)

    phase(594, "PHASE 02", "游戏 JVM", [
        ("精确类加载", "GameClassLoader"),
        ("适配器", "ModAdapter ×4"),
        ("依赖排序", "depends / toposort"),
        ("生命周期", "onInitialize()"),
        ("调用游戏主类", "invoke main class"),
    ], 2.05, GREEN, 50)

    a = appear(t, 3.5, 0.6)
    put(frame, check_icon(26), 120, 806, "lt", a)
    txt(frame, "两阶段 = 可靠工作目录 + 独立 JVM 参数 + 类空间隔离", 158, 819, 26, "scm", INK2, "lm", a)
    txt(frame, "无需 -javaagent，也不用把加载器塞进游戏类路径。", 124, 856, 20, "sc", MUTED, "lt", a)


# ---------------------------------------------------------------------------
# SHOT 4: classloading — exact local set, child-first per name
# ---------------------------------------------------------------------------
def shot_classload(frame, t):
    topbar(frame, 1.0)
    draw_dock(frame, 2, 1.0)
    section(frame, t, "02 / 原理", "只认精确类名，不靠前缀猜测。",
            "GameClassLoader：名字在本地集合里就子优先，否则父优先。",
            title_size=62, sub_size=28)

    a = appear(t, 0.55, 0.6)
    card(frame, 120, 330, 770, 462, 26, WHITE, LINE, "med", a)
    txt(frame, "GameClassLoader.java", 152, 360, 17, "scm", INK2, "lt", a)
    hline(frame, 120, 890, 396, LINE, 1)
    lines = [
        [("public ", CODE_KW), ("Class<?> ", INK), ("findClass", CODE_GREEN), ("(String name) {", INK)],
        [("  ", INK), ("if", CODE_KW), (" (localSet.contains(name)) {", INK)],
        [("    // child-first: game + mod jars", CODE_COMMENT)],
        [("    ", INK), ("return", CODE_KW), (" ", INK), ("defineFromLocalJar", CODE_GREEN), ("(name);", INK)],
        [("  }", INK)],
        [("  // parent-first: ASM, log4j, netty ...", CODE_COMMENT)],
        [("  ", INK), ("return", CODE_KW), (" parent.loadClass(name);", INK)],
        [("}", INK)],
    ]
    for i, spans in enumerate(lines):
        ai = appear(t, 0.80 + i * 0.10, 0.45)
        txt(frame, f"{i + 1}", 144, 414 + i * 34, 14, "mono", (203, 213, 225), "lt", ai)
        code_line(frame, spans, 174, 414 + i * 34, 20, alpha=ai)
    a2 = appear(t, 1.65, 0.5)
    pill(frame, "LOCAL SET = GAME + MOD JARS", 152, 714, fg=GREEN_D, bg=GREEN_SOFT,
         size=14, kind="mono", h=32, pad=12, alpha=a2)
    txt(frame, "8,314 个真实类名", 680, 731, 18, "sc", MUTED, "rt", a2)

    # right: two precedence examples
    examples = [
        (940, 330, "IN LOCAL SET", "CHILD", "net.minecraft.server.MinecraftServer",
         "子优先 → 从游戏 / 模组 jar 定义", GREEN_LINE, GREEN_D, 0.95),
        (940, 510, "NOT IN LOCAL SET", "PARENT", "org.objectweb.asm.ClassReader",
         "父优先 → ASM / log4j / netty / guava", LINE, FAINT, 1.35),
    ]
    for i, (x, y, label, side, cls, sub, border, accent, t0) in enumerate(examples):
        ai = appear(t, t0, 0.6)
        card(frame, x, y + 20 * (1 - ai), 860, 158, 22, WHITE, border, "med", ai)
        txt(frame, label, x + 28, y + 30 + 20 * (1 - ai), 15, "mono", accent, "lt", ai, tracking=0.5)
        txt(frame, side, x + 832, y + 30 + 20 * (1 - ai), 15, "mono", accent, "rt", ai, tracking=0.8)
        txt(frame, cls, x + 28, y + 68 + 20 * (1 - ai), 22, "mono", INK, "lt", ai)
        txt(frame, sub, x + 28, y + 112 + 20 * (1 - ai), 20, "sc", MUTED, "lt", ai)

    a3 = appear(t, 2.35, 0.6)
    txt(frame, "只把真实存在的类放子优先集合；不会因为 com.mojang.* 前缀抢走库类。",
        120, 824, 21, "sc", INK2, "lt", a3)


# ---------------------------------------------------------------------------
# SHOT 5: adapters — one ModDescriptor, four ecosystems
# ---------------------------------------------------------------------------
def shot_adapters(frame, t):
    topbar(frame, 1.0)
    draw_dock(frame, 2, 1.0)
    section(frame, t, "02 / 原理", "四个适配器，一个 ModDescriptor。",
            "认领 jar、翻译元数据、准备 jar；其余交给内核。",
            title_size=62, sub_size=28)

    items = [
        ("ADAPTER 01", "NATIVE", "puzzle.mod.json", "原生格式", GREEN_D, False),
        ("ADAPTER 02", "FABRIC", "fabric.mod.json", "重映射", GREEN_D, False),
        ("ADAPTER 03", "NEOFORGE", "neoforge.mods.toml", "Mojmap + API shim", GREEN_D, False),
        ("ADAPTER 04", "FORGE", "mods.toml", "仅识别 + 解释", AMBER_D, True),
    ]
    cw, gap, x0, y0, ch = 404, 21, 120, 330, 190
    centers = []
    for i, (label, name, fname, note, accent, warn) in enumerate(items):
        ai = appear(t, 0.55 + i * 0.12, 0.55)
        x = x0 + i * (cw + gap)
        card(frame, x, y0 + 16 * (1 - ai), cw, ch, 22, WHITE, AMBER_LINE if warn else LINE, "soft", ai)
        cy = y0 + 16 * (1 - ai)
        txt(frame, label, x + 26, cy + 22, 14, "mono", accent, "lt", ai, tracking=0.5)
        txt(frame, name, x + 26, cy + 52, 36, "scb", INK, "lt", ai, tracking=0.3)
        txt(frame, fname, x + 26, cy + 106, 16, "mono", MUTED, "lt", ai, tracking=0.1)
        if warn:
            pill(frame, note, x + 26, cy + 134, fg=AMBER_D, bg=AMBER_SOFT, size=16, kind="scm",
                 h=30, pad=10, border=AMBER_LINE, alpha=ai)
        else:
            txt(frame, note, x + 26, cy + 138, 19, "sc", accent, "lt", ai)
        centers.append((x + cw / 2, cy + ch))

    ab = appear(t, 1.25, 0.7)
    bus_y = 558
    for cx, cyb in centers:
        poly_arrow(frame, [(cx, cyb), (cx, bus_y)], p=clamp((t - 1.25 - 0.04 * (cx / 400)) / 0.5),
                   color=LINE, width=2, head=0)
    poly_arrow(frame, [(centers[0][0], bus_y), (centers[-1][0], bus_y)], p=ab, color=LINE, width=2, head=0)
    poly_arrow(frame, [(960, bus_y), (960, 604)], p=appear(t, 1.75, 0.55), color=GREEN, width=2, head=10)

    a = appear(t, 1.95, 0.6)
    card(frame, 420, 606, 1080, 132, 22, WHITE, GREEN_LINE, "med", a)
    txt(frame, "ModDescriptor", 452, 626, 27, "scb", GREEN_D, "lt", a)
    txt(frame, "id · version · name · platform · jar", 452, 668, 15, "mono", MUTED, "lt", a, tracking=0.2)
    txt(frame, "entrypoints · depends · mixins · warnings", 452, 694, 15, "mono", MUTED, "lt", a, tracking=0.2)
    txt(frame, "统一契约", 1468, 640, 17, "scm", GREEN_D, "rt", a)

    poly_arrow(frame, [(960, 738), (960, 768)], p=appear(t, 2.35, 0.5), color=GREEN, width=2, head=10)

    ac = appear(t, 2.55, 0.6)
    card(frame, 360, 772, 1200, 116, 22, (247, 252, 244), GREEN_LINE, "soft", ac)
    put(frame, mark_img(36), 392, 830, "lm", ac)
    txt(frame, "PUZZLE CORE", 450, 792, 28, "scb", INK, "lt", ac, tracking=0.3)
    txt(frame, "类加载 / 依赖排序 / 生命周期 / 事件总线", 450, 834, 21, "sc", MUTED, "lt", ac)

    a4 = appear(t, 3.1, 0.55)
    txt(frame, "适配器互不污染；缺哪个生态，只影响那个生态的模组。", 120, 912, 20, "sc", MUTED, "lt", a4)


# ---------------------------------------------------------------------------
# Shot registry
# ---------------------------------------------------------------------------
SEGMENTS = [
    ("hook", 0.0, 6.0, shot_hook),
    ("title", 6.0, 6.0, shot_title),
    ("goal", 12.0, 9.0, shot_goal),
]


def render_segment(name, t, frame=None):
    """Render one scene locally into a fresh frame, or return its local bg."""
    base = bg_img().copy() if frame is None else frame
    for sname, start, dur, fn in SEGMENTS:
        if sname == name:
            fn(base, t)
            return base
    raise KeyError(name)


def render_frame(global_t, crossfade=0.28):
    """Render final frame at global time with soft crossfades at boundaries."""
    frame = None
    selected = None
    for sname, start, dur, fn in SEGMENTS:
        if start <= global_t < start + dur or (sname == SEGMENTS[-1][0] and global_t >= start):
            selected = (sname, start, dur, fn)
            break
    assert selected, global_t
    sname, start, dur, fn = selected
    # central crossfade around segment boundaries
    if global_t < start + crossfade / 2 and global_t > 0:
        prev = None
        for i, seg in enumerate(SEGMENTS):
            if seg[1] + seg[2] == start and i > 0:
                prev = seg
                break
        if prev:
            pname, pstart, pdur, pfn = prev
            a = clamp(global_t - (start - crossfade / 2)) / crossfade
            f_prev = bg_img().copy(); pfn(f_prev, (global_t - pstart))
            f_next = bg_img().copy(); fn(f_next, (global_t - start))
            frame = Image.blend(f_prev.convert("RGB"), f_next.convert("RGB"), ease_io(a)).convert("RGBA")
            return frame
    f = bg_img().copy()
    fn(f, global_t - start)
    return f


def save_png(img, path):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(path)


# ---------------------------------------------------------------------------
# QA stills
# ---------------------------------------------------------------------------
QA_STILLS = [
    ("hook", 4.4),
    ("title", 3.6),
    ("goal", 6.0),
]

if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "stills"
    if mode == "stills":
        STILLS.mkdir(parents=True, exist_ok=True)
        for sname, t in QA_STILLS:
            img = render_segment(sname, t)
            save_png(img, STILLS / f"{sname}.png")
            print("saved", STILLS / f"{sname}.png")
    elif mode == "frame":
        t = float(sys.argv[2])
        out = sys.argv[3]
        save_png(render_frame(t), out)
        print("saved", out)
    else:
        print("unknown mode", mode)
        sys.exit(1)
