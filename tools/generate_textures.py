#!/usr/bin/env python3
"""
VoodooCraft Authoritative Production Texture Generator.

Generates all 21 production RGBA PNG textures under
X:\\VoodooCraft\\src\\main\\resources\\assets\\voodoocraft\\textures\\:
  - 14 crisp native 32x32 item textures (Faithful-32x / Vanilla+ craft):
      * Tier 1 Straw:   raw_straw_effigy, straw_voodoo_doll (#S1), straw_voodoo_doll_bound (#S1)
      * Tier 2 Soul:    raw_soul_effigy, soul_voodoo_doll (#S1), soul_voodoo_doll_bound (#S1)
      * Tier 3 Abyssal: raw_abyssal_effigy, abyssal_voodoo_doll (#S1), abyssal_voodoo_doll_bound (#S1)
      * Companions:     taglock_needle, taglock_needle_filled, voodoo_pin, voodoo_ward, voodoo_grimoire
  - 7 crisp native 16x16 block textures (vanilla block scale):
      * voodoo_altar_top, voodoo_altar_side, voodoo_altar_bottom, voodoo_altar_cloth
      * ward_table_top, ward_table_side, ward_table_bottom

Also renders the final labeled QA showcase sheet:
  - X:\\VoodooCraft\\tools\\voodoocraft_final_32x32_sheet.png
  - copied to the agent artifact folder for visual QA.
"""

from __future__ import annotations

import math
import shutil
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, Dict, List, Optional, Tuple
from PIL import Image, ImageDraw, ImageFont

RGBA = Tuple[int, int, int, int]
Pt = Tuple[float, float]

PROJECT_ROOT = Path(r"X:\VoodooCraft")
TEXTURE_ROOT = PROJECT_ROOT / "src" / "main" / "resources" / "assets" / "voodoocraft" / "textures"
ITEM_DIR = TEXTURE_ROOT / "item"
BLOCK_DIR = TEXTURE_ROOT / "block"
FINAL_SHEET_PATH = PROJECT_ROOT / "tools" / "voodoocraft_final_32x32_sheet.png"
ARTIFACT_DIR = Path(
    r"C:\Users\danie\.gemini\antigravity\brain\fa448fe3-ee5b-4b8e-a801-ce34d6a79008"
)


def hx(code: str, a: int = 255) -> RGBA:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), a)


def blend_over(dst: RGBA, src: RGBA) -> RGBA:
    sa = src[3] / 255.0
    if sa <= 0.0:
        return dst
    if sa >= 1.0 or dst[3] == 0:
        return src
    da = dst[3] / 255.0
    out_a = sa + da * (1.0 - sa)
    if out_a <= 0.0:
        return (0, 0, 0, 0)
    r = int(round((src[0] * sa + dst[0] * da * (1.0 - sa)) / out_a))
    g = int(round((src[1] * sa + dst[1] * da * (1.0 - sa)) / out_a))
    b = int(round((src[2] * sa + dst[2] * da * (1.0 - sa)) / out_a))
    return (max(0, min(255, r)), max(0, min(255, g)), max(0, min(255, b)), int(round(out_a * 255)))


def render_grid_16(grid: List[str], palette: Dict[str, RGBA], name: str) -> Image.Image:
    if len(grid) != 16:
        raise ValueError(f"{name}: expected 16 rows, got {len(grid)}")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(grid):
        if len(row) != 16:
            raise ValueError(f"{name} row {y}: expected 16 cols, got {len(row)}")
        for x, ch in enumerate(row):
            if ch in (".", " "):
                continue
            px[x, y] = palette[ch]
    return img


# ---------------------------------------------------------------------------
# CURATED HUE-SHIFTED CLOTH & MATERIAL PALETTES (32x32)
# ---------------------------------------------------------------------------

@dataclass(frozen=True)
class ClothPalette:
    outline_dark: RGBA
    outline_lit: RGBA
    deep: RGBA
    shadow: RGBA
    mid: RGBA
    light: RGBA
    highlight: RGBA
    stitch: RGBA
    weave_strength: float = 0.09

    def shade(self, val: float) -> RGBA:
        if val < 0.20:
            return self.deep
        if val < 0.40:
            return self.shadow
        if val < 0.64:
            return self.mid
        if val < 0.84:
            return self.light
        return self.highlight


# Tier 1: Warm Golden-Tan Woven Burlap (Exact #S1)
PAL_STRAW_RAW = ClothPalette(
    outline_dark=hx("#2E1D0F"),
    outline_lit=hx("#4F331B"),
    deep=hx("#6E4A22"),
    shadow=hx("#946933"),
    mid=hx("#BA8E4D"),
    light=hx("#D9B46F"),
    highlight=hx("#F0D497"),
    stitch=hx("#4A2E14"),
    weave_strength=0.11,
)

PAL_STRAW_DOLL = ClothPalette(
    outline_dark=hx("#2C1B10"),
    outline_lit=hx("#4A2F1C"),
    deep=hx("#694626"),
    shadow=hx("#8F6438"),
    mid=hx("#B88B57"),
    light=hx("#D8B37E"),
    highlight=hx("#F0D6A8"),
    stitch=hx("#422816"),
    weave_strength=0.09,
)

# Tier 2: Deep Slate-Indigo Soul-Cloth
PAL_SOUL_RAW = ClothPalette(
    outline_dark=hx("#10141E"),
    outline_lit=hx("#242E42"),
    deep=hx("#222B3B"),
    shadow=hx("#313F54"),
    mid=hx("#455770"),
    light=hx("#617794"),
    highlight=hx("#829BB8"),
    stitch=hx("#2C5863"),
    weave_strength=0.10,
)

PAL_SOUL_DOLL = ClothPalette(
    outline_dark=hx("#0B101C"),
    outline_lit=hx("#1C2842"),
    deep=hx("#161E33"),
    shadow=hx("#222F4D"),
    mid=hx("#33476E"),
    light=hx("#4D6691"),
    highlight=hx("#708BB8"),
    stitch=hx("#38E8E4"),
    weave_strength=0.09,
)

# Tier 3: Luxurious Blackened Obsidian-Purple Velvet
PAL_ABYSSAL_RAW = ClothPalette(
    outline_dark=hx("#09060E"),
    outline_lit=hx("#211630"),
    deep=hx("#171021"),
    shadow=hx("#251A36"),
    mid=hx("#36264F"),
    light=hx("#4E396E"),
    highlight=hx("#6C5291"),
    stitch=hx("#7A5922"),
    weave_strength=0.09,
)

PAL_ABYSSAL_DOLL = ClothPalette(
    outline_dark=hx("#0A0610"),
    outline_lit=hx("#281A3D"),
    deep=hx("#191026"),
    shadow=hx("#2A1B40"),
    mid=hx("#402A5E"),
    light=hx("#5F4185"),
    highlight=hx("#8661B3"),
    stitch=hx("#E6B842"),
    weave_strength=0.08,
)

# Companion Ward: Protective Emerald-Green Woven Talisman Cloth
PAL_WARD_EMERALD = ClothPalette(
    outline_dark=hx("#0E2117"),
    outline_lit=hx("#1F4732"),
    deep=hx("#13452C"),
    shadow=hx("#1B6E44"),
    mid=hx("#269E60"),
    light=hx("#4AD188"),
    highlight=hx("#8CF2B6"),
    stitch=hx("#E8BA42"),
    weave_strength=0.08,
)

ROPE_HEMP = (hx("#3B210E"), hx("#633A19"), hx("#91592A"), hx("#BA7D42"))
ROPE_SOUL_DULL = (hx("#1D2D33"), hx("#314B54"), hx("#496F7A"), hx("#68939E"))
ROPE_SOUL = (hx("#132330"), hx("#1D4357"), hx("#267D8F"), hx("#49D4D9"))
ROPE_SOUL_BOUND = (hx("#1E204A"), hx("#3E3B8F"), hx("#38D6E8"), hx("#B5FFFF"))
ROPE_BRONZE_DULL = (hx("#2B1D0C"), hx("#523919"), hx("#7D5A2A"), hx("#A67D3F"))
ROPE_ABYSSAL_GOLD = (hx("#38230A"), hx("#785016"), hx("#C9942A"), hx("#FCE078"))
ROPE_WARD_GOLD = (hx("#472D0A"), hx("#8F6018"), hx("#DBA630"), hx("#FFF094"))

HEART_CRIMSON = (hx("#540B1A"), hx("#8C142B"), hx("#CC203D"), hx("#ED3E5B"), hx("#FF8FA3"))
HEART_AMETHYST = (hx("#2C0B54"), hx("#5A1A9E"), hx("#9434E6"), hx("#C96BFF"), hx("#F5CCFF"))
HEART_ABYSSAL = (hx("#4A0716"), hx("#8A102A"), hx("#D91E40"), hx("#FF4D66"), hx("#FFF2A6"))

PIN_BEADS: Dict[str, Tuple[RGBA, RGBA, RGBA, RGBA, RGBA]] = {
    "red":     (hx("#5C0818"), hx("#A60F2A"), hx("#E61E40"), hx("#FF526F"), hx("#FFE6EB")),
    "purple":  (hx("#3A0A66"), hx("#6D16BD"), hx("#AB38F5"), hx("#DE82FF"), hx("#FAF0FF")),
    "cyan":    (hx("#0B4352"), hx("#147D8F"), hx("#2CE0EB"), hx("#85FAFF"), hx("#F0FFFF")),
    "ruby_gold": (hx("#5C0A16"), hx("#AD1228"), hx("#F22442"), hx("#FF6B78"), hx("#FFF8D1")),
    "gold":    (hx("#5C3C0A"), hx("#9E6C16"), hx("#DBA32C"), hx("#FAD15C"), hx("#FFF8D1")),
}


# ---------------------------------------------------------------------------
# 32x32 PIXEL-ART ENGINE
# ---------------------------------------------------------------------------

def dist_to_segment(px: float, py: float, a: Pt, b: Pt) -> Tuple[float, float]:
    vx, vy = b[0] - a[0], b[1] - a[1]
    wx, wy = px - a[0], py - a[1]
    seg_len2 = vx * vx + vy * vy
    if seg_len2 < 1e-6:
        return math.hypot(wx, wy), 0.0
    t = max(0.0, min(1.0, (wx * vx + wy * vy) / seg_len2))
    cx, cy = a[0] + t * vx, a[1] + t * vy
    return math.hypot(px - cx, py - cy), t


def rot_pt(pt: Pt, pivot: Pt, deg: float, shift: Pt = (0.0, 0.0)) -> Pt:
    rad = math.radians(deg)
    ca, sa = math.cos(rad), math.sin(rad)
    dx, dy = pt[0] - pivot[0], pt[1] - pivot[1]
    return (
        pivot[0] + dx * ca - dy * sa + shift[0],
        pivot[1] + dx * sa + dy * ca + shift[1],
    )


def scale_pt(pt: Pt, pivot: Pt, factor: float) -> Pt:
    return (
        pivot[0] + (pt[0] - pivot[0]) * factor,
        pivot[1] + (pt[1] - pivot[1]) * factor,
    )


@dataclass
class BodyPart:
    name: str
    kind: str  # "ellipse" or "capsule"
    p0: Pt
    p1: Pt = (0.0, 0.0)
    r0: float = 3.0
    r1: float = 3.0
    angle_deg: float = 0.0
    z: int = 0
    pal_override: Optional[ClothPalette] = None

    def eval_sdf_and_normal(self, x: float, y: float) -> Tuple[float, float, float, float]:
        if self.kind == "ellipse":
            dx = x - self.p0[0]
            dy = y - self.p0[1]
            rad = math.radians(-self.angle_deg)
            ca, sa = math.cos(rad), math.sin(rad)
            lx = dx * ca - dy * sa
            ly = dx * sa + dy * ca
            rx = max(0.5, self.r0)
            ry = max(0.5, self.r1)
            q = math.hypot(lx / rx, ly / ry)
            sd = (q - 1.0) * min(rx, ry)
            h = max(0.0, 1.0 - q * q) ** 0.55 if q < 1.0 else 0.0
            if q > 1e-4:
                glx, gly = (lx / (rx * rx)), (ly / (ry * ry))
                ca2, sa2 = math.cos(-rad), math.sin(-rad)
                nx = glx * ca2 - gly * sa2
                ny = glx * sa2 + gly * ca2
                nlen = math.hypot(nx, ny)
                nx, ny = (nx / nlen, ny / nlen) if nlen > 1e-5 else (0.0, -1.0)
            else:
                nx, ny = 0.0, -1.0
            return sd, h, nx, ny
        else:
            d, t = dist_to_segment(x, y, self.p0, self.p1)
            r = self.r0 + (self.r1 - self.r0) * t
            sd = d - r
            q = d / max(0.5, r)
            h = max(0.0, 1.0 - q * q) ** 0.55 if q < 1.0 else 0.0
            cx = self.p0[0] + (self.p1[0] - self.p0[0]) * t
            cy = self.p0[1] + (self.p1[1] - self.p0[1]) * t
            nx, ny = x - cx, y - cy
            nlen = math.hypot(nx, ny)
            nx, ny = (nx / nlen, ny / nlen) if nlen > 1e-5 else (0.0, -1.0)
            return sd, h, nx, ny


