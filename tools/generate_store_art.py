#!/usr/bin/env python3
"""
VoodooCraft Official Modrinth & CurseForge Visual Branding Generator.

Reads the final production 32x32 item sprites (read-only) and produces:
  1. Official 512x512 Mod Icon:
     - X:\\VoodooCraft\\src\\main\\resources\\assets\\voodoocraft\\icon.png
     - X:\\VoodooCraft\\store\\icon_512.png
     - copied to the agent artifact folder
  2. Official 1280x640 Storefront Banner / Gallery Cover:
     - X:\\VoodooCraft\\store\\banner_1280x640.png
     - copied to the agent artifact folder
  3. Multi-scale icon thumbnail QA check (512 / 128 / 64 / 32px) in artifact scratch.

Does NOT modify any existing item or block textures.
"""

from __future__ import annotations

import math
import shutil
from pathlib import Path
from typing import List, Tuple
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

RGBA = Tuple[int, int, int, int]

PROJECT_ROOT = Path(r"X:\VoodooCraft")
ITEM_TEX_DIR = PROJECT_ROOT / "src" / "main" / "resources" / "assets" / "voodoocraft" / "textures" / "item"
MOD_ICON_PATH = PROJECT_ROOT / "src" / "main" / "resources" / "assets" / "voodoocraft" / "icon.png"
STORE_DIR = PROJECT_ROOT / "store"
ARTIFACT_DIR = Path(
    r"C:\Users\danie\.gemini\antigravity\brain\fa448fe3-ee5b-4b8e-a801-ce34d6a79008"
)


def hx(code: str, a: int = 255) -> RGBA:
    code = code.lstrip("#")
    return (int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), a)


def load_font(candidates: List[str], size: int) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    for name in candidates:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def make_radial_bg(
    w: int,
    h: int,
    center: Tuple[float, float],
    c_inner: Tuple[int, int, int],
    c_mid: Tuple[int, int, int],
    c_outer: Tuple[int, int, int],
    aspect_y: float = 1.0,
) -> Image.Image:
    """Smooth dark occult radial atmospheric gradient with subtle carved stone grain."""
    img = Image.new("RGBA", (w, h))
    px = img.load()
    cx, cy = center
    max_r = math.hypot(max(cx, w - cx), max(cy, h - cy) * aspect_y)
    for y in range(h):
        dy = (y - cy) * aspect_y
        for x in range(w):
            dx = x - cx
            t = min(1.0, math.hypot(dx, dy) / max_r)
            if t < 0.48:
                u = t / 0.48
                r = int(c_inner[0] + (c_mid[0] - c_inner[0]) * u)
                g = int(c_inner[1] + (c_mid[1] - c_inner[1]) * u)
                b = int(c_inner[2] + (c_mid[2] - c_inner[2]) * u)
            else:
                u = (t - 0.48) / 0.52
                r = int(c_mid[0] + (c_outer[0] - c_mid[0]) * u)
                g = int(c_mid[1] + (c_outer[1] - c_mid[1]) * u)
                b = int(c_mid[2] + (c_outer[2] - c_mid[2]) * u)
            # Subtle deterministic stone micro-texture (zero muddiness)
            grain = (((x * 37 + y * 17) ^ (x * 13 - y * 29)) & 7) - 3
            px[x, y] = (
                max(0, min(255, r + grain)),
                max(0, min(255, g + grain)),
                max(0, min(255, b + grain)),
                255,
            )
    return img


def draw_glow_disc(
    canvas: Image.Image,
    cx: float,
    cy: float,
    rx: float,
    ry: float,
    color: Tuple[int, int, int],
    max_alpha: int,
    blur_radius: float,
) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=(color[0], color[1], color[2], max_alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(blur_radius))
    canvas.alpha_composite(layer)


