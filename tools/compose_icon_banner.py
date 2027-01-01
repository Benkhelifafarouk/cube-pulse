"""Compose the docs/icon.png banner from the rendered launcher artwork.

The banner mirrors docs/icon.html: a large squircle tile, a round mask of the
same artwork, three small-size previews (96 / 64 / 48 px) and a monochrome
themed icon panel, with the CUBE TIMER wordmark underneath.

Run after `tools/render_vector.py` has produced the layer PNGs.
"""
from __future__ import annotations

import os
import sys

from PIL import Image, ImageDraw, ImageFont

W, H = 1000, 750
BG_TOP = (16, 28, 46)
BG_BOTTOM = (4, 6, 10)
TILE = 300


def lerp(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))  # type: ignore[return-value]


def background() -> Image.Image:
    img = Image.new("RGB", (W, H), BG_BOTTOM)
    pixels = img.load()
    for y in range(H):
        # The radial glow is centred near the top of the banner.
        for x in range(W):
            dx = (x - W / 2) / 520.0
            dy = (y - 40) / 300.0
            t = max(0.0, 1.0 - (dx * dx + dy * dy))
            t = t ** 1.6
            pixels[x, y] = lerp(BG_BOTTOM, BG_TOP, t)
    return img


def rounded_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, size * 4 - 1, size * 4 - 1), radius=radius * 4, fill=255
    )
    return mask.resize((size, size), Image.LANCZOS)


def circle_mask(size: int) -> Image.Image:
    mask = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def tile(art: Image.Image, size: int, mask: Image.Image) -> Image.Image:
    art = art.resize((size, size), Image.LANCZOS).convert("RGBA")
    art.putalpha(mask)
    return art


def find_font(bold: bool, size: int) -> ImageFont.FreeTypeFont:
    names = (
        "segoeuib.ttf" if bold else "segoeui.ttf",
        "arialbd.ttf" if bold else "arial.ttf",
    )
    for name in names:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def main(preview_dir: str, out_path: str) -> None:
    art_path = os.path.join(preview_dir, "composite.png")
    mono_path = os.path.join(preview_dir, "mono.png")
    art = Image.open(art_path).convert("RGBA")
    mono = Image.open(mono_path).convert("RGBA")

    banner = background().convert("RGBA")

    # Large squircle tile, left.
    x = 48
    y = 40
    banner.alpha_composite(tile(art, TILE, rounded_mask(TILE, 68)), (x, y))
    # Round mask tile beside it.
    x2 = 48 + TILE + 40
    banner.alpha_composite(tile(art, TILE, circle_mask(TILE)), (x2, y))

    # Small-size previews, right column.
    draw = ImageDraw.Draw(banner)
    small_x = x2 + TILE + 40
    small_y = 40
    for size in (96, 64, 48):
        banner.alpha_composite(
            tile(art, size, rounded_mask(size, round(size * 0.22))), (small_x, small_y)
        )
        label = find_font(False, 11)
        draw.text((small_x + size + 10, small_y + size // 2 - 7), f"{size} px", font=label, fill=(143, 160, 184))
        small_y += size + 18

    # Monochrome themed icon panel.
    mono_size = 150
    panel = Image.new("RGBA", (mono_size, mono_size), (27, 35, 48, 255))
    mono_scaled = mono.resize((mono_size, mono_size), Image.LANCZOS)
    panel.alpha_composite(mono_scaled)
    panel.putalpha(circle_mask(mono_size))
    banner.alpha_composite(panel, (48, H - 60 - mono_size))

    # Wordmark under the two large tiles.
    font_big = find_font(True, 26)
    word_y = y + TILE + 26
    cube_w = draw.textlength("CUBE", font=font_big)
    timer_w = draw.textlength("TIMER", font=font_big)
    start_x = x + (TILE - (cube_w + timer_w + 10)) / 2
    draw.text((start_x, word_y), "CUBE", font=font_big, fill=(244, 244, 243))
    draw.text((start_x + cube_w + 10, word_y), "TIMER", font=font_big, fill=(112, 220, 241))

    caption = find_font(False, 13)
    draw.text(
        (start_x, word_y + 40),
        "Adaptive foreground · round mask · Android 13+ monochrome",
        font=caption,
        fill=(143, 160, 184),
    )
    draw.text(
        (48 + mono_size + 22, H - 60 - mono_size + 44),
        "Themed icon (monochrome)",
        font=find_font(True, 15),
        fill=(245, 247, 250),
    )
    draw.text(
        (48 + mono_size + 22, H - 60 - mono_size + 68),
        "Single alpha mask for Android 13+ themed icons.",
        font=caption,
        fill=(143, 160, 184),
    )

    banner.convert("RGB").save(out_path, "PNG", optimize=True)
    print(f"wrote {out_path}")


if __name__ == "__main__":
    preview_dir = sys.argv[1] if len(sys.argv) > 1 else "preview"
    out_path = sys.argv[2] if len(sys.argv) > 2 else "docs/icon.png"
    main(preview_dir, out_path)