class PixelCanvas32:
    """Discrete 32x32 pixel-art buffer with body-part cloth rendering and feature stamps."""

    def __init__(self, base_pal: ClothPalette) -> None:
        self.base_pal = base_pal
        self.buf: List[List[RGBA]] = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]
        self.body_mask: List[List[bool]] = [[False for _ in range(32)] for _ in range(32)]
        self.part_map: List[List[Optional[str]]] = [[None for _ in range(32)] for _ in range(32)]

    def in_bounds(self, x: int, y: int) -> bool:
        return 0 <= x < 32 and 0 <= y < 32

    def set_px(self, x: int, y: int, col: RGBA) -> None:
        if self.in_bounds(x, y):
            self.buf[y][x] = blend_over(self.buf[y][x], col)

    def put_px(self, x: int, y: int, col: RGBA) -> None:
        if self.in_bounds(x, y):
            self.buf[y][x] = col

    def render_body(
        self,
        parts: List[BodyPart],
        patch_fn: Optional[Callable[[int, int, str], Optional[ClothPalette]]] = None,
    ) -> None:
        sorted_parts = sorted(parts, key=lambda p: p.z)
        lx, ly = -0.62, -0.78

        cell_part: List[List[Optional[BodyPart]]] = [[None] * 32 for _ in range(32)]
        cell_shade: List[List[float]] = [[0.0] * 32 for _ in range(32)]
        cell_pal: List[List[ClothPalette]] = [[self.base_pal] * 32 for _ in range(32)]

        for y in range(32):
            for x in range(32):
                px, py = x + 0.5, y + 0.5
                best_part: Optional[BodyPart] = None
                best_h = -1.0
                best_z = -999
                best_n = (0.0, 0.0)
                overlap_higher = False

                for part in sorted_parts:
                    sd, h, nx, ny = part.eval_sdf_and_normal(px, py)
                    if sd <= 0.0:
                        if part.z > best_z or (part.z == best_z and h > best_h):
                            best_part = part
                            best_h = h
                            best_z = part.z
                            best_n = (nx, ny)
                    elif sd < 1.35 and best_part is not None and part.z > best_z:
                        overlap_higher = True

                if best_part is None:
                    continue

                self.body_mask[y][x] = True
                self.part_map[y][x] = best_part.name
                cell_part[y][x] = best_part

                pal = best_part.pal_override or self.base_pal
                if patch_fn is not None:
                    override = patch_fn(x, y, best_part.name)
                    if override is not None:
                        pal = override
                cell_pal[y][x] = pal

                nx, ny = best_n
                ndotl = (nx * lx + ny * ly) * 0.5 + 0.5
                shade = 0.24 + 0.42 * best_h + 0.34 * ndotl

                if 0.28 <= shade <= 0.78:
                    weave = 1.0 if ((x + y) % 2 == 0) else -1.0
                    if (x % 3 == 0) and (y % 2 == 0):
                        weave *= 0.6
                    shade += weave * pal.weave_strength

                if overlap_higher:
                    shade -= 0.16

                cell_shade[y][x] = max(0.0, min(1.0, shade))

        for y in range(32):
            for x in range(32):
                p = cell_part[y][x]
                if p is None:
                    continue
                pal = cell_pal[y][x]
                shade = cell_shade[y][x]
                for ox, oy in [(-1, 0), (0, -1)]:
                    nx, ny = x + ox, y + oy
                    if self.in_bounds(nx, ny):
                        np = cell_part[ny][nx]
                        if np is not None and np.z > p.z:
                            shade = max(0.0, shade - 0.19)
                        elif np is not None and np.name != p.name and np.z == p.z and p.name.startswith("leg"):
                            shade = max(0.0, shade - 0.12)
                self.put_px(x, y, pal.shade(shade))

        for y in range(32):
            for x in range(32):
                if self.body_mask[y][x]:
                    continue
                adj_pal: Optional[ClothPalette] = None
                lit_side = False
                for ox, oy in [(1, 0), (0, 1), (-1, 0), (0, -1)]:
                    nx, ny = x + ox, y + oy
                    if self.in_bounds(nx, ny) and self.body_mask[ny][nx]:
                        adj_pal = cell_pal[ny][nx]
                        if ox > 0 or oy > 0:
                            lit_side = True
                        break
                if adj_pal is not None:
                    self.put_px(x, y, adj_pal.outline_lit if lit_side else adj_pal.outline_dark)

    def draw_line_px(self, x0: int, y0: int, x1: int, y1: int, col: RGBA, only_body: bool = False) -> None:
        dx = abs(x1 - x0)
        dy = -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        x, y = x0, y0
        while True:
            if self.in_bounds(x, y) and (not only_body or self.body_mask[y][x]):
                self.set_px(x, y, col)
            if x == x1 and y == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x += sx
            if e2 <= dx:
                err += dx
                y += sy

    def stamp_seam_stitches(
        self,
        p0: Pt,
        p1: Pt,
        spacing: float = 2.6,
        col: Optional[RGBA] = None,
        cross: bool = True,
        only_body: bool = True,
        subtle_glow: Optional[RGBA] = None,
    ) -> None:
        col = col or self.base_pal.stitch
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        length = math.hypot(dx, dy)
        if length < 1e-4:
            return
        ux, uy = dx / length, dy / length
        px_dir, py_dir = -uy, ux

        steps = max(1, int(round(length * 1.4)))
        for i in range(steps + 1):
            t = i / steps
            x = int(round(p0[0] + dx * t))
            y = int(round(p0[1] + dy * t))
            if self.in_bounds(x, y) and (not only_body or self.body_mask[y][x]):
                if i % 2 == 0:
                    self.set_px(x, y, col)

        if cross:
            n_ticks = max(1, int(length / spacing))
            for k in range(1, n_ticks):
                dist = k * spacing
                cx = p0[0] + ux * dist
                cy = p0[1] + uy * dist
                tick_col = subtle_glow if (subtle_glow is not None and k % 2 == 1) else col
                for s in (-1.0, 0.0, 1.0):
                    tx = int(round(cx + px_dir * s))
                    ty = int(round(cy + py_dir * s))
                    if self.in_bounds(tx, ty) and (not only_body or self.body_mask[ty][tx]):
                        self.set_px(tx, ty, tick_col)

    def stamp_button_4hole(
        self,
        cx: int,
        cy: int,
        size: int = 5,
        style: str = "wood",
        glow: Optional[RGBA] = None,
        glow_core: Optional[RGBA] = None,
    ) -> None:
        """Crisp 5x5 or 4x4 4-hole sewn button in wood, forged_iron, obsidian_gold, or gold_ward."""
        if style == "forged_iron":
            rim, body, hi, thread = hx("#0C101A"), hx("#222B3D"), hx("#54688A"), hx("#38E6E6")
        elif style == "obsidian_gold":
            rim, body, hi, thread = hx("#120A1C"), hx("#261738"), hx("#FCE078"), hx("#FF4D38")
        elif style == "gold_ward":
            rim, body, hi, thread = hx("#6E4910"), hx("#DBA630"), hx("#FFF2A3"), hx("#4DF2FF")
        else:  # classic dark wood
            rim, body, hi, thread = hx("#1A110C"), hx("#3D281B"), hx("#734F37"), hx("#D9C7AA")

        if glow is not None:
            thread = glow

        if size >= 5:
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    if abs(dx) == 2 and abs(dy) == 2:
                        continue
                    x, y = cx + dx, cy + dy
                    self.put_px(x, y, rim if (abs(dx) == 2 or abs(dy) == 2) else body)
            self.put_px(cx - 1, cy - 1, hi)
            if glow is not None:
                self.put_px(cx, cy, glow_core or hx("#FFD6E0"))
                self.put_px(cx - 1, cy - 1, glow)
                self.put_px(cx + 1, cy + 1, glow)
                if style == "obsidian_gold":
                    # Gleaming antique gold inlay accents on dark obsidian button
                    self.put_px(cx - 1, cy - 2, hx("#E6B842"))
                    self.put_px(cx, cy - 2, hx("#FCE078"))
                    self.put_px(cx + 1, cy - 2, hx("#C9942A"))
                    self.put_px(cx - 2, cy - 1, hx("#E6B842"))
                    self.put_px(cx + 2, cy + 1, hx("#9E6D1A"))
            else:
                self.put_px(cx - 1, cy, hx("#110A14") if style == "obsidian_gold" else rim)
                self.put_px(cx + 1, cy, hx("#110A14") if style == "obsidian_gold" else rim)
                self.put_px(cx, cy - 1, thread)
                self.put_px(cx, cy + 1, hx("#110A14") if style == "obsidian_gold" else rim)
                self.put_px(cx, cy, thread)
                if style == "obsidian_gold":
                    self.put_px(cx - 1, cy - 2, hx("#E6B842"))
                    self.put_px(cx, cy - 2, hx("#FCE078"))
                    self.put_px(cx + 1, cy - 2, hx("#C9942A"))
                    self.put_px(cx - 2, cy - 1, hx("#E6B842"))
                    self.put_px(cx + 2, cy + 1, hx("#9E6D1A"))
        else:
            for dy in range(-1, 3):
                for dx in range(-1, 3):
                    x, y = cx + dx, cy + dy
                    if (dx in (-1, 2)) and (dy in (-1, 2)):
                        continue
                    is_edge = (dx in (-1, 2)) or (dy in (-1, 2))
                    self.put_px(x, y, rim if is_edge else body)
            if glow is not None:
                self.put_px(cx, cy, glow_core or hx("#FFD9E2"))
                self.put_px(cx + 1, cy + 1, glow)
                self.put_px(cx, cy + 1, glow)
            else:
                self.put_px(cx, cy, hi)
                self.put_px(cx + 1, cy + 1, thread)

    def stamp_x_eye(
        self,
        cx: int,
        cy: int,
        size: int = 3,
        col: Optional[RGBA] = None,
        glow: Optional[RGBA] = None,
        glow_core: Optional[RGBA] = None,
        dark_backing: bool = False,
    ) -> None:
        thread = glow if glow is not None else (col or hx("#21140E"))
        shadow = hx("#0D1221", 190) if dark_backing else hx("#1A0F14", 135)
        pts = (
            [(-1, -1), (0, 0), (1, 1), (2, 2), (2, -1), (1, 0), (0, 1), (-1, 2)]
            if size >= 4
            else [(-1, -1), (0, 0), (1, 1), (1, -1), (-1, 1)]
        )
        if dark_backing:
            for dx, dy in pts:
                for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                    self.set_px(cx + dx + ox, cy + dy + oy, shadow)
        else:
            for dx, dy in pts:
                self.set_px(cx + dx, cy + dy + 1, shadow)
        for dx, dy in pts:
            self.put_px(cx + dx, cy + dy, thread)
        if glow is not None:
            self.put_px(cx, cy, glow_core or hx("#FFE0E8"))

    def stamp_stitched_mouth(
        self,
        p0: Pt,
        p1: Pt,
        ticks: int = 3,
        col: RGBA = hx("#241610"),
        wide_bars: bool = True,
    ) -> None:
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        length = math.hypot(dx, dy)
        if length < 1e-4:
            return
        ux, uy = dx / length, dy / length
        px_d, py_d = -uy, ux
        self.draw_line_px(int(round(p0[0])), int(round(p0[1])),
                          int(round(p1[0])), int(round(p1[1])), col, only_body=True)
        if wide_bars and ticks > 0:
            for k in range(ticks):
                t = (k + 0.5) / ticks
                mx = p0[0] + dx * t
                my = p0[1] + dy * t
                for s in (-1.0, 1.0):
                    tx = int(round(mx + px_d * s))
                    ty = int(round(my + py_d * s))
                    if self.in_bounds(tx, ty) and self.body_mask[ty][tx]:
                        self.put_px(tx, ty, col)

    def stamp_heart_patch(
        self,
        cx: int,
        cy: int,
        heart_pal: Tuple[RGBA, RGBA, RGBA, RGBA, RGBA] = HEART_CRIMSON,
        stitch_col: Optional[RGBA] = hx("#F5ECE0"),
        star_core: bool = False,
    ) -> None:
        rim, dark, mid, bright, spec = heart_pal
        shape = [
            ".OO.OO.",
            "OkbObbO",
            "ObbbbdO",
            ".ObbdO.",
            "..OdO..",
            "...O...",
        ]
        ox, oy = cx - 3, cy - 2
        stitch_pts = [(1, 0), (5, 0), (0, 2), (6, 2), (3, 5)]

        for sy, row in enumerate(shape):
            for sx, ch in enumerate(row):
                if ch != ".":
                    x, y = ox + sx + 1, oy + sy + 1
                    if self.in_bounds(x, y) and self.body_mask[y][x]:
                        self.set_px(x, y, hx("#140812", 125))

        cmap = {"O": rim, "d": dark, "b": mid, "k": bright}
        for sy, row in enumerate(shape):
            for sx, ch in enumerate(row):
                if ch == ".":
                    continue
                x, y = ox + sx, oy + sy
                if self.in_bounds(x, y):
                    self.put_px(x, y, cmap[ch])
        self.put_px(ox + 1, oy + 1, spec)

        # Radiant Nether-Star gold sparkle core for Abyssal Tier 3!
        if star_core:
            self.put_px(ox + 3, oy + 2, hx("#FFFFFF"))
            self.put_px(ox + 2, oy + 2, hx("#FFE878"))
            self.put_px(ox + 4, oy + 2, hx("#FFE878"))
            self.put_px(ox + 3, oy + 1, hx("#FFE878"))
            self.put_px(ox + 3, oy + 3, hx("#F0B838"))

        if stitch_col is not None:
            for sx, sy in stitch_pts:
                x, y = ox + sx, oy + sy
                if self.in_bounds(x, y):
                    self.put_px(x, y, stitch_col)

    def stamp_diamond_seal(
        self,
        cx: int,
        cy: int,
        outer: RGBA,
        mid: RGBA,
        core: RGBA,
        rim: Optional[RGBA] = None,
    ) -> None:
        """Crisp stitched diamond rune seal (for dormant raw effigies or glowing Voodoo Ward)."""
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                m = abs(dx) + abs(dy)
                x, y = cx + dx, cy + dy
                if m == 3 and rim is not None:
                    self.put_px(x, y, rim)
                elif m == 2:
                    self.put_px(x, y, outer)
                elif m == 1:
                    self.put_px(x, y, mid)
                elif m == 0:
                    self.put_px(x, y, core)

    def stamp_rope_band(
        self,
        p0: Pt,
        p1: Pt,
        half_width: float = 1.05,
        rope_pal: Tuple[RGBA, RGBA, RGBA, RGBA] = ROPE_HEMP,
        accent_dot: Optional[RGBA] = None,
        only_body: bool = True,
    ) -> None:
        dark, mid, light, hi = rope_pal
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        length = math.hypot(dx, dy)
        if length < 1e-4:
            return
        ux, uy = dx / length, dy / length
        for y in range(32):
            for x in range(32):
                if only_body and not self.body_mask[y][x]:
                    continue
                d, t = dist_to_segment(x + 0.5, y + 0.5, p0, p1)
                if d <= half_width:
                    along = t * length
                    perp = (x + 0.5 - p0[0]) * (-uy) + (y + 0.5 - p0[1]) * ux
                    phase = int(math.floor(along * 1.1 + perp * 0.9)) % 3
                    if accent_dot is not None and abs(t - 0.5) < 0.14 and abs(perp) < 0.55:
                        self.put_px(x, y, accent_dot)
                    elif d > half_width - 0.35 and perp > 0:
                        self.put_px(x, y, dark)
                    elif phase == 0:
                        self.put_px(x, y, hi if perp < 0 else light)
                    elif phase == 1:
                        self.put_px(x, y, mid)
                    else:
                        self.put_px(x, y, dark)

    def stamp_straw_tufts(
        self,
        origin: Pt,
        angles_deg: List[float],
        length: float = 3.2,
    ) -> None:
        dark, mid, tip = hx("#7A5216"), hx("#C99A30"), hx("#F5D876")
        ox, oy = origin
        for ang in angles_deg:
            rad = math.radians(ang)
            ca, sa = math.cos(rad), math.sin(rad)
            steps = max(2, int(round(length)))
            for s in range(1, steps + 1):
                x = int(round(ox + ca * s))
                y = int(round(oy + sa * s))
                if not self.in_bounds(x, y):
                    continue
                self.put_px(x, y, dark if s == 1 else (tip if s == steps else mid))

    def stamp_sewing_pin(
        self,
        entry: Pt,
        angle_deg: float,
        length: float = 11.0,
        bead: str = "red",
        bead_large: bool = True,
        shaft_style: str = "steel",
        glow_halo: Optional[RGBA] = None,
    ) -> None:
        ex, ey = entry
        rad = math.radians(angle_deg)
        ux, uy = math.cos(rad), math.sin(rad)
        px_d, py_d = -uy, ux

        if shaft_style == "soul_cyan":
            s_hi, s_mid, s_dark = hx("#D6FFFF"), hx("#5CE8E8"), hx("#1A4859")
        elif shaft_style == "gold":
            s_hi, s_mid, s_dark = hx("#FFF4A8"), hx("#E3B038"), hx("#6B440E")
        elif shaft_style == "void_purple":
            s_hi, s_mid, s_dark = hx("#F2C4FF"), hx("#B566F2"), hx("#361759")
        else:
            s_hi, s_mid, s_dark = hx("#EEF4FF"), hx("#A9B6CC"), hx("#384254")

        ix, iy = int(round(ex)), int(round(ey))
        if glow_halo is not None:
            for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                self.set_px(ix + ox, iy + oy, glow_halo)
        self.put_px(ix, iy, hx("#14080E"))

        steps = max(5, int(round(length * 1.6)))
        shaft_end = length - (1.8 if bead_large else 1.4)
        for i in range(1, steps + 1):
            dist = (i / steps) * shaft_end
            sx = int(round(ex + ux * dist))
            sy = int(round(ey + uy * dist))
            sh_x = int(round(ex + ux * dist + px_d * 0.95))
            sh_y = int(round(ey + uy * dist + py_d * 0.95))
            if (sh_x, sh_y) != (sx, sy):
                self.put_px(sh_x, sh_y, s_dark)
            self.put_px(sx, sy, s_hi if i % 2 == 0 else s_mid)

        hx_c = int(round(ex + ux * length))
        hy_c = int(round(ey + uy * length))
        rim, b_dark, b_mid, b_bright, spec = PIN_BEADS[bead]

        if bead_large:
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    if abs(dx) == 2 and abs(dy) == 2:
                        continue
                    x, y = hx_c + dx, hy_c + dy
                    if abs(dx) == 2 or abs(dy) == 2:
                        self.put_px(x, y, rim)
                    elif dx <= 0 and dy <= 0:
                        self.put_px(x, y, b_bright)
                    elif dx == 1 and dy == 1:
                        self.put_px(x, y, b_dark)
                    else:
                        self.put_px(x, y, b_mid)
            self.put_px(hx_c - 1, hy_c - 1, spec)
        else:
            coords = [
                (-1, -1, b_bright), (0, -1, b_bright), (1, -1, b_mid),
                (-1,  0, b_bright), (0,  0, b_mid),    (1,  0, b_dark),
                (-1,  1, b_mid),    (0,  1, b_dark),   (1,  1, rim),
            ]
            for dx, dy, _ in coords:
                for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                    rx, ry = hx_c + dx + ox, hy_c + dy + oy
                    if abs(dx + ox) <= 2 and abs(dy + oy) <= 2:
                        if not (abs(dx + ox) == 2 and abs(dy + oy) == 2):
                            self.set_px(rx, ry, rim)
            for dx, dy, col in coords:
                self.put_px(hx_c + dx, hy_c + dy, col)
            self.put_px(hx_c - 1, hy_c - 1, spec)

    def stamp_sparks(self, pts: List[Tuple[int, int, RGBA]]) -> None:
        for x, y, col in pts:
            self.set_px(x, y, col)

    def to_image(self) -> Image.Image:
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        px = img.load()
        for y in range(32):
            for x in range(32):
                px[x, y] = self.buf[y][x]
        return img


