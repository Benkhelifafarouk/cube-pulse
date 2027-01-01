#!/usr/bin/env python3
"""
Converts the generated Android VectorDrawable launcher assets into a single
standalone SVG used by the docs/ preview pages.

The output mirrors the adaptive icon exactly: the charcoal background layer
plus the CUBE TIMER foreground artwork, both in the 108x108 viewport.
"""

import os
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")


def colour(value, default="none"):
    if not value:
        return default
    value = value.strip()
    if value.startswith("#") and len(value) == 9:
        # #AARRGGBB -> rgba(...) with the alpha kept separate
        alpha = int(value[1:3], 16) / 255.0
        rgb = value[3:]
        r, g, b = (int(rgb[i:i + 2], 16) for i in (0, 2, 4))
        return f"rgba({r},{g},{b},{alpha:.3f})"
    return value


def gradient_defs(node, index):
    """Render an <aapt:attr> gradient as an SVG <radialGradient>."""
    grad = node.find(f"{AAPT}attr/gradient")
    if grad is None:
        return None, None
    def attr(name):
        value = grad.get(ANDROID + name)
        return float(value) if value is not None else None
    start = colour(grad.get(ANDROID + "startColor"))
    end = colour(grad.get(ANDROID + "endColor"))
    cx = attr("centerX") or 0.0
    cy = attr("centerY") or 0.0
    radius = attr("gradientRadius") or 100.0
    grad_id = f"g{index}"
    defs = (f'<radialGradient id="{grad_id}" gradientUnits="userSpaceOnUse" '
            f'cx="{cx}" cy="{cy}" r="{radius}">'
            f'<stop offset="0" stop-color="{start}"/>'
            f'<stop offset="1" stop-color="{end}"/>'
            f'</radialGradient>')
    return defs, f"url(#{grad_id})"


def convert(path, defs):
    tree = ET.parse(path)
    root = tree.getroot()
    out = []
    for node in root:
        if node.tag != "path":
            continue
        data = node.get(ANDROID + "pathData")
        if not data:
            continue
        attrs = []
        fill = node.get(ANDROID + "fillColor")
        stroke = node.get(ANDROID + "strokeColor")
        stroke_width = node.get(ANDROID + "strokeWidth")
        fill_alpha = node.get(ANDROID + "fillAlpha")
        stroke_alpha = node.get(ANDROID + "strokeAlpha")

        attr_node = node.find(f"{AAPT}attr")
        fill_ref = None
        if attr_node is not None:
            grad_defs, fill_ref = gradient_defs(node, len(defs))
            if grad_defs:
                defs.append(grad_defs)

        if fill_ref:
            attrs.append(f'fill="{fill_ref}"')
        elif fill:
            attrs.append(f'fill="{colour(fill)}"')
            if fill_alpha:
                attrs.append(f'fill-opacity="{float(fill_alpha)}"')
        if stroke and stroke_width:
            if not fill_ref and not fill:
                attrs.append('fill="none"')
            attrs.append(f'stroke="{colour(stroke)}"')
            attrs.append(f'stroke-width="{stroke_width}"')
            if stroke_alpha:
                attrs.append(f'stroke-opacity="{float(stroke_alpha)}"')
            if node.get(ANDROID + "strokeLineCap"):
                attrs.append(f'stroke-linecap="{node.get(ANDROID + "strokeLineCap")}"')
            if node.get(ANDROID + "strokeLineJoin"):
                attrs.append(f'stroke-linejoin="{node.get(ANDROID + "strokeLineJoin")}"')
        out.append(f'<path d="{data}" {" ".join(attrs)}/>')
    return out


def main():
    out_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "docs")
    os.makedirs(out_dir, exist_ok=True)

    defs = []
    body = []
    body += convert(os.path.join(RES, "drawable", "ic_launcher_background.xml"), defs)
    body += convert(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), defs)

    svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" '
        'width="108" height="108">'
        f'<defs>{"".join(defs)}</defs>'
        f'{"".join(body)}'
        '</svg>'
    )
    target = os.path.join(out_dir, "cube-timer-icon.svg")
    with open(target, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(svg)
    print(f"wrote {target} ({len(svg)} bytes)")

    # A monochrome variant for the themed-icon showcase.
    mono_defs = []
    mono_body = convert(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), mono_defs)
    mono_svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" '
        'width="108" height="108">'
        f'<defs>{"".join(mono_defs)}</defs>'
        f'{"".join(mono_body)}'
        '</svg>'
    )
    mono_target = os.path.join(out_dir, "cube-timer-icon-mono.svg")
    with open(mono_target, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(mono_target if False else mono_svg)
    print(f"wrote {mono_target} ({len(mono_svg)} bytes)")


if __name__ == "__main__":
    main()
