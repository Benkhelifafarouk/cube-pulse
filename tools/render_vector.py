#!/usr/bin/env python3
"""
Renders the generated Android VectorDrawable launcher assets to PNG so the
result can be compared against the CUBE TIMER reference artwork.

Supports the subset of VectorDrawable features used by the icon:
path (fill/stroke), circle/arc approximations via path data, and
aapt gradients (radial) via a linear/radial approximation.
"""

import math
import os
import re
import sys
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFilter

ANDROID = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
SIZE = 512
SS = 4  # supersampling factor


def parse_color(value, default=(255, 255, 255)):
    if not value:
        return default
    value = value.strip()
    if value.startswith("#"):
        h = value[1:]
        if len(h) == 3:
            h = "".join(c * 2 for c in h)
        if len(h) == 6:
            return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
        if len(h) == 8:
            return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
    return default


def parse_path(data):
    """Parse SVG-ish path data into a list of (cmd, params) tuples."""
    tokens = re.findall(r"[MmLlHhVvCcSsQqTtAaZz]|-?\d*\.?\d+(?:e[-+]?\d+)?", data)
    cmds = []
    i = 0
    current = None
    while i < len(tokens):
        tok = tokens[i]
        if tok.isalpha():
            current = tok
            i += 1
            if tok in ("z", "Z"):
                cmds.append((tok, []))
                continue
        nums = []
        while i < len(tokens) and not tokens[i].isalpha():
            nums.append(float(tokens[i]))
            i += 1
        if current is None:
            continue
        if current in ("M", "m"):
            for k in range(0, len(nums) - 1, 2):
                cmds.append((current if k == 0 else ("L" if current == "M" else "l"), nums[k:k + 2]))
            current = "L" if current == "M" else "l"
        elif current in ("L", "l"):
            for k in range(0, len(nums) - 1, 2):
                cmds.append((current, nums[k:k + 2]))
        elif current in ("H", "h"):
            for v in nums:
                cmds.append((current, [v]))
        elif current in ("V", "v"):
            for v in nums:
                cmds.append((current, [v]))
        elif current in ("C", "c"):
            for k in range(0, len(nums) - 5, 6):
                cmds.append((current, nums[k:k + 6]))
        elif current in ("A", "a"):
            for k in range(0, len(nums) - 6, 7):
                cmds.append((current, nums[k:k + 7]))
        else:
            for k in range(0, len(nums) - 1, 2):
                cmds.append((current, nums[k:k + 2]))
    return cmds