# ---------------------------------------------------------------------------
# EXACT WINNING #S1 SKELETON (Classic 30 deg Diagonal, Head Top-Right)
# ---------------------------------------------------------------------------

def build_s1_skeleton() -> Tuple[List[BodyPart], dict]:
    """Exact winning #S1 30-degree diagonal #HD11 skeleton and anchor map."""
    pivot = (15.8, 16.5)
    angle_deg = 30.0
    scale = 0.96
    shift = (0.4, 0.2)

    def xform(pt: Pt) -> Pt:
        return rot_pt(scale_pt(pt, pivot, scale), pivot, angle_deg, shift)

    head_c = xform((16.0, 7.6))
    chest_c = xform((15.8, 15.2))
    waist_c = xform((15.8, 18.2))
    hips_c = xform((15.8, 20.8))

    arm_l0, arm_l1 = xform((11.8, 14.8)), xform((5.8, 17.0))
    arm_r0, arm_r1 = xform((19.8, 14.8)), xform((25.8, 16.5))
    leg_l0, leg_l1 = xform((13.2, 22.0)), xform((11.0, 28.6))
    leg_r0, leg_r1 = xform((18.2, 22.0)), xform((20.2, 28.6))

    parts = [
        BodyPart("leg_l", "capsule", leg_l0, leg_l1, 2.45 * scale, 2.05 * scale, z=1),
        BodyPart("leg_r", "capsule", leg_r0, leg_r1, 2.45 * scale, 2.05 * scale, z=1),
        BodyPart("arm_l", "capsule", arm_l0, arm_l1, 2.25 * scale, 1.88 * scale, z=2),
        BodyPart("arm_r", "capsule", arm_r0, arm_r1, 2.25 * scale, 1.88 * scale, z=2),
        BodyPart("chest", "ellipse", chest_c, r0=4.5 * scale, r1=3.5 * scale, angle_deg=angle_deg, z=3),
        BodyPart("waist", "ellipse", waist_c, r0=3.4 * scale, r1=2.2 * scale, angle_deg=angle_deg, z=3),
        BodyPart("hips",  "ellipse", hips_c,  r0=4.4 * scale, r1=3.0 * scale, angle_deg=angle_deg, z=3),
        BodyPart("head",  "ellipse", head_c,  r0=5.8 * scale, r1=5.25 * scale, angle_deg=angle_deg, z=4),
    ]

    rad = math.radians(angle_deg)
    ca, sa = math.cos(rad), math.sin(rad)

    def head_local(dx: float, dy: float) -> Pt:
        return (
            head_c[0] + (dx * ca - dy * sa) * scale,
            head_c[1] + (dx * sa + dy * ca) * scale,
        )

    anchors = {
        "head_c": head_c,
        "chest_c": chest_c,
        "waist_c": waist_c,
        "hips_c": hips_c,
        "arm_l0": arm_l0, "arm_l1": arm_l1,
        "arm_r0": arm_r0, "arm_r1": arm_r1,
        "leg_l0": leg_l0, "leg_l1": leg_l1,
        "leg_r0": leg_r0, "leg_r1": leg_r1,
        "eye_l": head_local(-2.45, -1.15),
        "eye_r": head_local(2.25, -1.05),
        "mouth_0": head_local(-2.1, 2.85),
        "mouth_1": head_local(1.85, 2.95),
        "crown_0": head_local(-1.7, -4.3),
        "crown_1": head_local(1.7, -4.3),
        "head_local": head_local,
        "neck_0": xform((13.0, 12.2)),
        "neck_1": xform((18.6, 12.2)),
        "rope_0": xform((12.3, 18.1)),
        "rope_1": xform((19.3, 18.2)),
        "heart_c": xform((15.4, 15.0)),
        "xform": xform,
    }
    return parts, anchors


# ---------------------------------------------------------------------------
# TIER 1: STRAW EFFIGY & VOODOO DOLL (EXACT #S1)
# ---------------------------------------------------------------------------

def make_raw_straw_effigy() -> Image.Image:
    """Dormant #S1-silhouette raw straw & burlap bundle tied with plain hemp twine."""
    c = PixelCanvas32(PAL_STRAW_RAW)
    parts, a = build_s1_skeleton()
    xf = a["xform"]
    c.render_body(parts)

    # Raw golden straw tufts poking out of unfinished bundle top, cuffs & feet!
    c.stamp_straw_tufts(a["head_local"](0.0, -4.8), [-80, -60, -40], length=3.2)
    c.stamp_straw_tufts(a["arm_l1"], [-170, -145], length=2.8)
    c.stamp_straw_tufts(a["arm_r1"], [35, 65], length=2.8)
    c.stamp_straw_tufts(a["leg_l1"], [125, 150], length=2.8)
    c.stamp_straw_tufts(a["leg_r1"], [75, 100], length=2.6)

    # Plain crossed hemp twine wrappings (no face, no heart, no pins — clearly raw!)
    c.stamp_rope_band(a["neck_0"], a["neck_1"], half_width=1.05, rope_pal=ROPE_HEMP)
    c.stamp_rope_band(xf((12.2, 13.0)), xf((19.2, 18.0)), half_width=0.95, rope_pal=ROPE_HEMP)
    c.stamp_rope_band(xf((19.2, 13.0)), xf((12.2, 18.0)), half_width=0.95, rope_pal=ROPE_HEMP)
    c.stamp_rope_band(a["rope_0"], a["rope_1"], half_width=1.1, rope_pal=ROPE_HEMP)
    c.stamp_rope_band(xf((7.8, 14.5)), xf((9.2, 18.0)), half_width=0.85, rope_pal=ROPE_HEMP)
    c.stamp_rope_band(xf((22.2, 14.2)), xf((23.8, 17.8)), half_width=0.85, rope_pal=ROPE_HEMP)
    # Single diagonal twine wrap across raw bundle head (clearly faceless/dormant!)
    c.stamp_rope_band(a["head_local"](-4.5, -2.0), a["head_local"](4.5, 2.2),
                      half_width=0.85, rope_pal=ROPE_HEMP)
    return c.to_image()


def make_straw_voodoo_doll(bound: bool) -> Image.Image:
    """Exact #S1 winning Classic 30 deg Diagonal Straw Voodoo Doll (Unbound / Bound)."""
    c = PixelCanvas32(PAL_STRAW_DOLL)
    parts, a = build_s1_skeleton()
    c.render_body(parts)

    c.stamp_seam_stitches(a["crown_0"], a["crown_1"], spacing=2.0,
                          col=PAL_STRAW_DOLL.stitch, cross=False)
    c.stamp_rope_band(a["rope_0"], a["rope_1"], half_width=1.05 * 0.96, rope_pal=ROPE_HEMP)

    ex_l, ey_l = int(round(a["eye_l"][0])), int(round(a["eye_l"][1]))
    ex_r, ey_r = int(round(a["eye_r"][0])), int(round(a["eye_r"][1]))
    c.stamp_x_eye(ex_l, ey_l, size=3, glow=hx("#FF3355") if bound else None)
    c.stamp_button_4hole(ex_r, ey_r, size=5, style="wood", glow=hx("#FF3355") if bound else None)
    c.stamp_stitched_mouth(a["mouth_0"], a["mouth_1"], ticks=3, wide_bars=True)

    hx_c, hy_c = int(round(a["heart_c"][0])), int(round(a["heart_c"][1]))
    c.stamp_heart_patch(hx_c, hy_c, heart_pal=HEART_CRIMSON, stitch_col=hx("#F5ECE0"))

    if bound:
        c.stamp_sewing_pin(
            a["heart_c"],
            angle_deg=-142.0,
            length=11.0,
            bead="red",
            bead_large=True,
            shaft_style="steel",
            glow_halo=hx("#FF385C", 160),
        )
    return c.to_image()


# ---------------------------------------------------------------------------
# TIER 2: SOUL EFFIGY & VOODOO DOLL (#S1 Soul-Cursed Evolution)
# ---------------------------------------------------------------------------