def draw_ritual_circle(
    canvas: Image.Image,
    cx: float,
    cy: float,
    r_outer: float,
    r_inner: float,
    col_purple: RGBA,
    col_cyan: RGBA,
    col_gold: RGBA,
    line_w: int = 3,
    glow_blur: float = 6.0,
) -> None:
    """Draw a glowing concentric soul-altar rune circle inspired by voodoo_altar_top.png."""
    glow_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_layer)
    crisp = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    cd = ImageDraw.Draw(crisp)

    # Outer purple altar ring
    for d_ctx, lw in [(gd, line_w + 5), (cd, line_w)]:
        d_ctx.ellipse([cx - r_outer, cy - r_outer, cx + r_outer, cy + r_outer], outline=col_purple, width=lw)
        d_ctx.ellipse([cx - r_inner, cy - r_inner, cx + r_inner, cy + r_inner], outline=col_cyan, width=max(2, lw - 1))

    # Subtle octagonal ritual geometry between rings
    r_mid = (r_outer + r_inner) * 0.5
    oct_pts = []
    for k in range(8):
        ang = math.radians(k * 45.0 - 22.5)
        oct_pts.append((cx + math.cos(ang) * r_mid, cy + math.sin(ang) * r_mid))
    cd.polygon(oct_pts, outline=(col_purple[0], col_purple[1], col_purple[2], max(40, col_purple[3] // 2)))

    # 8 cardinal & diagonal rune diamond notches around outer ring
    for k in range(8):
        ang = math.radians(k * 45.0)
        is_cardinal = (k % 2 == 0)
        nr = r_outer if is_cardinal else r_inner
        nx = cx + math.cos(ang) * nr
        ny = cy + math.sin(ang) * nr
        sz = (line_w * 2.1) if is_cardinal else (line_w * 1.5)
        diamond = [(nx, ny - sz), (nx + sz, ny), (nx, ny + sz), (nx - sz, ny)]
        col = col_gold if is_cardinal else col_cyan
        gd.polygon(diamond, fill=col)
        cd.polygon(diamond, fill=col)

    glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(glow_blur))
    canvas.alpha_composite(glow_layer)
    canvas.alpha_composite(crisp)


def draw_ornate_frame(
    canvas: Image.Image,
    inset: int,
    corner_len: int,
    border_w: int = 4,
    gem_radius: int = 6,
) -> None:
    """Clean antique-gold & dark-obsidian border with ornate corner brackets & glowing gems."""
    w, h = canvas.size
    d = ImageDraw.Draw(canvas)

    # Outer dark obsidian rim
    d.rectangle([0, 0, w - 1, h - 1], outline=hx("#07050C"), width=inset)
    # Recessed dark bevel inside outer rim
    d.rectangle([inset - 3, inset - 3, w - inset + 2, h - inset + 2], outline=hx("#261D38"), width=2)
    # Main antique gold frame
    d.rectangle([inset, inset, w - 1 - inset, h - 1 - inset], outline=hx("#C99632"), width=border_w)
    # Inner bright gold highlight line (top & left) and shadow line (bottom & right)
    d.line([(inset, inset), (w - 1 - inset, inset)], fill=hx("#FCE07C"), width=2)
    d.line([(inset, inset), (inset, h - 1 - inset)], fill=hx("#FCE07C"), width=2)
    d.line([(inset, h - 1 - inset), (w - 1 - inset, h - 1 - inset)], fill=hx("#7A5214"), width=2)
    d.line([(w - 1 - inset, inset), (w - 1 - inset, h - 1 - inset)], fill=hx("#7A5214"), width=2)
    # Subtle thin inner dark trim
    i2 = inset + border_w + 4
    d.rectangle([i2, i2, w - 1 - i2, h - 1 - i2], outline=hx("#6E4E1E", 140), width=1)

    # Ornate corner L-brackets & glowing amethyst-gold studs
    corners = [
        (inset, inset, 1, 1),
        (w - 1 - inset, inset, -1, 1),
        (inset, h - 1 - inset, 1, -1),
        (w - 1 - inset, h - 1 - inset, -1, -1),
    ]
    for cx, cy, sx, sy in corners:
        # Thick gold L-bracket
        d.line([(cx, cy), (cx + sx * corner_len, cy)], fill=hx("#FCE07C"), width=border_w + 2)
        d.line([(cx, cy), (cx, cy + sy * corner_len)], fill=hx("#FCE07C"), width=border_w + 2)
        # Corner bevel square stud
        gx = cx + sx * (border_w + gem_radius + 3)
        gy = cy + sy * (border_w + gem_radius + 3)
        r = gem_radius
        d.polygon([(gx, gy - r - 2), (gx + r + 2, gy), (gx, gy + r + 2), (gx - r - 2, gy)],
                  fill=hx("#1A1128"), outline=hx("#E8BA42"))
        d.polygon([(gx, gy - r + 1), (gx + r - 1, gy), (gx, gy + r - 1), (gx - r + 1, gy)],
                  fill=hx("#C952FF"))
        d.rectangle([gx - 2, gy - 2, gx, gy], fill=hx("#FCE6FF"))


def paste_sprite_with_glow(
    canvas: Image.Image,
    sprite_32: Image.Image,
    scale: int,
    cx: int,
    cy: int,
    rim_color: Tuple[int, int, int],
    rim_alpha: int = 165,
    rim_blur: float = 16.0,
    shadow_offset: Tuple[int, int] = (0, 10),
) -> None:
    """Composite a crisp nearest-neighbor scaled 32x32 sprite with dark shadow & soft rim glow."""
    sw, sh = sprite_32.width * scale, sprite_32.height * scale
    scaled = sprite_32.resize((sw, sh), resample=Image.Resampling.NEAREST)
    x0 = cx - sw // 2
    y0 = cy - sh // 2

    alpha_mask = scaled.split()[3]

    # 1. Soft colored rim glow behind sprite
    glow_pad = int(rim_blur * 3)
    glow_box = Image.new("RGBA", (sw + glow_pad * 2, sh + glow_pad * 2), (0, 0, 0, 0))
    solid_rim = Image.new("RGBA", (sw, sh), (rim_color[0], rim_color[1], rim_color[2], rim_alpha))
    glow_box.paste(solid_rim, (glow_pad, glow_pad), alpha_mask)
    glow_box = glow_box.filter(ImageFilter.GaussianBlur(rim_blur))
    canvas.alpha_composite(glow_box, (x0 - glow_pad, y0 - glow_pad))

    # 2. Grounding dark silhouette drop shadow
    sh_pad = 24
    sh_box = Image.new("RGBA", (sw + sh_pad * 2, sh + sh_pad * 2), (0, 0, 0, 0))
    solid_dark = Image.new("RGBA", (sw, sh), (6, 4, 12, 195))
    sh_box.paste(solid_dark, (sh_pad, sh_pad), alpha_mask)
    sh_box = sh_box.filter(ImageFilter.GaussianBlur(8.0))
    canvas.alpha_composite(sh_box, (x0 - sh_pad + shadow_offset[0], y0 - sh_pad + shadow_offset[1]))

    # 3. Razor-sharp nearest-neighbor pixel sprite on top!
    canvas.alpha_composite(scaled, (x0, y0))


def draw_pixel_embers(
    canvas: Image.Image,
    embers: List[Tuple[int, int, int, RGBA]],
) -> None:
    """Draw crisp pixel-square floating soul embers with tiny soft glow."""
    glow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    crisp = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    cd = ImageDraw.Draw(crisp)
    for x, y, sz, col in embers:
        gd.rectangle([x - sz, y - sz, x + sz * 2, y + sz * 2], fill=(col[0], col[1], col[2], min(255, col[3] // 2)))
        cd.rectangle([x, y, x + sz - 1, y + sz - 1], fill=col)
    glow = glow.filter(ImageFilter.GaussianBlur(4.0))
    canvas.alpha_composite(glow)
    canvas.alpha_composite(crisp)


def draw_gold_beveled_title(
    canvas: Image.Image,
    text: str,
    cy: int,
    font: ImageFont.FreeTypeFont | ImageFont.ImageFont,
    tracking: int = 8,
) -> int:
    """Render wide-tracked beveled antique-gold display title centered horizontally; returns bottom y."""
    w, h = canvas.size
    tmp_draw = ImageDraw.Draw(canvas)

    # Measure total width with custom letter tracking
    char_widths = []
    max_ascent = 0
    max_h = 0
    for ch in text:
        bb = tmp_draw.textbbox((0, 0), ch, font=font)
        cw = bb[2] - bb[0]
        ch_h = bb[3] - bb[1]
        char_widths.append((ch, cw, bb[0], bb[1]))
        max_h = max(max_h, ch_h)
        max_ascent = max(max_ascent, -bb[1])

    total_w = sum(cw for _, cw, _, _ in char_widths) + tracking * (len(text) - 1)
    start_x = (w - total_w) // 2

    # Build crisp alpha mask of the tracked title
    mask = Image.new("L", (w, h), 0)
    md = ImageDraw.Draw(mask)
    cur_x = start_x
    for ch, cw, ox, _ in char_widths:
        md.text((cur_x - ox, cy), ch, fill=255, font=font)
        cur_x += cw + tracking

    # Extract tight vertical bounds of rendered glyphs
    bbox = mask.getbbox()
    if bbox is None:
        return cy + 60
    ty0, ty1 = bbox[1], bbox[3]

    # 1. Soft purple mystical glow behind title
    glow_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    glow_fill = Image.new("RGBA", (w, h), (168, 66, 245, 130))
    glow_layer.paste(glow_fill, (0, 0), mask)
    glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(14.0))
    canvas.alpha_composite(glow_layer)

    # 2. Crisp dark obsidian 3D drop shadow + thick dark outline stroke
    outline_mask = mask.filter(ImageFilter.MaxFilter(7))
    shadow_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    shadow_fill = Image.new("RGBA", (w, h), (7, 4, 14, 245))
    shadow_layer.paste(shadow_fill, (0, 5), outline_mask)
    shadow_layer = shadow_layer.filter(ImageFilter.GaussianBlur(3.0))
    canvas.alpha_composite(shadow_layer)

    stroke_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    stroke_fill = Image.new("RGBA", (w, h), (16, 10, 26, 255))
    stroke_layer.paste(stroke_fill, (0, 0), outline_mask)
    canvas.alpha_composite(stroke_layer)

    # 3. Rich vertical antique-gold gradient fill
    grad = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gpx = grad.load()
    span = max(1, ty1 - ty0)
    c_top = (255, 248, 202)
    c_mid = (238, 192, 76)
    c_bot = (163, 106, 24)
    for y in range(ty0, ty1 + 1):
        t = (y - ty0) / span
        if t < 0.45:
            u = t / 0.45
            col = (
                int(c_top[0] + (c_mid[0] - c_top[0]) * u),
                int(c_top[1] + (c_mid[1] - c_top[1]) * u),
                int(c_top[2] + (c_mid[2] - c_top[2]) * u),
                255,
            )
        else:
            u = (t - 0.45) / 0.55
            col = (
                int(c_mid[0] + (c_bot[0] - c_mid[0]) * u),
                int(c_mid[1] + (c_bot[1] - c_mid[1]) * u),
                int(c_mid[2] + (c_bot[2] - c_mid[2]) * u),
                255,
            )
        for x in range(bbox[0], bbox[2] + 1):
            gpx[x, y] = col

    title_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    title_layer.paste(grad, (0, 0), mask)
    canvas.alpha_composite(title_layer)

    # Subtle 1px bright specular bevel along top edge of letters
    shifted_down = ImageChops.offset(mask, 0, 2)
    top_edge = ImageChops.subtract(mask, shifted_down)
    hi_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    hi_layer.paste(Image.new("RGBA", (w, h), (255, 252, 232, 130)), (0, 0), top_edge)
    canvas.alpha_composite(hi_layer)

    return ty1


# ---------------------------------------------------------------------------
# 1. OFFICIAL 512x512 MOD ICON
# ---------------------------------------------------------------------------

def build_icon_512(doll_straw_bound: Image.Image) -> Image.Image:
    size = 512
    canvas = make_radial_bg(
        size, size,
        center=(256, 256),
        c_inner=(42, 22, 72),
        c_mid=(23, 14, 42),
        c_outer=(11, 8, 19),
    )

    # Soft central mystical violet + warm golden halo behind the doll
    draw_glow_disc(canvas, 256, 260, 175, 175, (150, 52, 235), max_alpha=105, blur_radius=36.0)
    draw_glow_disc(canvas, 256, 256, 115, 115, (238, 176, 62), max_alpha=70, blur_radius=28.0)

    # Concentric glowing soul-altar rune circle
    draw_ritual_circle(
        canvas,
        cx=256, cy=256,
        r_outer=196, r_inner=150,
        col_purple=hx("#B84AFF", 200),
        col_cyan=hx("#45EBEB", 175),
        col_gold=hx("#F5CE62", 220),
        line_w=4,
        glow_blur=7.0,
    )

    # Bold centered nearest-neighbor #S1 Straw Voodoo Doll (Bound) at 12x = 384x384!
    paste_sprite_with_glow(
        canvas,
        doll_straw_bound,
        scale=12,
        cx=258,
        cy=260,
        rim_color=(215, 110, 255),
        rim_alpha=175,
        rim_blur=18.0,
        shadow_offset=(0, 12),
    )

    # Clean floating pixel soul embers around crest
    draw_pixel_embers(canvas, [
        (82, 118, 6, hx("#E075FF", 225)),
        (420, 108, 6, hx("#52F5F5", 220)),
        (74, 382, 5, hx("#FCE07C", 215)),
        (430, 368, 6, hx("#D966FF", 225)),
        (146, 76, 4, hx("#52F5F5", 200)),
        (372, 424, 5, hx("#FCE07C", 210)),
        (408, 224, 4, hx("#FF5277", 215)),
    ])

    # Crisp antique-gold & dark-obsidian border frame with corner gems
    draw_ornate_frame(canvas, inset=14, corner_len=44, border_w=5, gem_radius=8)
    return canvas


def build_icon_qa_sizes(icon_512: Image.Image) -> Image.Image:
    """Create a multi-scale thumbnail QA check (512, 128, 64, 32px on dark & light backgrounds)."""
    qa = Image.new("RGBA", (860, 560), hx("#141722"))
    d = ImageDraw.Draw(qa)
    f_hdr = load_font(["segoeuib.ttf", "arialbd.ttf"], 15)
    f_cap = load_font(["segoeuib.ttf", "arialbd.ttf"], 12)

    d.text((24, 14), "VoodooCraft Mod Icon QA - Full 512x512 & Downscaled Modrinth/CurseForge/ModMenu Thumbnails",
           fill=hx("#F2EFFA"), font=f_hdr)

    # Left: 460x460 view of 512 icon
    big = icon_512.resize((460, 460), resample=Image.Resampling.LANCZOS)
    qa.paste(big, (24, 52), big)
    d.text((24, 520), "512x512 Official Mod Icon", fill=hx("#C8D0E8"), font=f_cap)

    # Right: dark card (Modrinth/CurseForge dark mode) + light card (light mode)
    for row_idx, (bg_col, txt_col, mode_lbl) in enumerate([
        (hx("#1E212B"), hx("#D8DFF2"), "Dark Mode Thumbnails (128 / 64 / 32px)"),
        (hx("#E6E8EE"), hx("#262B38"), "Light Mode Thumbnails (128 / 64 / 32px)"),
    ]):
        ry = 52 + row_idx * 238
        d.rounded_rectangle([512, ry, 836, ry + 216], radius=10, fill=bg_col, outline=hx("#404760"), width=1)
        d.text((528, ry + 12), mode_lbl, fill=txt_col, font=f_cap)
        cx = 532
        for sz in (128, 64, 32):
            th = icon_512.resize((sz, sz), resample=Image.Resampling.LANCZOS)
            ty = ry + 178 - sz
            qa.paste(th, (cx, ty), th)
            d.text((cx, ry + 186), f"{sz}px", fill=txt_col, font=f_cap)
            cx += sz + 28
    return qa


# ---------------------------------------------------------------------------
# 2. OFFICIAL 1280x640 STOREFRONT BANNER / GALLERY COVER
# ---------------------------------------------------------------------------

def draw_pedestal_disc(
    canvas: Image.Image,
    cx: int,
    cy: int,
    rx: int,
    ry: int,
    glow_rgb: Tuple[int, int, int],
    ring_col: RGBA,
) -> None:
    """Draw a glowing mystical ritual pedestal oval beneath a showcase sprite."""
    draw_glow_disc(canvas, cx, cy, rx * 1.15, ry * 1.45, glow_rgb, max_alpha=95, blur_radius=18.0)

    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    # Dark obsidian disc base
    d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=hx("#140E21", 210), outline=ring_col, width=2)
    # Inner bright rune ring
    d.ellipse([cx - int(rx * 0.72), cy - int(ry * 0.68), cx + int(rx * 0.72), cy + int(ry * 0.68)],
              outline=(ring_col[0], ring_col[1], ring_col[2], 145), width=1)
    canvas.alpha_composite(layer)


def build_banner_1280x640(items: dict) -> Image.Image:
    w, h = 1280, 640
    canvas = make_radial_bg(
        w, h,
        center=(640, 340),
        c_inner=(38, 20, 66),
        c_mid=(19, 13, 36),
        c_outer=(9, 8, 17),
        aspect_y=1.45,
    )

    # Subtle giant ritual altar circle watermark glowing behind center stage
    draw_ritual_circle(
        canvas,
        cx=640, cy=360,
        r_outer=285, r_inner=222,
        col_purple=hx("#9D3CE8", 75),
        col_cyan=hx("#38D6E0", 65),
        col_gold=hx("#E6B842", 85),
        line_w=3,
        glow_blur=10.0,
    )

    # Subtle horizon mist band anchoring the lower showcase stage
    draw_glow_disc(canvas, 640, 490, 560, 95, (92, 34, 158), max_alpha=65, blur_radius=40.0)
    draw_glow_disc(canvas, 640, 115, 420, 75, (145, 78, 215), max_alpha=55, blur_radius=36.0)

    # 1. Regal beveled antique-gold display title: "VOODOOCRAFT"
    font_title = load_font(["palab.ttf", "constanb.ttf", "georgiab.ttf", "arialbd.ttf"], 84)
    title_bottom = draw_gold_beveled_title(canvas, "VOODOOCRAFT", cy=40, font=font_title, tracking=10)

    # 2. Clean decorative gold divider line & crisp subtitle pill
    d = ImageDraw.Draw(canvas)
    div_y = title_bottom + 14
    d.line([(360, div_y), (920, div_y)], fill=hx("#C99632", 180), width=2)
    # Tiny center diamond ornament on divider
    d.polygon([(640, div_y - 5), (646, div_y), (640, div_y + 5), (634, div_y)], fill=hx("#FCE07C"))
    d.polygon([(356, div_y - 3), (360, div_y), (356, div_y + 3), (352, div_y)], fill=hx("#C99632"))
    d.polygon([(924, div_y - 3), (928, div_y), (924, div_y + 3), (920, div_y)], fill=hx("#C99632"))

    subtitle = "Fabric & NeoForge  |  1.21.1 - 26.4  |  Tiered Curses, Rituals & Wards"
    font_sub = load_font(["segoeuib.ttf", "trebucbd.ttf", "arialbd.ttf"], 21)
    bb_sub = d.textbbox((0, 0), subtitle, font=font_sub)
    sub_w = bb_sub[2] - bb_sub[0]
    sub_h = bb_sub[3] - bb_sub[1]
    sub_x = (w - sub_w) // 2
    sub_y = div_y + 14

    # Translucent dark obsidian pill behind subtitle with exact optical vertical centering
    pill_pad_x = 28
    pill_top = div_y + 12
    pill_h = 38
    pill_bot = pill_top + pill_h
    pill_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    pd = ImageDraw.Draw(pill_layer)
    pd.rounded_rectangle(
        [sub_x - pill_pad_x, pill_top, sub_x + sub_w + pill_pad_x, pill_bot],
        radius=19,
        fill=hx("#0D0917", 185),
        outline=hx("#9E732B", 165),
        width=1,
    )
    canvas.alpha_composite(pill_layer)

    text_y = pill_top + (pill_h - (bb_sub[1] + bb_sub[3])) // 2
    d = ImageDraw.Draw(canvas)
    d.text((sub_x + 1, text_y + 2), subtitle, fill=hx("#080510"), font=font_sub)
    d.text((sub_x, text_y), subtitle, fill=hx("#EDE6FA"), font=font_sub)

    # 3. Five-Sprite Hero Lineup (Taglock | Tier I Straw | Tier II Soul | Tier III Abyssal | Voodoo Ward)
    lineup = [
        # (sprite_key, scale, cx, cy, ped_y, ped_rx, glow_rgb, ring_hex, label, label_hex)
        ("taglock_needle_filled",     5, 165, 382, 488, 68, (230, 42, 110), "#E84578", "TAGLOCK NEEDLE",     "#F0A8C4"),
        ("straw_voodoo_doll_bound",   6, 392, 368, 486, 82, (232, 168, 56), "#E8B852", "TIER I - STRAW",     "#F5D47A"),
        ("soul_voodoo_doll_bound",    6, 640, 364, 486, 86, (56, 224, 228), "#47E6E6", "TIER II - SOUL",     "#8AF5F5"),
        ("abyssal_voodoo_doll_bound", 7, 892, 344, 486, 92, (198, 72, 245), "#DF6BFF", "TIER III - ABYSSAL", "#F0AEFF"),
        ("voodoo_ward",               5, 1118, 382, 488, 68, (46, 212, 138), "#4AE09E", "VOODOO WARD",        "#9CF2C8"),
    ]

    font_lbl = load_font(["segoeuib.ttf", "arialbd.ttf"], 14)

    # Draw pedestals first so shadows & sprites sit cleanly above them
    for _, _, cx, _, ped_y, ped_rx, glow_rgb, ring_hex, _, _ in lineup:
        draw_pedestal_disc(canvas, cx, ped_y, ped_rx, 20, glow_rgb, hx(ring_hex, 215))

    # Draw crisp nearest-neighbor sprites + crisp labels
    for key, scale, cx, cy, ped_y, _, glow_rgb, _, label, lbl_hex in lineup:
        paste_sprite_with_glow(
            canvas,
            items[key],
            scale=scale,
            cx=cx,
            cy=cy,
            rim_color=glow_rgb,
            rim_alpha=155,
            rim_blur=18.0,
            shadow_offset=(0, 12),
        )
        d = ImageDraw.Draw(canvas)
        bbl = d.textbbox((0, 0), label, font=font_lbl)
        lw = bbl[2] - bbl[0]
        lx = cx - lw // 2
        ly = ped_y + 32
        d.text((lx + 1, ly + 1), label, fill=hx("#080510"), font=font_lbl)
        d.text((lx, ly), label, fill=hx(lbl_hex), font=font_lbl)

    # Subtle tier progression chevrons between Straw -> Soul -> Abyssal
    d = ImageDraw.Draw(canvas)
    for ax in (514, 762):
        ay = 372
        d.line([(ax - 8, ay - 9), (ax + 4, ay), (ax - 8, ay + 9)], fill=hx("#C99632", 180), width=3)

    # Atmospheric pixel-crisp drifting purple, cyan & gold soul embers across banner
    draw_pixel_embers(canvas, [
        (72, 92, 5, hx("#D66BFF", 210)),
        (142, 186, 4, hx("#52F5F5", 195)),
        (238, 86, 5, hx("#FCE07C", 210)),
        (292, 232, 4, hx("#FF5277", 200)),
        (482, 246, 4, hx("#FCE07C", 190)),
        (788, 238, 5, hx("#52F5F5", 205)),
        (1008, 224, 5, hx("#E075FF", 215)),
        (1062, 92, 5, hx("#FCE07C", 210)),
        (1196, 168, 5, hx("#4AE09E", 210)),
        (1208, 492, 4, hx("#52F5F5", 195)),
        (84, 514, 4, hx("#E075FF", 195)),
        (958, 126, 4, hx("#FF4D6A", 200)),
        (320, 560, 4, hx("#FCE07C", 185)),
        (960, 565, 4, hx("#D66BFF", 185)),
    ])

    # Crisp matching antique-gold & obsidian outer storefront border
    draw_ornate_frame(canvas, inset=12, corner_len=48, border_w=4, gem_radius=7)
    return canvas


def main() -> None:
    STORE_DIR.mkdir(parents=True, exist_ok=True)
    ARTIFACT_DIR.mkdir(parents=True, exist_ok=True)
    (ARTIFACT_DIR / "scratch").mkdir(parents=True, exist_ok=True)

    needed = [
        "straw_voodoo_doll_bound",
        "soul_voodoo_doll_bound",
        "abyssal_voodoo_doll_bound",
        "taglock_needle_filled",
        "voodoo_ward",
    ]
    items = {}
    for name in needed:
        p = ITEM_TEX_DIR / f"{name}.png"
        im = Image.open(p).convert("RGBA")
        assert im.size == (32, 32), f"Expected 32x32 sprite for {name}, got {im.size}"
        items[name] = im

    # 1. Official 512x512 Mod Icon
    icon_512 = build_icon_512(items["straw_voodoo_doll_bound"])
    assert icon_512.size == (512, 512) and icon_512.mode == "RGBA"
    icon_512.save(MOD_ICON_PATH, "PNG")
    icon_512.save(STORE_DIR / "icon_512.png", "PNG")
    shutil.copy2(STORE_DIR / "icon_512.png", ARTIFACT_DIR / "icon_512.png")

    # Multi-scale icon QA preview in scratch
    icon_qa = build_icon_qa_sizes(icon_512)
    icon_qa.save(ARTIFACT_DIR / "scratch" / "icon_qa_sizes.png", "PNG")

    # 2. Official 1280x640 Storefront Banner
    banner = build_banner_1280x640(items)
    assert banner.size == (1280, 640) and banner.mode == "RGBA"
    banner.save(STORE_DIR / "banner_1280x640.png", "PNG")
    shutil.copy2(STORE_DIR / "banner_1280x640.png", ARTIFACT_DIR / "banner_1280x640.png")

    print(f"Saved 512x512 icon to {MOD_ICON_PATH}, {STORE_DIR / 'icon_512.png'}, and artifacts.")
    print(f"Saved 1280x640 banner to {STORE_DIR / 'banner_1280x640.png'} and artifacts.")


if __name__ == "__main__":
    main()