def flatten(cmds, width, height, samples=24):
    """Convert path commands into polylines (list of point lists)."""
    subpaths = []
    pts = []
    x = y = 0.0
    start = (0.0, 0.0)
    for cmd, p in cmds:
        rel = cmd.islower()
        c = cmd.upper()
        if c == "M":
            if len(p) >= 2:
                if pts:
                    subpaths.append(pts)
                x, y = (x + p[0], y + p[1]) if rel else (p[0], p[1])
                pts = [(x, y)]
                start = (x, y)
        elif c == "L":
            if len(p) >= 2:
                x, y = (x + p[0], y + p[1]) if rel else (p[0], p[1])
                pts.append((x, y))
        elif c == "H":
            x = x + p[0] if rel else p[0]
            pts.append((x, y))
        elif c == "V":
            y = y + p[0] if rel else p[0]
            pts.append((x, y))
        elif c == "C":
            if len(p) >= 6:
                p0 = (x, y)
                p1 = (p0[0] + p[2], p0[1] + p[3]) if rel else (p[2], p[3])
                p2 = (p[1][0] + p[4], p[1][1] + p[5]) if rel else (p[4], p[5])
                p3 = (p2[0] + p[6], p2[1] + p[7]) if rel else (p[6], p[7])
                for t in range(1, samples + 1):
                    tt = t / samples
                    mt = 1 - tt
                    bx = (mt**3 * p0[0] + 3 * mt**2 * tt * p1[0] + 3 * mt * tt**2 * p2[0] + tt**3 * p3[0])
                    by = (mt**3 * p0[1] + 3 * mt**2 * tt * p1[1] + 3 * mt * tt**2 * p2[1] + tt**3 * p3[1])
                    pts.append((bx, by))
                x, y = p3
        elif c == "A":
            if len(p) >= 7:
                rx, ry = abs(p[0]), abs(p[1])
                rot = math.radians(p[2])
                large = 1 if p[3] else 0
                sweep = 1 if p[4] else 0
                # The current point is the arc start; (p[5], p[6]) is the end.
                x1, y1 = (x + p[5], y + p[6]) if rel else (p[5], p[6])
                x0, y0 = x, y
                dx2, dy2 = (x0 - x1) / 2.0, (y0 - y1) / 2.0
                x1p = math.cos(rot) * dx2 + math.sin(rot) * dy2
                y1p = -math.sin(rot) * dx2 + math.cos(rot) * dy2
                lam = (x1p**2) / (rx**2 if rx else 1e-9) + (y1p**2) / (ry**2 if ry else 1e-9)
                if lam > 1:
                    scale = math.sqrt(lam)
                    rx *= scale
                    ry *= scale
                num = rx**2 * ry**2 - rx**2 * y1p**2 - ry**2 * x1p**2
                den = rx**2 * y1p**2 + ry**2 * x1p**2
                coef = math.sqrt(max(0.0, num / den)) if den else 0.0
                if large == sweep:
                    coef = -coef
                cxp = coef * rx * y1p / ry
                cyp = -coef * ry * x1p / rx
                cx = math.cos(rot) * cxp - math.sin(rot) * cyp + (x0 + x1) / 2.0
                cy = math.sin(rot) * cxp + math.cos(rot) * cyp + (y0 + y1) / 2.0
                ang1 = math.atan2((y1p - cyp) / ry, (x1p - cxp) / rx)
                ang2 = math.atan2((-y1p - cyp) / ry, (-x1p - cxp) / rx)
                delta = ang2 - ang1
                if sweep and delta < 0:
                    delta += 2 * math.pi
                if not sweep and delta > 0:
                    delta -= 2 * math.pi
                for t in range(1, samples + 1):
                    ang = ang1 + delta * t / samples
                    bx = cx + rx * math.cos(ang) * math.cos(rot) - ry * math.sin(ang) * math.sin(rot)
                    by = cy + rx * math.cos(ang) * math.sin(rot) + ry * math.sin(ang) * math.cos(rot)
                    pts.append((bx, by))
                x, y = x1, y1
        elif c == "Z":
            if pts:
                pts.append(start)
                subpaths.append(pts)
                pts = []
    if pts:
        subpaths.append(pts)
    return subpaths


def scale_points(subpaths, vw, vh, canvas_size=SIZE * SS):
    # The canvas is supersampled by SS, so coordinates must be scaled to the
    # supersampled size rather than the final output size.
    sx = canvas_size / vw
    sy = canvas_size / vh
    return [[(px * sx, py * sy) for px, py in sp] for sp in subpaths]


def gradient_fill(path_el, vw, vh):
    """Return (start_color, end_color, gradient_type, cx, cy, radius)."""
    attr = path_el.find(f"{AAPT}attr")
    if attr is None:
        return None
    grad = attr.find("gradient")
    if grad is None:
        return None
    def g(name, default):
        v = grad.get(ANDROID + name)
        return v if v is not None else default
    return (
        parse_color(g("startColor", "#FFFFFF")),
        parse_color(g("endColor", "#000000")),
        g("type", "linear"),
        float(g("centerX", "0")),
        float(g("centerY", "0")),
        float(g("gradientRadius", "0")),
    )