def make_raw_soul_effigy() -> Image.Image:
    """Dormant #S1-silhouette dark slate-indigo soul-cloth bundle w/ dull unlit chest seal."""
    c = PixelCanvas32(PAL_SOUL_RAW)
    parts, a = build_s1_skeleton()
    xf = a["xform"]
    c.render_body(parts)

    # Dusty grey-teal dormant twine wraps (no eyes, no mouth, no pins!)
    c.stamp_rope_band(a["neck_0"], a["neck_1"], half_width=1.05, rope_pal=ROPE_SOUL_DULL)
    c.stamp_rope_band(a["rope_0"], a["rope_1"], half_width=1.1, rope_pal=ROPE_SOUL_DULL)
    c.stamp_rope_band(xf((8.2, 14.6)), xf((9.5, 17.8)), half_width=0.85, rope_pal=ROPE_SOUL_DULL)
    c.stamp_rope_band(xf((22.0, 14.3)), xf((23.5, 17.6)), half_width=0.85, rope_pal=ROPE_SOUL_DULL)
    c.stamp_seam_stitches(a["head_local"](-3.2, -0.5), a["head_local"](3.2, 0.8),
                          spacing=2.4, col=hx("#3A5A63"), cross=True)
    # Dull unlit amethyst-slate diamond thread seal in chest
    hx_c, hy_c = int(round(a["heart_c"][0])), int(round(a["heart_c"][1]))
    c.stamp_diamond_seal(hx_c, hy_c, outer=hx("#384B59"), mid=hx("#544A6E"),
                         core=hx("#746894"), rim=hx("#1A2230"))
    return c.to_image()


def make_soul_voodoo_doll(bound: bool) -> Image.Image:
    """Tier 2 Soul Voodoo Doll in exact #S1 30-deg silhouette: slate-indigo soul-cloth & glowing cyan/amethyst craft."""
    c = PixelCanvas32(PAL_SOUL_DOLL)
    parts, a = build_s1_skeleton()
    c.render_body(parts)

    # Soul-cyan whip-stitching along crown & limb seams
    cyan_seam = hx("#6BFFFF") if bound else hx("#2CCEC9")
    c.stamp_seam_stitches(a["crown_0"], a["crown_1"], spacing=2.0, col=cyan_seam, cross=False)
    c.stamp_seam_stitches(a["arm_l0"], a["arm_l1"], spacing=2.8, col=hx("#1D6E7A"),
                          cross=True, subtle_glow=hx("#5CF7F7") if bound else hx("#2EC4C4"))
    c.stamp_seam_stitches(a["leg_l0"], a["leg_l1"], spacing=2.8, col=hx("#1D6E7A"),
                          cross=True, subtle_glow=hx("#D475FF") if bound else hx("#2EC4C4"))

    # Twisted dark soul-rope waist belt
    c.stamp_rope_band(
        a["rope_0"],
        a["rope_1"],
        half_width=1.08 * 0.96,
        rope_pal=ROPE_SOUL_BOUND if bound else ROPE_SOUL,
    )

    # Glowing cyan X-stitch left eye + dark forged-iron 5x5 4-hole button right eye
    ex_l, ey_l = int(round(a["eye_l"][0])), int(round(a["eye_l"][1]))
    ex_r, ey_r = int(round(a["eye_r"][0])), int(round(a["eye_r"][1]))
    c.stamp_x_eye(
        ex_l, ey_l, size=3,
        glow=hx("#63FFFF") if bound else hx("#40F0EB"),
        glow_core=hx("#FFFFFF") if bound else hx("#D6FFFF"),
        dark_backing=True,
    )
    c.stamp_button_4hole(
        ex_r, ey_r, size=5, style="forged_iron",
        glow=hx("#52FAFF") if bound else None,
        glow_core=hx("#FFFFFF"),
    )
    c.stamp_stitched_mouth(a["mouth_0"], a["mouth_1"], ticks=3,
                           col=hx("#131B2B"), wide_bars=True)

    # Glowing violet-amethyst & cyan-whip-stitched heart patch
    hx_c, hy_c = int(round(a["heart_c"][0])), int(round(a["heart_c"][1]))
    c.stamp_heart_patch(
        hx_c, hy_c,
        heart_pal=HEART_AMETHYST,
        stitch_col=hx("#7AFFFF") if bound else hx("#3AE6E0"),
    )

    if bound:
        # Gleaming soul-cyan needle w/ glowing amethyst-purple glass bead piercing the heart!
        c.stamp_sewing_pin(
            a["heart_c"],
            angle_deg=-142.0,
            length=11.0,
            bead="purple",
            bead_large=True,
            shaft_style="soul_cyan",
            glow_halo=hx("#4DF7FF", 170),
        )
        # Subtle soul-fire cyan & violet sparks
        c.stamp_sparks([
            (11, 5, hx("#4DF7FF", 190)),
            (28, 12, hx("#C95CFF", 185)),
            (6, 21, hx("#4DF7FF", 175)),
            (23, 25, hx("#B847FF", 180)),
            (15, 2, hx("#94FFFF", 170)),
        ])
    return c.to_image()


# ---------------------------------------------------------------------------
# TIER 3: ABYSSAL EFFIGY & VOODOO DOLL (#S1 Boss-Tier Endgame!)
# ---------------------------------------------------------------------------

def make_raw_abyssal_effigy() -> Image.Image:
    """Dormant #S1-silhouette blackened obsidian-velvet effigy w/ dark bronze-gold bindings & dull crimson seal."""
    c = PixelCanvas32(PAL_ABYSSAL_RAW)
    parts, a = build_s1_skeleton()
    xf = a["xform"]
    c.render_body(parts)

    # Tarnished dark bronze-gold bindings (dormant before Abyssal Altar ritual)
    c.stamp_rope_band(a["neck_0"], a["neck_1"], half_width=1.05, rope_pal=ROPE_BRONZE_DULL)
    c.stamp_rope_band(a["rope_0"], a["rope_1"], half_width=1.12, rope_pal=ROPE_BRONZE_DULL)
    c.stamp_rope_band(xf((8.2, 14.6)), xf((9.5, 17.8)), half_width=0.85, rope_pal=ROPE_BRONZE_DULL)
    c.stamp_rope_band(xf((22.0, 14.3)), xf((23.5, 17.6)), half_width=0.85, rope_pal=ROPE_BRONZE_DULL)
    c.stamp_seam_stitches(a["head_local"](-3.2, -0.4), a["head_local"](3.2, 0.8),
                          spacing=2.5, col=hx("#8C6626"), cross=True)
    # Dull dormant deep-crimson diamond seal in chest
    hx_c, hy_c = int(round(a["heart_c"][0])), int(round(a["heart_c"][1]))
    c.stamp_diamond_seal(hx_c, hy_c, outer=hx("#4A1220"), mid=hx("#751B30"),
                         core=hx("#9C243D"), rim=hx("#1A0B14"))
    return c.to_image()


def make_abyssal_voodoo_doll(bound: bool) -> Image.Image:
    """Tier 3 Abyssal Voodoo Doll in exact #S1 30-deg silhouette: obsidian velvet, gold-netherite seams, star-heart."""
    c = PixelCanvas32(PAL_ABYSSAL_DOLL)
    parts, a = build_s1_skeleton()
    hl = a["head_local"]
    c.render_body(parts)

    # Gleaming golden-netherite limb stitches (subtle eldritch gold-violet glow when bound)
    gold_dark = hx("#8F621A")
    gold_glow = hx("#FFF08A") if bound else hx("#E6B842")
    c.stamp_seam_stitches(a["arm_l0"], a["arm_l1"], spacing=2.6, col=gold_dark, cross=True, subtle_glow=gold_glow)
    c.stamp_seam_stitches(a["arm_r0"], a["arm_r1"], spacing=2.6, col=gold_dark, cross=True, subtle_glow=gold_glow)
    c.stamp_seam_stitches(a["leg_l0"], a["leg_l1"], spacing=2.8, col=gold_dark, cross=True,
                          subtle_glow=hx("#EB75FF") if bound else gold_glow)
    c.stamp_seam_stitches(a["leg_r0"], a["leg_r1"], spacing=2.8, col=gold_dark, cross=True, subtle_glow=gold_glow)

    # Crisp tiny gilded 3-point stitched crown / royal trim along top brow of tilted #S1 head!
    crown_px: List[Tuple[int, int, RGBA]] = []
    crown_base_l = hl(-2.8, -3.9)
    crown_base_r = hl(2.8, -3.9)
    # Collect crown pixels first so we can stamp a crisp 1px dark outline behind them
    for s in range(0, 9):
        t = s / 8.0
        cx_p = int(round(crown_base_l[0] + (crown_base_r[0] - crown_base_l[0]) * t))
        cy_p = int(round(crown_base_l[1] + (crown_base_r[1] - crown_base_l[1]) * t))
        crown_px.append((cx_p, cy_p, hx("#D9A532")))
    for dx_pt, tip_y in [(-2.4, -5.6), (0.0, -6.2), (2.4, -5.6)]:
        p_b = hl(dx_pt, -4.1)
        p_t = hl(dx_pt, tip_y)
        for s in range(1, 4):
            t = s / 3.0
            px_c = int(round(p_b[0] + (p_t[0] - p_b[0]) * t))
            py_c = int(round(p_b[1] + (p_t[1] - p_b[1]) * t))
            col_c = (hx("#FFF7BA") if bound else hx("#FCE078")) if s == 3 else hx("#E6B43E")
            crown_px.append((px_c, py_c, col_c))
    crown_coords = {(x, y) for x, y, _ in crown_px}
    for x, y, _ in crown_px:
        for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
            nx, ny = x + ox, y + oy
            if (nx, ny) not in crown_coords and c.in_bounds(nx, ny) and not c.body_mask[ny][nx]:
                c.put_px(nx, ny, hx("#0A0610"))
    for x, y, col_c in crown_px:
        c.put_px(x, y, col_c)

    # Ornate dark-gold waist belt with subtle echo-cyan arcane thread gem accents!
    c.stamp_rope_band(
        a["rope_0"],
        a["rope_1"],
        half_width=1.12 * 0.96,
        rope_pal=ROPE_ABYSSAL_GOLD,
        accent_dot=hx("#4DF5F0"),
    )
    # Tiny flanking echo-cyan stitches on waist edges
    for frac in (0.2, 0.8):
        ex = int(round(a["rope_0"][0] + (a["rope_1"][0] - a["rope_0"][0]) * frac))
        ey = int(round(a["rope_0"][1] + (a["rope_1"][1] - a["rope_0"][1]) * frac))
        c.put_px(ex, ey, hx("#36E0DE"))

    # Blazing crimson-gold X-stitch left eye + gilded 5x5 4-hole gold/obsidian button right eye!
    ex_l, ey_l = int(round(a["eye_l"][0])), int(round(a["eye_l"][1]))
    ex_r, ey_r = int(round(a["eye_r"][0])), int(round(a["eye_r"][1]))
    c.stamp_x_eye(
        ex_l, ey_l, size=3,
        glow=hx("#FF3329") if bound else hx("#E0283E"),
        glow_core=hx("#FFF799") if bound else hx("#FFE066"),
    )
    c.stamp_button_4hole(
        ex_r, ey_r, size=5, style="obsidian_gold",
        glow=hx("#FF3B2F") if bound else None,
        glow_core=hx("#FFF799"),
    )
    c.stamp_stitched_mouth(a["mouth_0"], a["mouth_1"], ticks=3,
                           col=hx("#A6751E") if bound else hx("#120A1A"), wide_bars=True)

    # Radiant crimson & Nether-Star-gold stitched heart core!
    hx_c, hy_c = int(round(a["heart_c"][0])), int(round(a["heart_c"][1]))
    c.stamp_heart_patch(
        hx_c, hy_c,
        heart_pal=HEART_ABYSSAL,
        stitch_col=hx("#FFF08A") if bound else hx("#E6B842"),
        star_core=True,
    )

    if bound:
        # Second crossed glowing void-amethyst pin (entering from right, forming unmistakable boss-tier X!)
        c.stamp_sewing_pin(
            (a["heart_c"][0] + 0.8, a["heart_c"][1] + 0.5),
            angle_deg=-15.0,
            length=9.6,
            bead="purple",
            bead_large=False,
            shaft_style="void_purple",
            glow_halo=hx("#D652FF", 150),
        )
        # Primary ornate gilded ruby-and-starlight ritual needle plunging straight through heart!
        c.stamp_sewing_pin(
            a["heart_c"],
            angle_deg=-142.0,
            length=11.4,
            bead="ruby_gold",
            bead_large=True,
            shaft_style="gold",
            glow_halo=hx("#FFE066", 175),
        )
        # Subtle floating gold, void-magenta & echo-cyan abyssal embers!
        c.stamp_sparks([
            (11, 4, hx("#FFE36E", 200)),
            (28, 12, hx("#E866FF", 195)),
            (5, 20, hx("#42F5F0", 185)),
            (22, 27, hx("#FFE36E", 190)),
            (15, 2, hx("#FF4D6A", 180)),
            (27, 23, hx("#D952FF", 180)),
        ])
    return c.to_image()


# ---------------------------------------------------------------------------
# COMPANION RITUAL ITEMS (NATIVE 32x32)
# ---------------------------------------------------------------------------

def make_taglock_needle(filled: bool) -> Image.Image:
    """Crisp 32x32 diagonal glass-vial extraction needle (clear vs filled w/ glowing crimson-magenta essence)."""
    buf: List[List[RGBA]] = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]

    def put(x: int, y: int, col: RGBA) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = col

    def blend(x: int, y: int, col: RGBA) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = blend_over(buf[y][x], col)

    # Axis runs 45 deg from bottom-left needle tip (3, 28) to top-right plunger (27, 4)
    # Parameter u along needle from tip (0) to plunger end (34), v perpendicular (+v = bottom-right, -v = top-left)
    ox, oy = 3.5, 28.5
    ux, uy = math.sqrt(0.5), -math.sqrt(0.5)
    vx, vy = math.sqrt(0.5), math.sqrt(0.5)

    # First compute exact solid mask + material layer per pixel
    layer: List[List[Optional[str]]] = [[None] * 32 for _ in range(32)]
    coords_uv: List[List[Tuple[float, float]]] = [[(0.0, 0.0)] * 32 for _ in range(32)]

    for y in range(32):
        for x in range(32):
            dx, dy = (x + 0.5) - ox, (y + 0.5) - oy
            u = dx * ux + dy * uy
            v = dx * vx + dy * vy
            coords_uv[y][x] = (u, v)

            # 1. Razor-sharp beveled silver needle shaft: u in [0.0 .. 11.2]
            if 0.0 <= u <= 11.2:
                half_w = 0.45 + 0.055 * u
                if abs(v) <= half_w:
                    layer[y][x] = "needle"
            # 2. Lower brass collar / nozzle: u in [10.8 .. 13.4]
            if 10.8 <= u <= 13.4 and abs(v) <= 2.35:
                layer[y][x] = "brass_low"
            # 3. Glass vial barrel: u in [13.2 .. 24.4], radius 3.15
            if 13.2 <= u <= 24.4 and abs(v) <= 3.15:
                layer[y][x] = "glass"
            # 4. Cork stopper inside top of vial + upper brass rim: u in [23.8 .. 26.8]
            if 23.8 <= u <= 25.4 and abs(v) <= 2.9:
                layer[y][x] = "cork"
            if 25.2 <= u <= 26.8 and abs(v) <= 3.35:
                layer[y][x] = "brass_top"
            # 5. Twine-wrapped bone/wood plunger rod & T-handle: u in [26.8 .. 32.8]
            if 26.8 <= u <= 30.8 and abs(v) <= 1.35:
                layer[y][x] = "plunger_rod"
            if 30.5 <= u <= 32.8 and abs(v) <= 3.2:
                layer[y][x] = "plunger_cap"

    # Paint each layer cleanly
    for y in range(32):
        for x in range(32):
            mat = layer[y][x]
            if mat is None:
                continue
            u, v = coords_uv[y][x]

            if mat == "needle":
                if v < -0.15:
                    put(x, y, hx("#F2F8FF"))
                elif v < 0.35:
                    put(x, y, hx("#B3C2D6"))
                else:
                    put(x, y, hx("#5A687D"))

            elif mat in ("brass_low", "brass_top"):
                if v < -1.1:
                    put(x, y, hx("#FCE38A"))
                elif v < 0.5:
                    put(x, y, hx("#D9A336"))
                elif v < 1.8:
                    put(x, y, hx("#96651A"))
                else:
                    put(x, y, hx("#5E3B0C"))

            elif mat == "cork":
                if v < -0.8:
                    put(x, y, hx("#C99252"))
                elif v < 0.9:
                    put(x, y, hx("#996632"))
                else:
                    put(x, y, hx("#633D1A"))

            elif mat == "plunger_rod":
                # Twine wrap ridges
                if int(math.floor(u)) % 2 == 0:
                    put(x, y, hx("#9E6A38") if v < 0 else hx("#613B19"))
                else:
                    put(x, y, hx("#C9965B") if v < 0 else hx("#7A4D24"))

            elif mat == "plunger_cap":
                if v < -1.2:
                    put(x, y, hx("#FAF4E8"))
                elif v < 0.7:
                    put(x, y, hx("#DED3C0"))
                else:
                    put(x, y, hx("#A69A86"))

            elif mat == "glass":
                is_wall = abs(v) > 2.25
                if is_wall:
                    put(x, y, hx("#8DB3CC", 220) if v < 0 else hx("#5A7E99", 225))
                else:
                    if filled and u <= 22.8:
                        # Swirling luminous crimson-magenta blood/soul essence!
                        swirl = math.sin(u * 0.75 + v * 0.9)
                        if u > 21.8:
                            # Glowing fluid meniscus edge
                            put(x, y, hx("#FF9CC2"))
                        elif v < -0.9:
                            put(x, y, hx("#FF619B") if swirl > 0 else hx("#E62973"))
                        elif v < 0.8:
                            put(x, y, hx("#D41E68") if swirl > -0.2 else hx("#AD26DE"))
                        else:
                            put(x, y, hx("#851142") if swirl > 0 else hx("#63106E"))
                    else:
                        # Clear reflective aqua-tinted glass interior
                        put(x, y, hx("#BFE7FC", 115) if v < 0.8 else hx("#8AB9D6", 130))

                # Crisp white specular glass highlight stripe along upper-left barrel curve
                if -1.9 <= v <= -1.05 and 14.2 <= u <= 23.2:
                    blend(x, y, hx("#FFFFFF", 225 if filled else 205))
                # Subtle dark etched graduation ticks along lower wall
                if 1.1 <= v <= 2.1 and int(round(u)) in (16, 19, 22):
                    blend(x, y, hx("#2B3D52", 180))

    # Crisp 1-pixel dark tinted outline around the entire syringe silhouette
    for y in range(32):
        for x in range(32):
            if layer[y][x] is not None:
                continue
            adj_mat: Optional[str] = None
            for ox2, oy2 in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
                nx, ny = x + ox2, y + oy2
                if 0 <= nx < 32 and 0 <= ny < 32 and layer[ny][nx] is not None:
                    adj_mat = layer[ny][nx]
                    break
            if adj_mat is not None:
                if adj_mat in ("brass_low", "brass_top", "cork", "plunger_rod", "plunger_cap"):
                    put(x, y, hx("#291A0D"))
                else:
                    put(x, y, hx("#16202E"))

    # Gleaming ruby essence droplet clinging to sharp needle tip when filled!
    if filled:
        # Crisp teardrop right below/at needle tip (2..4, 27..30)
        put(2, 29, hx("#6E0B26"))
        put(3, 28, hx("#FF3366"))
        put(3, 29, hx("#E01B52"))
        put(2, 28, hx("#FFB3C9"))
        put(4, 29, hx("#8C1134"))
        put(3, 30, hx("#6E0B26"))
        # Subtle glowing essence aura spark near vial
        blend(13, 10, hx("#FF5294", 185))
        blend(22, 19, hx("#C94DFF", 180))

    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(32):
        for x in range(32):
            px[x, y] = buf[y][x]
    return img


def make_voodoo_pin() -> Image.Image:
    """Sleek 32x32 diagonal dark-forged iron stabbing needle w/ gold ferrule & faceted glowing amethyst bead."""
    buf: List[List[RGBA]] = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]
    layer: List[List[Optional[str]]] = [[None] * 32 for _ in range(32)]

    def put(x: int, y: int, col: RGBA) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = col

    def blend(x: int, y: int, col: RGBA) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = blend_over(buf[y][x], col)

    ox, oy = 3.2, 28.8
    ux, uy = math.sqrt(0.5), -math.sqrt(0.5)
    vx, vy = math.sqrt(0.5), math.sqrt(0.5)
    head_cx, head_cy = 24.4, 7.6
    head_r = 4.35

    for y in range(32):
        for x in range(32):
            px_f, py_f = x + 0.5, y + 0.5
            dx, dy = px_f - ox, py_f - oy
            u = dx * ux + dy * uy
            v = dx * vx + dy * vy

            # 1. Sleek tapered dark-forged iron needle shaft (u in 0..24.5)
            if 0.0 <= u <= 24.5:
                half_w = 0.42 + 0.042 * u
                if abs(v) <= half_w:
                    layer[y][x] = "iron"
                    if v < -0.25:
                        put(x, y, hx("#DCE6F5"))
                    elif v < 0.25:
                        put(x, y, hx("#8996B0"))
                    elif v < 0.75:
                        put(x, y, hx("#4E576B"))
                    else:
                        put(x, y, hx("#2B303D"))

            # 2. Ornate antique-gold ferrule collar ring (u in 23.2..25.6)
            if 23.2 <= u <= 25.6 and abs(v) <= 2.35:
                layer[y][x] = "gold"
                if v < -0.9:
                    put(x, y, hx("#FFF29E"))
                elif v < 0.4:
                    put(x, y, hx("#E3B038"))
                elif v < 1.5:
                    put(x, y, hx("#9C6919"))
                else:
                    put(x, y, hx("#5C3A0B"))

            # 3. Faceted glowing amethyst-purple glass bead head!
            hd = math.hypot(px_f - head_cx, py_f - head_cy)
            if hd <= head_r:
                layer[y][x] = "amethyst"
                nx = (px_f - head_cx) / head_r
                ny = (py_f - head_cy) / head_r
                ndotl = (nx * -0.62 + ny * -0.78) * 0.5 + 0.5
                h = max(0.0, 1.0 - (hd / head_r) ** 2) ** 0.5
                val = 0.22 + 0.40 * h + 0.38 * ndotl
                # Subtle gem facet lines
                if abs(nx + ny) < 0.14 or abs(nx - ny) < 0.14:
                    val += 0.07
                if val > 0.86:
                    put(x, y, hx("#FCE6FF"))
                elif val > 0.68:
                    put(x, y, hx("#E485FF"))
                elif val > 0.48:
                    put(x, y, hx("#B33DF5"))
                elif val > 0.30:
                    put(x, y, hx("#741CC4"))
                else:
                    put(x, y, hx("#410E78"))

    # Pure white jewel specular highlight on amethyst bead
    put(23, 6, hx("#FFFFFF"))
    put(22, 6, hx("#FCE6FF"))
    put(23, 5, hx("#FCE6FF"))

    # Crisp 1-pixel dark tinted outline around pin
    for y in range(32):
        for x in range(32):
            if layer[y][x] is not None:
                continue
            adj: Optional[str] = None
            for ox2, oy2 in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
                nx, ny = x + ox2, y + oy2
                if 0 <= nx < 32 and 0 <= ny < 32 and layer[ny][nx] is not None:
                    adj = layer[ny][nx]
                    break
            if adj == "amethyst":
                put(x, y, hx("#260845"))
            elif adj == "gold":
                put(x, y, hx("#3B2308"))
            elif adj == "iron":
                put(x, y, hx("#12151F"))

    # Delicate amethyst aura glints around the glowing bead head
    for sx, sy, col in [
        (19, 3, hx("#D66BFF", 185)),
        (29, 4, hx("#F0A6FF", 195)),
        (29, 12, hx("#B842F5", 180)),
        (24, 1, hx("#E68CFF", 170)),
    ]:
        blend(sx, sy, col)

    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(32):
        for x in range(32):
            px[x, y] = buf[y][x]
    return img


def make_voodoo_ward() -> Image.Image:
    """Crisp 32x32 protective golden-and-emerald woven talisman poppet w/ aqua ward rune & calm aura."""
    c = PixelCanvas32(PAL_WARD_EMERALD)

    # Gentle benevolent upright handmade poppet silhouette (distinct protective sibling to #S1!)
    parts = [
        BodyPart("leg_l", "capsule", (13.2, 22.0), (11.5, 28.4), 2.4, 2.0, z=1),
        BodyPart("leg_r", "capsule", (18.4, 22.0), (20.1, 28.4), 2.4, 2.0, z=1),
        BodyPart("arm_l", "capsule", (11.8, 15.0), (5.8, 16.5), 2.25, 1.9, z=2),
        BodyPart("arm_r", "capsule", (19.8, 15.0), (25.8, 16.5), 2.25, 1.9, z=2),
        BodyPart("chest", "ellipse", (15.8, 15.4), r0=4.6, r1=3.6, z=3),
        BodyPart("waist", "ellipse", (15.8, 18.4), r0=3.6, r1=2.3, z=3),
        BodyPart("hips",  "ellipse", (15.8, 21.0), r0=4.5, r1=3.0, z=3),
        BodyPart("head",  "ellipse", (15.8, 8.2),  r0=5.7, r1=5.2, z=4),
    ]
    c.render_body(parts)

    # Gleaming antique-gold stitched trim along arms, legs & protective forehead halo arc!
    c.stamp_seam_stitches((11.0, 15.2), (6.5, 16.4), spacing=2.4, col=hx("#DBA630"), cross=True, subtle_glow=hx("#FFF29E"))
    c.stamp_seam_stitches((20.6, 15.2), (25.0, 16.4), spacing=2.4, col=hx("#DBA630"), cross=True, subtle_glow=hx("#FFF29E"))
    c.stamp_seam_stitches((13.0, 22.8), (11.8, 27.6), spacing=2.6, col=hx("#DBA630"), cross=True, subtle_glow=hx("#FFF29E"))
    c.stamp_seam_stitches((18.6, 22.8), (19.8, 27.6), spacing=2.6, col=hx("#DBA630"), cross=True, subtle_glow=hx("#FFF29E"))

    # Floating delicate golden ward-halo arc above the head with crisp dark rim!
    halo_pts = [
        (12, 2, hx("#DBA630")), (13, 1, hx("#FCE078")), (14, 1, hx("#FFF5B8")),
        (15, 1, hx("#FFF5B8")), (16, 1, hx("#FFF5B8")), (17, 1, hx("#FFF5B8")),
        (18, 1, hx("#FCE078")), (19, 2, hx("#DBA630")),
    ]
    halo_set = {(x, y) for x, y, _ in halo_pts}
    for hx_p, hy_p, _ in halo_pts:
        for ox, oy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
            nx, ny = hx_p + ox, hy_p + oy
            if (nx, ny) not in halo_set and c.in_bounds(nx, ny) and not c.body_mask[ny][nx]:
                c.put_px(nx, ny, hx("#3B2608"))
    for hx_p, hy_p, col in halo_pts:
        c.put_px(hx_p, hy_p, col)

    # Gleaming gold woven sash belt
    c.stamp_rope_band((12.0, 18.6), (19.6, 18.6), half_width=1.1,
                      rope_pal=ROPE_WARD_GOLD, accent_dot=hx("#5CF7FF"))

    # Calm benevolent eyes with crisp 2px emerald bridge between them
    c.stamp_button_4hole(12, 8, size=4, style="gold_ward", glow=hx("#52F5FF"), glow_core=hx("#E6FFFF"))
    c.stamp_button_4hole(18, 8, size=4, style="gold_ward", glow=hx("#52F5FF"), glow_core=hx("#E6FFFF"))
    # Gentle golden stitched smile
    c.stamp_stitched_mouth((14.0, 11.2), (17.6, 11.2), ticks=2, col=hx("#FCE078"), wide_bars=False)

    # Radiant protective Aqua-Cyan & Gold Diamond Ward Sigil on chest!
    c.stamp_diamond_seal(16, 15, outer=hx("#1AB8C9"), mid=hx("#5CF7FF"),
                         core=hx("#E8FFFF"), rim=hx("#E6B83E"))
    # Tiny gold corner stitches around ward rune
    for gx, gy in [(13, 12), (19, 12), (13, 18), (19, 18)]:
        c.put_px(gx, gy, hx("#FCE078"))

    # Serene golden-aqua ward sparks
    c.stamp_sparks([
        (6, 5, hx("#FFE878", 195)),
        (25, 5, hx("#FFE878", 195)),
        (4, 13, hx("#52F5FF", 180)),
        (27, 13, hx("#52F5FF", 180)),
        (7, 25, hx("#FFE878", 175)),
        (24, 25, hx("#FFE878", 175)),
    ])
    return c.to_image()