def render(vector_path, out_path, size=SIZE):
    tree = ET.parse(vector_path)
    root = tree.getroot()
    vw = float(root.get(ANDROID + "viewportWidth", "108"))
    vh = float(root.get(ANDROID + "viewportHeight", "108"))

    canvas = Image.new("RGBA", (size * SS, size * SS), (0, 0, 0, 0))
    draw = ImageDraw.Draw(canvas)

    for el in root:
        if not el.tag.endswith("path"):
            continue
        data = el.get(ANDROID + "pathData", "")
        if not data.strip():
            continue
        fill_raw = el.get(ANDROID + "fillColor", "#00000000")
        stroke_raw = el.get(ANDROID + "strokeColor", None)
        stroke_w = float(el.get(ANDROID + "strokeWidth", "0") or 0)
        alpha = float(el.get(ANDROID + "strokeAlpha", "1") or 1)
        fill_alpha = float(el.get(ANDROID + "fillAlpha", "1") or 1)
        line_cap = el.get(ANDROID + "strokeLineCap", "butt")
        line_join = el.get(ANDROID + "strokeLineJoin", "miter")

        subpaths = scale_points(flatten(parse_path(data), vw, vh), vw, vh)

        grad = gradient_fill(el, vw, vh)
        if grad:
            sc, ec, gtype, gcx, gcy, grad_r = grad
            sx = SIZE * SS / vw
            gcx_px, gcy_px = gcx * sx, gcy * sx
            grad_r_px = grad_r * sx
            for sp in subpaths:
                xs = [p[0] for p in sp]
                ys = [p[1] for p in sp]
                bbox = (min(xs) - 2, min(ys) - 2, max(xs) + 2, max(ys) + 2)
                bw = max(1, int(bbox[2] - bbox[0]))
                bh = max(1, int(bbox[3] - bbox[1]))
                mask = Image.new("L", (bw, bh), 0)
                md = ImageDraw.Draw(mask)
                md.polygon([(p[0] - bbox[0], p[1] - bbox[1]) for p in sp], fill=255)
                grad_img = Image.new("RGBA", (bw, bh))
                gd = ImageDraw.Draw(grad_img)
                # Paint the full end colour first: Android's radial gradient
                # clamps to the end colour beyond gradientRadius instead of
                # leaving the shape transparent.
                gd.rectangle((0, 0, bw - 1, bh - 1), fill=ec + (255,))
                steps = 96
                for i in range(steps):
                    t = i / (steps - 1)
                    col = tuple(int(sc[k] + (ec[k] - sc[k]) * t) for k in range(3))
                    if gtype == "radial":
                        d = t * grad_r_px
                    else:
                        d = t * grad_r_px if grad_r_px else t * size
                    rad = max(1, int(d))
                    box = (gcx_px - rad - bbox[0], gcy_px - rad - bbox[1],
                           gcx_px + rad - bbox[0], gcy_px + rad - bbox[1])
                    gd.ellipse(box, fill=col + (255,))
                # Composite the gradient through the shape mask instead of
                # pasting it, which would otherwise wipe the alpha channel.
                canvas.alpha_composite(
                    Image.composite(grad_img, Image.new("RGBA", (bw, bh), (0, 0, 0, 0)), mask),
                    (int(bbox[0]), int(bbox[1])))
            continue

        fill_col = None
        if fill_raw and fill_raw != "#00000000":
            fill_col = parse_color(fill_raw) + (int(255 * fill_alpha),)
        stroke_col = None
        if stroke_raw and stroke_w > 0:
            stroke_col = parse_color(stroke_raw) + (int(255 * alpha),)
        for sp in subpaths:
            pts = list(sp)
            if fill_col:
                draw.polygon(pts, fill=fill_col)
            if stroke_col:
                w = max(1, int(round(stroke_w * (SIZE * SS / vw))))
                # Build the stroke as an explicit offset polygon so the caps
                # land exactly on the endpoints, like Android's butt caps.
                for i in range(len(pts) - 1):
                    (x0, y0), (x1, y1) = pts[i], pts[i + 1]
                    dx, dy = x1 - x0, y1 - y0
                    length = math.hypot(dx, dy)
                    if length < 1e-9:
                        continue
                    nx, ny = -dy / length * w / 2.0, dx / length * w / 2.0
                    quad = [(x0 + nx, y0 + ny), (x1 + nx, y1 + ny),
                            (x1 - nx, y1 - ny), (x0 - nx, y0 - ny)]
                    draw.polygon(quad, fill=stroke_col)
                if line_cap == "round":
                    r = w / 2.0
                    for p in (pts[0], pts[-1]):
                        draw.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=stroke_col)

    canvas = canvas.resize((size, size), Image.LANCZOS)
    canvas.save(out_path)
    print(f"rendered {out_path}")


if __name__ == "__main__":
    res = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res"
    out = sys.argv[2] if len(sys.argv) > 2 else "."
    os.makedirs(out, exist_ok=True)
    render(os.path.join(res, "drawable", "ic_launcher_background.xml"),
           os.path.join(out, "bg.png"))
    render(os.path.join(res, "drawable", "ic_launcher_foreground.xml"),
           os.path.join(out, "fg.png"))
    render(os.path.join(res, "drawable", "ic_launcher_monochrome.xml"),
           os.path.join(out, "mono.png"))

    # Flattened adaptive icon: background layer underneath the foreground.
    bg = Image.open(os.path.join(out, "bg.png")).convert("RGBA")
    fg = Image.open(os.path.join(out, "fg.png")).convert("RGBA")
    composite = Image.alpha_composite(bg, fg)
    composite.save(os.path.join(out, "composite.png"))
    print(f"rendered {os.path.join(out, 'composite.png')}")