def make_voodoo_grimoire() -> Image.Image:
    """Crisp 32x32 dark plum-leather occult Grimoire with antique gold trim, ivory pages & glowing amethyst voodoo-skull."""
    buf: List[List[RGBA]] = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]
    layer: List[List[Optional[str]]] = [[None] * 32 for _ in range(32)]

    def put(x: int, y: int, col: RGBA, tag: Optional[str] = None) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = col
            if tag is not None:
                layer[y][x] = tag

    def blend(x: int, y: int, col: RGBA) -> None:
        if 0 <= x < 32 and 0 <= y < 32:
            buf[y][x] = blend_over(buf[y][x], col)

    # Front hardcover parallelogram (slightly angled classic Minecraft book orientation)
    # Gentle ~8.6 deg angle gives classic 3/4 tome tilt while keeping emblem & gilded trim razor-sharp
    tl_x, tl_y = 4.6, 5.0
    ux, uy = 17.2, -2.5
    vx, vy = 2.8, 18.0
    det = ux * vy - uy * vx

    # Thickness vector going down-right so both right & bottom aged warm-ivory page edges show clearly
    dx_b, dy_b = 2.2, 3.8

    def to_uv(px_f: float, py_f: float, ox: float = tl_x, oy: float = tl_y) -> Tuple[float, float]:
        rx, ry = px_f - ox, py_f - oy
        u = (rx * vy - ry * vx) / det
        v = (ux * ry - uy * rx) / det
        return u, v

    def from_uv(u: float, v: float, ox: float = tl_x, oy: float = tl_y) -> Tuple[float, float]:
        return ox + u * ux + v * vx, oy + u * uy + v * vy

    # Palette ramps matched to #S1 dark-ritual palette
    plum_outline = hx("#120818")
    plum_deep    = hx("#200F29")
    plum_shadow  = hx("#31173E")
    plum_mid     = hx("#462257")
    plum_light   = hx("#5F3073")
    plum_hi      = hx("#7B4394")

    gold_outline = hx("#331E06")
    gold_deep    = hx("#633E0E")
    gold_shadow  = hx("#9C6919")
    gold_mid     = hx("#DBA32C")
    gold_light   = hx("#FAD15C")
    gold_hi      = hx("#FFF6BA")

    page_shadow  = hx("#7D6644")
    page_dark    = hx("#AE956C")
    page_mid     = hx("#D9C59C")
    page_light   = hx("#F0E3C4")
    page_hi      = hx("#FBF4E0")

    # 1. Back cover board peeking cleanly beneath/beside the page block
    for y in range(32):
        for x in range(32):
            px_f, py_f = x + 0.5, y + 0.5
            ub, vb = to_uv(px_f, py_f, tl_x + dx_b, tl_y + dy_b)
            if -0.02 <= ub <= 1.01 and 0.02 <= vb <= 1.01:
                if ub > 0.93 or vb > 0.92:
                    # Crisp dark plum back cover lip with subtle gold corner accent at extreme BR
                    col = plum_deep if (ub > 0.97 or vb > 0.97) else plum_shadow
                    if ub >= 0.86 and vb >= 0.90:
                        col = gold_shadow if (ub > 0.97 or vb > 0.97) else gold_mid
                    put(x, y, col, "back")

    # 2. Aged warm-ivory layered page block (recessed slightly inside hardcover boards)
    for step_i in range(18, 0, -1):
        t = step_i / 18.0  # t=1 near back cover, t=0 near front cover
        ox = tl_x + t * dx_b
        oy = tl_y + t * dy_b
        for y in range(32):
            for x in range(32):
                px_f, py_f = x + 0.5, y + 0.5
                u, v = to_uv(px_f, py_f, ox, oy)
                if 0.04 <= u <= 0.96 and 0.05 <= v <= 0.96:
                    uf, vf = to_uv(px_f, py_f, tl_x, tl_y)
                    if uf > 0.99 or vf > 0.99:
                        # Clean alternating warm-parchment page striations
                        stripe = int(round(t * 6.0)) % 2
                        if vf > 0.99 and uf <= 0.99:
                            # Bottom page edge: strong top shadow under front cover + warm ivory layers
                            if t < 0.26:
                                col = page_shadow
                            elif t > 0.88:
                                col = page_shadow  # Clean dark seam against back cover!
                            else:
                                col = page_hi if stripe == 0 else page_mid
                            if u < 0.14:
                                col = page_dark if col != page_shadow else page_shadow
                        else:
                            # Right page edge: cooler side shading + layered leaves
                            if t < 0.28 or t > 0.88:
                                col = page_shadow
                            else:
                                col = page_light if stripe == 0 else page_dark
                        put(x, y, col, "pages")

    # 3. Delicate crimson silk ribbon bookmark peeking cleanly below bottom pages
    for rx, ry, col in [
        (13, 26, hx("#6E0D1F")), (14, 26, hx("#B81C38")),
        (13, 27, hx("#9C142D")), (14, 27, hx("#E63250")),
        (13, 28, hx("#780E22")), (14, 28, hx("#C92240")),
        (13, 29, hx("#540816")), (15, 29, hx("#A81731")),
    ]:
        put(rx, ry, col, "ribbon")

    # 4. Curved left leather spine connecting front cover spine smoothly down to back spine
    for step_i in range(12, -1, -1):
        t = step_i / 12.0
        ox = tl_x + t * (dx_b * 0.65)
        oy = tl_y + t * (dy_b * 0.72)
        for y in range(32):
            for x in range(32):
                px_f, py_f = x + 0.5, y + 0.5
                u, v = to_uv(px_f, py_f, ox, oy)
                if -0.10 <= u <= 0.05 and 0.01 <= v <= 0.99:
                    if t > 0.55:
                        col = plum_deep
                    elif t > 0.25:
                        col = plum_shadow
                    else:
                        col = plum_mid
                    put(x, y, col, "spine")

    # 5. Front Hardcover (dark plum leather + rounded spine + 3 gilded bands + flush gold corner brackets)
    for y in range(32):
        for x in range(32):
            px_f, py_f = x + 0.5, y + 0.5
            u, v = to_uv(px_f, py_f, tl_x, tl_y)
            if not (-0.09 <= u <= 1.0 and 0.0 <= v <= 1.0):
                continue
            # Trim single extreme sub-pixel corner overhang at very tip of TR/TL so silhouette is silky smooth
            if (u > 0.95 and v < 0.04) or (u < -0.05 and v < 0.04):
                continue

            # Cylindrical rounded leather spine region (u in -0.09 .. 0.13)
            if u < 0.13:
                if u < -0.04:
                    col = plum_shadow
                elif u < 0.04:
                    col = plum_hi if v < 0.45 else plum_light
                elif u < 0.095:
                    col = plum_mid
                else:
                    col = plum_deep  # Spine hinge crease

                # 3 Raised gilded antique-gold spine bands at v=0.22, 0.50, 0.78
                for bv in (0.22, 0.50, 0.78):
                    dv = v - bv
                    if -0.045 <= dv <= 0.052:
                        if dv < -0.01:
                            col = gold_hi if u < 0.05 else gold_light
                        elif dv < 0.025:
                            col = gold_mid if u < 0.08 else gold_shadow
                        else:
                            col = gold_deep
                # Top & bottom gilded spine endcaps
                if v <= 0.055 or v >= 0.945:
                    col = gold_light if v <= 0.055 else gold_shadow
                put(x, y, col, "cover")
                continue

            # Main front cover leather shading (upper-left lit + delicate leather grain)
            light_val = 0.78 - 0.34 * u - 0.26 * v
            grain = 0.05 if ((x * 3 + y * 5) % 4 == 0) else (-0.035 if ((x + y) % 2 == 0) else 0.0)
            s = light_val + grain
            if s > 0.66:
                col = plum_hi
            elif s > 0.50:
                col = plum_light
            elif s > 0.34:
                col = plum_mid
            elif s > 0.20:
                col = plum_shadow
            else:
                col = plum_deep

            # Subtle cover edge bevels
            if v <= 0.055:
                col = plum_hi
            elif u >= 0.945 or v >= 0.945:
                col = plum_deep

            # Recessed inner occult border frame (tooled dark leather groove)
            on_frame_u = (0.19 <= u <= 0.235 or 0.875 <= u <= 0.92) and (0.09 <= v <= 0.91)
            on_frame_v = (0.09 <= v <= 0.135 or 0.865 <= v <= 0.91) and (0.19 <= u <= 0.92)
            if on_frame_u or on_frame_v:
                col = plum_deep

            # Flush gilded antique-gold L-shaped corner brackets on all 4 cover corners
            is_tr_corner  = (u >= 0.76 and v <= 0.21) and (u >= 0.88 or v <= 0.105)
            is_br_corner  = (u >= 0.76 and v >= 0.79) and (u >= 0.88 or v >= 0.895)
            is_tl_bracket = (0.13 <= u <= 0.29 and v <= 0.14) and (u <= 0.195 or v <= 0.08)
            is_bl_bracket = (0.13 <= u <= 0.29 and v >= 0.86) and (u <= 0.195 or v >= 0.92)

            if is_tr_corner or is_br_corner or is_tl_bracket or is_bl_bracket:
                if is_tr_corner or is_tl_bracket:
                    col = gold_hi if (v <= 0.055 or u <= 0.16) else (gold_light if v <= 0.11 else gold_mid)
                else:
                    col = gold_mid if (u < 0.92 and v < 0.94) else gold_shadow
                # Crisp bevel specular dot on right-edge brackets
                if (0.89 <= u <= 0.95 and 0.06 <= v <= 0.11) or (0.89 <= u <= 0.95 and 0.89 <= v <= 0.94):
                    col = gold_hi if v < 0.5 else gold_light

            put(x, y, col, "cover")

    # 6. Neat flush antique-gold clasp locking the front cover to the right page edge at v ~ 0.50
    for u_step in range(11):
        u_c = 0.86 + u_step * 0.017  # wraps cleanly to u=1.03 (flush with pages, no spiky protrusion!)
        for dv in (-0.065, -0.025, 0.015, 0.055):
            cx_f, cy_f = from_uv(u_c, 0.50 + dv)
            ix, iy = int(round(cx_f - 0.5)), int(round(cy_f - 0.5))
            if dv <= -0.03:
                col = gold_hi if u_c < 0.98 else gold_light
            elif dv <= 0.02:
                col = gold_mid if u_c < 1.00 else gold_shadow
            else:
                col = gold_deep
            put(ix, iy, col, "clasp")
    # Tiny glowing amethyst stud inside the gold clasp buckle
    gx_f, gy_f = from_uv(0.93, 0.495)
    put(int(round(gx_f - 0.5)), int(round(gy_f - 0.5)), hx("#E88CFF"), "clasp")

    # 7. Glowing Violet/Amethyst Stitched Voodoo-Skull Emblem embossed cleanly in cover center!
    cx_f, cy_f = from_uv(0.535, 0.485)
    scx, scy = int(round(cx_f - 0.5)), int(round(cy_f - 0.5))  # ~ (15, 12)

    # 11x9 crisp hand-authored pixel-art stitched voodoo skull:
    # Wide rounded glowing cranium, TWO separated 2x2 eye sockets with eerie voodoo glints,
    # forehead stitch, nasal notch, and 3 crisp vertical stitched jaw teeth!
    skull_art = [
        "..gdddddg..",
        ".gdhhllmdg.",
        "gdhhlslmvdg",
        "gdlecleevdg",
        "gdlcemecvdg",
        ".gdlmsmvdg.",
        "..dhdldmd..",
        "..dvdmvvd..",
        "...ddddd...",
    ]
    skull_ox = scx - 5
    skull_oy = scy - 4

    for ry, row in enumerate(skull_art):
        for rx, ch in enumerate(row):
            px_x = skull_ox + rx
            px_y = skull_oy + ry
            if ch == ".":
                continue
            elif ch == "g":
                blend(px_x, px_y, hx("#B042FF", 95))
            elif ch == "d":
                put(px_x, px_y, hx("#14061E"))
            elif ch == "v":
                put(px_x, px_y, hx("#731EC2"))
            elif ch == "m":
                put(px_x, px_y, hx("#B040F7"))
            elif ch == "l":
                put(px_x, px_y, hx("#E082FF"))
            elif ch == "h":
                put(px_x, px_y, hx("#FCEBFF"))
            elif ch == "e":
                put(px_x, px_y, hx("#150521"))
            elif ch == "c":
                put(px_x, px_y, hx("#7AF9FF"))
            elif ch == "s":
                put(px_x, px_y, hx("#360E52"))

    # Crisp tooth-gap stitch separator on lower row 7 (col 4 and col 6 dark stitch notches)
    put(skull_ox + 4, skull_oy + 7, hx("#14061E"))
    put(skull_ox + 6, skull_oy + 7, hx("#14061E"))
    put(skull_ox + 7, skull_oy + 7, hx("#731EC2"))

    # 8. Crisp 1-pixel dark tinted outline around the entire book silhouette
    solid = [[layer[y][x] is not None for x in range(32)] for y in range(32)]
    for y in range(32):
        for x in range(32):
            if solid[y][x]:
                continue
            adj: Optional[str] = None
            for ox2, oy2 in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
                nx, ny = x + ox2, y + oy2
                if 0 <= nx < 32 and 0 <= ny < 32 and solid[ny][nx]:
                    adj = layer[ny][nx]
                    break
            if adj is not None:
                if adj == "clasp":
                    put(x, y, gold_outline)
                elif adj == "pages":
                    put(x, y, hx("#382817"))
                elif adj == "ribbon":
                    put(x, y, hx("#2E0610"))
                else:
                    put(x, y, plum_outline)

    # Delicate floating amethyst sparks off top-right & lower-left corners
    for sx, sy, col in [
        (25, 3, hx("#E085FF", 205)),
        (27, 5, hx("#B342F5", 170)),
        (2, 22, hx("#C96BFF", 180)),
    ]:
        if not solid[sy][sx] and buf[sy][sx][3] == 0:
            blend(sx, sy, col)

    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(32):
        for x in range(32):
            px[x, y] = buf[y][x]
    return img


# ---------------------------------------------------------------------------
# BLOCK TEXTURES (4 x NATIVE 16x16 VANILLA SCALE — PRESERVED)
# ---------------------------------------------------------------------------

def make_voodoo_altar_top() -> Image.Image:
    pal = {
        "O": hx("#100F17"), "d": hx("#1D1B26"), "m": hx("#2B2838"), "l": hx("#3C384F"),
        "b": hx("#C9C0AD"), "B": hx("#EDE6D6"), "p": hx("#6F22B5"), "P": hx("#B84AFF"),
        "c": hx("#1999AD"), "C": hx("#52F5F5"), "W": hx("#CCFFFF"), "g": hx("#C29336"),
    }
    grid = [
        "OllllllllllllllO",
        "lBBmdmmmmmmmdBBl",
        "lBbdmmpPPpmmdbBl",
        "lmmdmpPddPpmmmdl",
        "lmmmpdccccdpmmml",
        "lmmPdcCmmCcdPmml",
        "lmPdcCmgmmCcdPml",
        "lmPdcmmWWmmcdPml",
        "lmPdcmmWWmmcdPml",
        "lmPdcCmmgmCcdPml",
        "lmmPdcCmmCcdPmml",
        "lmmmpdccccdpmmml",
        "lmmdmpPddPpmmmdl",
        "lBbdmmpPPpmmdbBl",
        "lBBmdmmmmmmmdBBl",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "voodoo_altar_top")


def make_voodoo_altar_side() -> Image.Image:
    pal = {
        "O": hx("#111018"), "d": hx("#1C1A26"), "m": hx("#292636"), "l": hx("#3B374D"),
        "b": hx("#999080"), "B": hx("#D6CDBB"), "p": hx("#6A24AD"), "P": hx("#B34FF7"),
        "c": hx("#239EB0"), "C": hx("#5EEBEB"),
    }
    grid = [
        "OllBllOllOllBllO",
        "lmBbmmdmmmdmbBml",
        "OddddddddddddddO",
        "dmBdmllllllmdBmd",
        "dmbdmmddddmmdbmd",
        "dmBdmdmPPmdmdBmd",
        "dmbdmdPccPdmdbmd",
        "dmBdmOPCCPOmdBmd",
        "dmbdmdPccPdmdbmd",
        "dmBdmdmPPmdmdBmd",
        "dmbdmmddddmmdbmd",
        "dmBdmlmmmmlddBmd",
        "OddddddddddddddO",
        "lmmBmmlmmlmmBmml",
        "dBbmddddddddmbBd",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "voodoo_altar_side")


def make_voodoo_altar_bottom() -> Image.Image:
    pal = {
        "O": hx("#111017"), "d": hx("#1D1B26"), "m": hx("#292636"),
        "l": hx("#38344A"), "s": hx("#47425C"),
    }
    grid = [
        "OllllllllllllllO",
        "lmmdmmmmmmmdmmlO",
        "lmdOddddddOdmmdO",
        "lmdOmsmmmmOdmmdO",
        "lmmOmmdmmmOmmmmO",
        "lmmOmmmmmmOmmmmO",
        "lmmOmdmmmmOmdmmO",
        "lmmOOOOOOOOOOOOO",
        "lmmOmdmmOmsmmmmO",
        "lmmOmmmmOmmdmmmO",
        "lmmOmsmmOmmmmmmO",
        "lmmOmmmmOmdmmmmO",
        "lmdOmmmmOmmmsmdO",
        "lmdOddddOddddmdO",
        "lmmdmmmmmmmdmmlO",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "voodoo_altar_bottom")


def make_voodoo_altar_cloth() -> Image.Image:
    pal = {
        "O": hx("#1A072B"), "d": hx("#2E0E4A"), "m": hx("#4A1973"), "l": hx("#69289E"),
        "g": hx("#96681B"), "G": hx("#DBA939"), "y": hx("#FCE27C"), "c": hx("#52E8E8"),
    }
    grid = [
        "gGddmlmllmldddGg",
        "gGdmllmmmmlmdmGg",
        "gGddmlmllmldddGg",
        "gGdmllGyyGllmdGg",
        "gGddmGyddygmddGg",
        "gGdmlGdccdglmdGg",
        "gGddmGyddygmddGg",
        "gGdmllGyyGllmdGg",
        "gGddmlmllmldddGg",
        "gGdmllmmmmlmdmGg",
        "gGddmlmllmldddGg",
        "gGdmllGyyGllmdGg",
        "gGddddmGGmddddGg",
        "gGGGGGGGGGGGGGGg",
        "gyyGyyGyyGyyGyyg",
        "OOgOOgOOgOOgOOgO",
    ]
    return render_grid_16(grid, pal, "voodoo_altar_cloth")


def make_ward_table_top() -> Image.Image:
    """Carved dark blackstone frame w/ gilded border & emerald-teal cloth inlaid w/ 6 golden ward pedestals."""
    pal = {
        "O": hx("#100F17"),  # deep blackstone rim
        "d": hx("#1C1A26"),  # dark blackstone
        "l": hx("#3A364B"),  # bevel light blackstone
        "g": hx("#96681B"),  # antique gold shadow
        "G": hx("#DBA939"),  # antique gold mid
        "y": hx("#FCE27C"),  # bright gold highlight
        "e": hx("#0E3B33"),  # deep emerald-teal velvet shadow
        "E": hx("#16594C"),  # emerald-teal velvet mid
        "t": hx("#1F7A66"),  # emerald-teal velvet highlight
        "q": hx("#26C9BD"),  # glowing ward-circle aqua mid
        "Q": hx("#8CFFF5"),  # glowing ward-circle aqua core
    }
    grid = [
        "OllllllllllllllO",
        "lyGGGGGGGGGGGGyl",
        "lGeEEEEEEEEEEeGl",
        "lGeGgeeGgeegGeGl",
        "lGEqQeEqQeEQqeGl",
        "lGegGeeGgeeGGeGl",
        "lGeEEEtEEtEEEeGl",
        "lGeEEtGqqGtEEeGl",
        "lGeEEtGqqGtEEeGl",
        "lGeEEEtEEtEEEeGl",
        "lGeGgeeGgeegGeGl",
        "lGEqQeEqQeEQqeGl",
        "lGegGeeGgeeGGeGl",
        "lGeEEEEEEEEEEeGl",
        "lgGGGGGGGGGGGGgl",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "ward_table_top")


def make_ward_table_side() -> Image.Image:
    """Carved dark stone & gold-trimmed protective apron with central glowing emerald ward sigil."""
    pal = {
        "O": hx("#100F17"),  # carved dark seam
        "d": hx("#1C1A26"),  # dark blackstone
        "m": hx("#2B2838"),  # mid blackstone
        "l": hx("#3D394F"),  # bevel light stone
        "g": hx("#96681B"),  # gold trim shadow
        "G": hx("#DBA939"),  # gold trim mid
        "y": hx("#FCE27C"),  # bright gold shine
        "e": hx("#124A3E"),  # deep emerald inlay
        "E": hx("#22A86E"),  # glowing emerald sigil
        "q": hx("#52F5E8"),  # bright aqua-emerald core
    }
    grid = [
        "OyGGGGGGGGGGGGyO",
        "lmGddmdGGdmddGml",
        "lmgddmEqqEmddgml",
        "OgGGGGGGGGGGGGgO",
        "dmmOllllllllOmmd",
        "dGmOlmddddmlOmGd",
        "dGmOddeEEeddOmGd",
        "dmmOdmEqqEmdOmmd",
        "dmmOddmEEmdOdmmd",
        "dGmOdmddddmdOmGd",
        "dGmOllllllllOmGd",
        "dmmOOOOOOOOOOmmd",
        "OggGmmddddmmGggO",
        "dmmGmdmGGmdmGmmd",
        "dmmmdmddddmdmmmd",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "ward_table_side")


def make_ward_table_bottom() -> Image.Image:
    """Polished dark blackstone underside with antique gold corner rivets."""
    pal = {
        "O": hx("#100F17"),  # deep stone seam
        "d": hx("#1C1A26"),  # dark polished blackstone
        "m": hx("#282536"),  # mid blackstone
        "l": hx("#38344A"),  # bevel highlight
        "g": hx("#9E6E1E"),  # gold corner rivet shade
        "G": hx("#E3B442"),  # gold corner rivet bright
    }
    grid = [
        "OllllllllllllllO",
        "lGmdmmmmmmmmmdGl",
        "lmOddddddddddOml",
        "lmOmdmmmmmmmdOml",
        "lmOmmmmmmmdmmOml",
        "lmOmmOmmmmmmmOml",
        "lmOmmOmmmdmmmOml",
        "lmOmmOOOOOOOOOml",
        "lmOmmmmmmOmmmOml",
        "lmOmdmmmmOmmmOml",
        "lmOmmmmmmOmdmOml",
        "lmOmmmdmmmmmmOml",
        "lmOmdmmmmmmmdOml",
        "lmOddddddddddOml",
        "lgmdmmmmmmmmmdgl",
        "OddddddddddddddO",
    ]
    return render_grid_16(grid, pal, "ward_table_bottom")


# ---------------------------------------------------------------------------
# FINAL 32x32 PRODUCTION SHOWCASE SHEET RENDERER
# ---------------------------------------------------------------------------

def load_font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = (
        ["arialbd.ttf", "segoeuib.ttf", "calibrib.ttf", "arial.ttf"]
        if bold
        else ["arial.ttf", "segoeui.ttf", "calibri.ttf"]
    )
    for name in candidates:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def make_checkerboard(size: int, sq: int = 12) -> Image.Image:
    bg = Image.new("RGBA", (size, size))
    px = bg.load()
    c1, c2 = hx("#222634"), hx("#2B3042")
    for y in range(size):
        for x in range(size):
            px[x, y] = c1 if ((x // sq) + (y // sq)) % 2 == 0 else c2
    return bg


def draw_mc_slot(sheet: Image.Image, draw: ImageDraw.ImageDraw, x: int, y: int, spr: Image.Image) -> None:
    """Draw a vanilla Minecraft inventory slot (#8B8B8B + bevel) with native 1x 32x32 sprite."""
    draw.rectangle([x - 2, y - 2, x + 33, y + 33], fill=hx("#8B8B8B"))
    draw.line([(x - 2, y - 2), (x + 33, y - 2)], fill=hx("#373737"), width=1)
    draw.line([(x - 2, y - 2), (x - 2, y + 33)], fill=hx("#373737"), width=1)
    draw.line([(x - 2, y + 33), (x + 33, y + 33)], fill=hx("#DEDEDE"), width=1)
    draw.line([(x + 33, y - 2), (x + 33, y + 33)], fill=hx("#DEDEDE"), width=1)
    sheet.paste(spr, (x, y), spr)


def build_final_showcase_sheet(items_map: Dict[str, Image.Image], out_path: Path) -> None:
    scale = 6
    tile = 32 * scale  # 192x192
    margin_x = 28
    header_h = 84
    row_h = 286
    gap_y = 18
    margin_bottom = 26

    # 4-tile wide canvas so Row 4 (4 companion items) and Rows 1-3 (3 stages + MC slot bar) align cleanly!
    row_w = 964
    width = margin_x * 2 + row_w
    height = header_h + 4 * row_h + 3 * gap_y + margin_bottom

    sheet = Image.new("RGBA", (width, height), hx("#11131B"))
    draw = ImageDraw.Draw(sheet)

    font_title = load_font(23, bold=True)
    font_sub = load_font(13, bold=False)
    font_row = load_font(16, bold=True)
    font_cap = load_font(12, bold=True)
    font_tiny = load_font(11, bold=True)

    draw.rectangle([0, 0, width, 5], fill=hx("#E8B852"))
    draw.text((margin_x, 18), "VoodooCraft Final Production 32x32 Item Suite (#S1 Winning Base)",
              fill=hx("#F5F2FC"), font=font_title)
    draw.text((margin_x, 49),
              "14 Native 32x32 RGBA Item Sprites | 6x/5x Zoom + Vanilla Minecraft 1x Slot Previews",
              fill=hx("#9EA4BD"), font=font_sub)

    checker = make_checkerboard(tile, sq=12)

    tier_rows = [
        (
            "TIER 1 — STRAW VOODOO DOLL (Basic / #S1 Classic Burlap)",
            "#E8B852",
            [
                ("Raw Straw Effigy", items_map["raw_straw_effigy"]),
                ("Straw Voodoo Doll", items_map["straw_voodoo_doll"]),
                ("Straw Doll (Bound)", items_map["straw_voodoo_doll_bound"]),
            ],
        ),
        (
            "TIER 2 — SOUL VOODOO DOLL (Advanced / Soul-Cloth & Cyan)",
            "#47E6E6",
            [
                ("Raw Soul Effigy", items_map["raw_soul_effigy"]),
                ("Soul Voodoo Doll", items_map["soul_voodoo_doll"]),
                ("Soul Doll (Bound)", items_map["soul_voodoo_doll_bound"]),
            ],
        ),
        (
            "TIER 3 — ABYSSAL VOODOO DOLL (Endgame Boss-Tier / Obsidian & Gold)",
            "#D95CFF",
            [
                ("Raw Abyssal Effigy", items_map["raw_abyssal_effigy"]),
                ("Abyssal Voodoo Doll", items_map["abyssal_voodoo_doll"]),
                ("Abyssal Doll (Bound)", items_map["abyssal_voodoo_doll_bound"]),
            ],
        ),
    ]

    for r_idx, (row_title, accent_hex, entries) in enumerate(tier_rows):
        x0 = margin_x
        y0 = header_h + r_idx * (row_h + gap_y)
        accent = hx(accent_hex)

        draw.rounded_rectangle([x0, y0, x0 + row_w, y0 + row_h], radius=12,
                               fill=hx("#1A1D29"), outline=hx("#353C57"), width=2)
        draw.rectangle([x0 + 14, y0 + 14, x0 + 20, y0 + 36], fill=accent)
        draw.text((x0 + 30, y0 + 15), row_title, fill=hx("#F4F1FA"), font=font_row)

        sy = y0 + 50
        step_x = tile + 48
        start_x = x0 + 28
        for i, (label, spr) in enumerate(entries):
            sx = start_x + i * step_x
            draw.rectangle([sx - 2, sy - 2, sx + tile + 1, sy + tile + 1], outline=hx("#4A5270"), width=2)
            sheet.paste(checker, (sx, sy))
            big = spr.resize((tile, tile), resample=Image.Resampling.NEAREST)
            sheet.paste(big, (sx, sy), big)
            bb = draw.textbbox((0, 0), label, font=font_cap)
            tw = bb[2] - bb[0]
            lcol = accent if i == 2 else hx("#C5CCE3")
            draw.text((sx + (tile - tw) // 2, sy + tile + 10), label, fill=lcol, font=font_cap)

            if i < 2:
                ax = sx + tile + 12
                ay = sy + tile // 2
                draw.line([(ax, ay), (ax + 20, ay)], fill=hx("#757E9E"), width=3)
                draw.polygon([(ax + 22, ay), (ax + 14, ay - 6), (ax + 14, ay + 6)], fill=hx("#757E9E"))

        # Right-side Vanilla MC Slot + 2x Preview Box for the tier's 3 stages
        px0 = start_x + 3 * tile + 2 * 48 + 26
        pw = row_w - (px0 - x0) - 22
        draw.rounded_rectangle([px0, sy, px0 + pw, sy + tile], radius=8,
                               fill=hx("#141722"), outline=hx("#2F354D"), width=1)
        hdr = "MC INVENTORY SLOTS"
        bbh = draw.textbbox((0, 0), hdr, font=font_tiny)
        draw.text((px0 + (pw - (bbh[2] - bbh[0])) // 2, sy + 14), hdr, fill=hx("#A9B0CC"), font=font_tiny)

        # 3 native 32x32 MC slots horizontally
        slot_gap = 18
        total_s = 3 * 32 + 2 * slot_gap
        sx_slot0 = px0 + (pw - total_s) // 2
        for i, (_, spr) in enumerate(entries):
            draw_mc_slot(sheet, draw, sx_slot0 + i * (32 + slot_gap), sy + 42, spr)

        draw.line([(px0 + 18, sy + 94), (px0 + pw - 18, sy + 94)], fill=hx("#2B3045"), width=1)
        hdr2 = "2x HOTBAR (BOUND)"
        bbh2 = draw.textbbox((0, 0), hdr2, font=font_tiny)
        draw.text((px0 + (pw - (bbh2[2] - bbh2[0])) // 2, sy + 104), hdr2, fill=accent, font=font_tiny)
        mx = px0 + (pw - 64) // 2
        my = sy + 122
        ch64 = make_checkerboard(64, sq=8)
        draw.rectangle([mx - 1, my - 1, mx + 64, my + 64], outline=hx("#4A5270"), width=1)
        sheet.paste(ch64, (mx, my))
        b64 = entries[2][1].resize((64, 64), resample=Image.Resampling.NEAREST)
        sheet.paste(b64, (mx, my), b64)

    # Row 4: 5 Companion Ritual Items (5x = 160x160 + MC slot pill overlaid cleanly beside caption!)
    x0 = margin_x
    y0 = header_h + 3 * (row_h + gap_y)
    accent4 = hx("#52E89B")
    draw.rounded_rectangle([x0, y0, x0 + row_w, y0 + row_h], radius=12,
                           fill=hx("#1A1D29"), outline=hx("#353C57"), width=2)
    draw.rectangle([x0 + 14, y0 + 14, x0 + 20, y0 + 36], fill=accent4)
    draw.text((x0 + 30, y0 + 15), "COMPANION RITUAL ITEMS (Unified Native 32x32)",
              fill=hx("#F4F1FA"), font=font_row)

    companions = [
        ("Taglock Needle", items_map["taglock_needle"]),
        ("Taglock (Filled)", items_map["taglock_needle_filled"]),
        ("Voodoo Pin", items_map["voodoo_pin"]),
        ("Voodoo Ward", items_map["voodoo_ward"]),
        ("Voodoo Grimoire", items_map["voodoo_grimoire"]),
    ]
    tile5 = 32 * 5  # 160x160
    checker5 = make_checkerboard(tile5, sq=10)
    sy = y0 + 62
    gap5 = 26
    start5 = x0 + (row_w - (5 * tile5 + 4 * gap5)) // 2
    for i, (label, spr) in enumerate(companions):
        sx = start5 + i * (tile5 + gap5)
        draw.rectangle([sx - 2, sy - 2, sx + tile5 + 1, sy + tile5 + 1], outline=hx("#4A5270"), width=2)
        sheet.paste(checker5, (sx, sy))
        big = spr.resize((tile5, tile5), resample=Image.Resampling.NEAREST)
        sheet.paste(big, (sx, sy), big)
        draw_mc_slot(sheet, draw, sx + tile5 - 36, sy + tile5 - 36, spr)
        bb = draw.textbbox((0, 0), label, font=font_cap)
        tw = bb[2] - bb[0]
        lcol = hx("#DF99FF") if i == 4 else hx("#D8DFF2")
        draw.text((sx + (tile5 - tw) // 2, sy + tile5 + 12), label, fill=lcol, font=font_cap)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, "PNG")


def main() -> None:
    ITEM_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_DIR.mkdir(parents=True, exist_ok=True)
    ARTIFACT_DIR.mkdir(parents=True, exist_ok=True)

    items: Dict[str, Image.Image] = {
        "raw_straw_effigy": make_raw_straw_effigy(),
        "straw_voodoo_doll": make_straw_voodoo_doll(bound=False),
        "straw_voodoo_doll_bound": make_straw_voodoo_doll(bound=True),
        "raw_soul_effigy": make_raw_soul_effigy(),
        "soul_voodoo_doll": make_soul_voodoo_doll(bound=False),
        "soul_voodoo_doll_bound": make_soul_voodoo_doll(bound=True),
        "raw_abyssal_effigy": make_raw_abyssal_effigy(),
        "abyssal_voodoo_doll": make_abyssal_voodoo_doll(bound=False),
        "abyssal_voodoo_doll_bound": make_abyssal_voodoo_doll(bound=True),
        "taglock_needle": make_taglock_needle(filled=False),
        "taglock_needle_filled": make_taglock_needle(filled=True),
        "voodoo_pin": make_voodoo_pin(),
        "voodoo_ward": make_voodoo_ward(),
        "voodoo_grimoire": make_voodoo_grimoire(),
    }

    blocks: Dict[str, Image.Image] = {
        "voodoo_altar_top": make_voodoo_altar_top(),
        "voodoo_altar_side": make_voodoo_altar_side(),
        "voodoo_altar_bottom": make_voodoo_altar_bottom(),
        "voodoo_altar_cloth": make_voodoo_altar_cloth(),
        "ward_table_top": make_ward_table_top(),
        "ward_table_side": make_ward_table_side(),
        "ward_table_bottom": make_ward_table_bottom(),
    }

    for name, img in items.items():
        assert img.size == (32, 32) and img.mode == "RGBA", f"Invalid item sprite {name}"
        img.save(ITEM_DIR / f"{name}.png", "PNG")

    for name, img in blocks.items():
        assert img.size == (16, 16) and img.mode == "RGBA", f"Invalid block sprite {name}"
        img.save(BLOCK_DIR / f"{name}.png", "PNG")

    # Render zoomed QA preview of the 3 Ward Table block textures
    ward_qa = Image.new("RGBA", (660, 250), hx("#141722"))
    wdraw = ImageDraw.Draw(ward_qa)
    wdraw.rectangle([0, 0, 660, 4], fill=hx("#22A86E"))
    wdraw.text((24, 14), "Voodoo Ward Table - 16x16 Block Textures (10x Nearest-Neighbor QA)",
               fill=hx("#F2EFFA"), font=load_font(16, bold=True))
    fcap = load_font(12, bold=True)
    for idx, bname in enumerate(["ward_table_top", "ward_table_side", "ward_table_bottom"]):
        bx = 36 + idx * 204
        by = 50
        wdraw.rectangle([bx - 2, by - 2, bx + 161, by + 161], outline=hx("#4A5270"), width=2)
        up = blocks[bname].resize((160, 160), resample=Image.Resampling.NEAREST)
        ward_qa.paste(up, (bx, by), up)
        wdraw.text((bx, by + 170), f"block/{bname}.png", fill=hx("#D4DCF2"), font=fcap)
    ward_qa.save(ARTIFACT_DIR / "ward_table_textures_qa.png", "PNG")

    # Render dedicated zoomed QA card for Voodoo Grimoire (10x dark/light + MC slot + #S1 palette comparison)
    grim = items["voodoo_grimoire"]
    gqa = Image.new("RGBA", (920, 420), hx("#12141E"))
    gdraw = ImageDraw.Draw(gqa)
    gdraw.rectangle([0, 0, 920, 4], fill=hx("#C86BFF"))
    gdraw.text((24, 14), "Voodoo Grimoire - 32x32 RGBA Visual QA (10x Nearest-Neighbor + MC Inventory Context)",
               fill=hx("#F4F0FC"), font=load_font(16, bold=True))
    gcap = load_font(12, bold=True)
    # 10x zoom on dark checkerboard
    chk10 = make_checkerboard(320, sq=16)
    gqa.paste(chk10, (24, 54))
    gdraw.rectangle([22, 52, 345, 375], outline=hx("#545C7A"), width=2)
    g10 = grim.resize((320, 320), resample=Image.Resampling.NEAREST)
    gqa.paste(g10, (24, 54), g10)
    gdraw.text((24, 384), "10x Zoom (Dark Checkerboard)", fill=hx("#D4DCF2"), font=gcap)

    # 8x zoom on Minecraft #8B8B8B inventory grey
    gdraw.rectangle([370, 52, 629, 311], fill=hx("#8B8B8B"), outline=hx("#373737"), width=2)
    g8 = grim.resize((256, 256), resample=Image.Resampling.NEAREST)
    gqa.paste(g8, (372, 54), g8)
    gdraw.text((372, 320), "8x Zoom (Minecraft #8B8B8B Slot)", fill=hx("#D4DCF2"), font=gcap)

    # Right column: 1x MC hotbar slots comparing Grimoire alongside Abyssal Doll, Pin, Ward
    gdraw.rounded_rectangle([656, 52, 896, 375], radius=10, fill=hx("#1A1D2B"), outline=hx("#38405C"), width=1)
    gdraw.text((674, 66), "1x MC INVENTORY SLOTS", fill=hx("#C86BFF"), font=gcap)
    comp_items = [
        ("Grimoire", grim),
        ("Abyssal", items["abyssal_voodoo_doll_bound"]),
        ("Pin", items["voodoo_pin"]),
        ("Ward", items["voodoo_ward"]),
    ]
    for ci, (cname, cspr) in enumerate(comp_items):
        sx_c = 674 + ci * 52
        draw_mc_slot(gqa, gdraw, sx_c, 96, cspr)
        gdraw.text((sx_c - 4, 136), cname, fill=hx("#BFC7E0"), font=load_font(10, bold=False))

    gdraw.text((674, 174), "3x HOTBAR SCALE", fill=hx("#E8B852"), font=gcap)
    chk3 = make_checkerboard(96, sq=8)
    gqa.paste(chk3, (674, 198))
    g3 = grim.resize((96, 96), resample=Image.Resampling.NEAREST)
    gqa.paste(g3, (674, 198), g3)
    gdraw.rectangle([786, 198, 882, 294], fill=hx("#8B8B8B"), outline=hx("#373737"), width=1)
    gqa.paste(g3, (786, 198), g3)

    gdraw.text((674, 314), "Native: 32x32 RGBA", fill=hx("#9EA7C2"), font=gcap)
    gdraw.text((674, 336), "Palette: Plum + Gold + Amethyst", fill=hx("#9EA7C2"), font=load_font(11, bold=False))
    gqa.save(ARTIFACT_DIR / "voodoo_grimoire_qa.png", "PNG")

    build_final_showcase_sheet(items, FINAL_SHEET_PATH)
    shutil.copy2(FINAL_SHEET_PATH, ARTIFACT_DIR / "voodoocraft_final_32x32_sheet.png")
    print(f"Installed {len(items)} native 32x32 item textures and {len(blocks)} 16x16 block textures.")
    print(f"Final showcase sheet saved to {FINAL_SHEET_PATH} and copied to artifacts.")


if __name__ == "__main__":
    main()
