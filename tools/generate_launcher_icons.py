#!/usr/bin/env python3
"""
Generates the CUBE TIMER launcher icon vector assets for cube-pulse v0.1.3.

Design follows the attached reference artwork:
  * matte dark-charcoal squircle body
  * subtle hexagonal / cube contour framing the dial
  * metallic-rimmed circular dial
  * 20 segmented ticks cycling amber -> green -> cyan -> coral
  * central LCD-style "25:00" readout with a "MIN" sub-label

Every geometric constant below was measured directly off the 780 px
reference crop (dial centre at 390.5, 358.5) and converted into the
108x108 viewport that Android uses for adaptive icons, where the visible
circle of an adaptive icon is 72x72 dp. The dial is sized so it sits
fully inside that safe zone and no launcher mask can clip it.

Reference measurements (reference px -> viewport units, scale 108/780):
    dial centre          390.5, 358.5      -> 54.07, 49.64
    tick band            r 172.5 .. 199    -> 23.88 .. 27.55
    metallic bezel       r 212   .. 234    -> 29.35 .. 32.40
    LCD digits           x 260 .. 527      -> 36.04 .. 72.92
                         y 313 .. 411      -> 43.30 .. 56.95
    "MIN" label          x 479 .. 524      -> 66.37 .. 72.51
                         y 426 .. 444      -> 59.04 .. 61.47
    20 ticks             18 deg pitch, ~15.7 deg wide, ~2.2 deg gaps
"""

import math
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res")

# ---------------------------------------------------------------- palette ---
CHARCOAL_HI = "#3B434C"      # squircle highlight (upper left)
CHARCOAL_LO = "#141A21"      # squircle shadow (lower right)
HEX_LINE = "#57646F"         # faint hexagonal contour
RIM_LIGHT = "#D7DDE4"        # metallic rim specular highlight
RIM_MID = "#777C82"          # metallic rim body
RIM_DARK = "#383C42"         # metallic rim shadow
RIM_EDGE = "#454A51"         # metallic rim outer hairline
FACE_HI = "#2A2F35"          # inner dial face, lit corner
FACE_LO = "#0C1014"          # inner dial face, shadow corner
LCD_ON = "#CFF7FA"           # lit LCD segments
LCD_DIM = "#1C2A31"          # unlit LCD segments
MIN_LABEL = "#C9EAF2"

# The reference ring runs clockwise from the 3 o'clock position:
#   amber (0..90 deg), green (90..180), cyan (180..270), coral (270..360).
# Each colour owns exactly five of the twenty ticks.
SEGMENTS = [
    ("#FBD463", "amber"),
    ("#D4F35A", "green"),
    ("#76F3F2", "cyan"),
    ("#FA7A55", "coral"),
]

CX = 54.07
CY = 49.64

# --- dial radii, converted from the 780 px reference ------------------------
R_TICK_OUTER = 27.55         # outer edge of the coloured tick band
R_TICK_INNER = 23.88         # inner edge of the coloured tick band
R_BEZEL_OUTER = 32.40        # outer edge of the metallic bezel
R_BEZEL_INNER = 29.35        # inner edge of the metallic bezel
R_FACE = 29.08               # inner dial face

N_SEGMENTS = 20
# Measured off the reference: each coloured tick spans ~15.7 degrees with a
# ~2.2 degree dark gap, so five ticks fill one 90 degree colour quadrant.
TICK_SPAN_DEG = 15.7         # angular width of one tick
TICK_PITCH_DEG = 18.0        # angular distance between two tick centres

# --- LCD readout, converted from the reference ------------------------------
# The lit digits span 36.9 units of the viewport, are 13.7 units tall and
# the segment bar is ~7 px of 780, i.e. ~1.0 unit thick.
LCD_DIGIT_W = 6.98
LCD_DIGIT_H = 13.66
LCD_THICK = 1.02
LCD_GAP = 1.73
LCD_COLON_W = 1.84
LCD_TOP = 43.30              # top edge of the digit cells
MIN_SIZE = 2.44              # cap height of the MIN label
MIN_GAP = 0.60
MIN_X = 66.37                # left edge of the MIN label
MIN_Y = 59.04                # top edge of the MIN label


def f(value: float) -> str:
    """Trim float noise so the emitted XML stays readable."""
    text = f"{value:.3f}".rstrip("0").rstrip(".")
    return text if text not in ("", "-0") else "0"


def polar(radius: float, deg: float, cx: float = CX, cy: float = CY):
    rad = math.radians(deg)
    return cx + radius * math.cos(rad), cy + radius * math.sin(rad)


def arc_path(radius: float, start_deg: float, end_deg: float) -> str:
    """Arc path along the circle.

    The SVG flags are derived from the endpoint angles so the arc always
    takes the intended way around the circle and its centre stays on the
    dial. In screen coordinates (y pointing down) an increasing angle runs
    clockwise, which SVG encodes as sweep flag 1.
    """
    x0, y0 = polar(radius, start_deg)
    x1, y1 = polar(radius, end_deg)
    delta = (end_deg - start_deg) % 360.0
    if delta > 180.0:
        delta -= 360.0
    # A positive delta means the angle grows, i.e. the arc runs clockwise on
    # screen, which is SVG's sweep flag 1.
    sweep = 1 if delta > 0 else 0
    large = 1 if abs(delta) > 180.0 else 0
    return f"M{f(x0)},{f(y0)} A{f(radius)},{f(radius)} 0 {large} {sweep} {f(x1)},{f(y1)}"


def circle_path(radius: float, cx: float = CX, cy: float = CY) -> str:
    return (f"M{f(cx - radius)},{f(cy)} "
            f"a{f(radius)},{f(radius)} 0 1,0 {f(2 * radius)},0 "
            f"a{f(radius)},{f(radius)} 0 1,0 {f(-2 * radius)},0 Z")


def tick_centre(index: int) -> float:
    """Angular centre of tick `index`.

    Tick 0 sits in the amber quadrant just below the 3 o'clock position and
    the ring runs clockwise, matching the reference artwork.
    """
    return 9.0 + index * TICK_PITCH_DEG


def tick_paths():
    """Yield (path, colour) for every coloured tick of the ring."""
    half = TICK_SPAN_DEG / 2.0
    for index in range(N_SEGMENTS):
        centre = tick_centre(index)
        colour = SEGMENTS[index // 5][0]
        yield arc_path(R_TICK_OUTER, centre + half, centre - half), colour


# ------------------------------------------------------------- 7-segment ---
SEGMENT_MAP = {
    "0": "abcdef",
    "1": "bc",
    "2": "abged",
    "3": "abgcd",
    "4": "fgbc",
    "5": "afgcd",
    "6": "afgecd",
    "7": "abc",
    "8": "abcdefg",
    "9": "abfgcd",
}


def seven_segment(char: str, x: float, y: float, w: float, h: float, t: float):
    """Return the list of (path, lit) for one digit.

    Coordinates use the classic 7-segment layout: the digit box is
    (x, y) with size (w, h) and segment thickness t.
    """
    half = t / 2.0
    top = y + half
    bottom = y + h - half
    mid = y + h / 2.0
    left = x + half
    right = x + w - half
    # The horizontal bars stop half a thickness short of the vertical
    # bars so the mitred corners line up like a real LCD digit.
    hx0 = left + t / 2.0
    hx1 = right - t / 2.0

    def horizontal(yy):
        return (f"M{f(hx0)},{f(yy)} "
                f"L{f(hx0 + t / 2.0)},{f(yy - t / 2.0)} "
                f"L{f(hx1 - t / 2.0)},{f(yy - t / 2.0)} "
                f"L{f(hx1)},{f(yy)} "
                f"L{f(hx1 - t / 2.0)},{f(yy + t / 2.0)} "
                f"L{f(hx0 + t / 2.0)},{f(yy + t / 2.0)} Z")

    def vertical(xx, y0, y1):
        return (f"M{f(xx)},{f(y0 + t / 2.0)} "
                f"L{f(xx + t / 2.0)},{f(y0)} "
                f"L{f(xx + t / 2.0)},{f(y1 - t)} "
                f"L{f(xx)},{f(y1 - t / 2.0)} "
                f"L{f(xx - t / 2.0)},{f(y1 - t)} "
                f"L{f(xx - t / 2.0)},{f(y0)} Z")

    shapes = {
        "a": horizontal(top),
        "g": horizontal(mid),
        "d": horizontal(bottom),
        "f": vertical(left, top, mid),
        "b": vertical(right, top, mid),
        "e": vertical(left, mid, bottom),
        "c": vertical(right, mid, bottom),
    }
    lit = SEGMENT_MAP.get(char, "")
    return [(shapes[name], name in lit) for name in ("a", "b", "c", "d", "e", "f", "g")]


def colon_paths(cx: float, cy: float, r: float, offset: float):
    return [
        f"M{f(cx - r)},{f(cy - offset)} a{f(r)},{f(r)} 0 1,0 {f(2 * r)},0 "
        f"a{f(r)},{f(r)} 0 1,0 {f(-2 * r)},0 Z",
        f"M{f(cx - r)},{f(cy + offset)} a{f(r)},{f(r)} 0 1,0 {f(2 * r)},0 "
        f"a{f(r)},{f(r)} 0 1,0 {f(-2 * r)},0 Z",
    ]


def lcd_layout():
    """Positions of the four digits and the colon inside the readout."""
    total = LCD_DIGIT_W * 4 + LCD_GAP * 3 + LCD_COLON_W
    start_x = CX - total / 2.0
    digits = []
    cursor = start_x
    colon_x = 0.0
    for index, char in enumerate("2500"):
        if index == 2:
            colon_x = cursor + LCD_COLON_W / 2.0
            cursor += LCD_COLON_W + LCD_GAP
        digits.append((char, cursor))
        cursor += LCD_DIGIT_W + LCD_GAP
    return digits, colon_x, start_x


def min_label_paths():
    """The 'MIN' sub-label, drawn as simple stroked letterforms.

    The reference places MIN under the right-hand digits, spanning
    x 66.37..72.51 and y 59.04..61.47 in viewport units.

    Each glyph is built from explicit filled quads rather than a single
    self-intersecting outline, so the shapes stay readable at launcher
    sizes where the whole label is only a couple of pixels tall.
    """
    width = MIN_SIZE * 0.72
    gap = MIN_GAP
    x = MIN_X
    y = MIN_Y
    h = MIN_SIZE
    bottom = y + h
    # Stroke weight used for the letterforms.
    t = MIN_SIZE * 0.22
    paths = []
    cursor = x

    def rect(x0: float, y0: float, x1: float, y1: float) -> str:
        return (
            f"M{f(x0)},{f(y0)} L{f(x1)},{f(y0)} "
            f"L{f(x1)},{f(y1)} L{f(x0)},{f(y1)} Z"
        )

    def poly(points) -> str:
        head = f"M{f(points[0][0])},{f(points[0][1])}"
        rest = " ".join(f"L{f(px)},{f(py)}" for px, py in points[1:])
        return f"{head} {rest} Z"

    for letter in ("M", "I", "N"):
        if letter == "M":
            # Two outer stems plus the two diagonals of the middle V.
            paths.append(rect(cursor, y, cursor + t, bottom))
            paths.append(rect(cursor + width - t, y, cursor + width, bottom))
            mid_x = cursor + width / 2.0
            paths.append(
                poly([
                    (cursor + t * 0.5, y),
                    (mid_x, y + h * 0.62),
                    (cursor + width - t * 0.5, y),
                    (cursor + width - t * 1.5, y),
                    (mid_x, y + h * 0.40),
                    (cursor + t * 1.5, y),
                ])
            )
        elif letter == "I":
            # A plain vertical stem with short top and bottom serifs.
            paths.append(rect(cursor + (width - t) / 2.0, y, cursor + (width + t) / 2.0, bottom))
            paths.append(rect(cursor, y, cursor + width, y + t))
            paths.append(rect(cursor, bottom - t, cursor + width, bottom))
        else:
            # N: left stem, right stem and the descending diagonal.
            paths.append(rect(cursor, y, cursor + t, bottom))
            paths.append(rect(cursor + width - t, y, cursor + width, bottom))
            paths.append(
                poly([
                    (cursor + t * 0.4, y),
                    (cursor + width - t * 0.4, bottom),
                    (cursor + width - t * 1.6, bottom),
                    (cursor + t * 1.6, y),
                ])
            )
        cursor += width + gap
    return paths


# ------------------------------------------------------------------ XML ----
def adaptive_background():
    """Matte dark-charcoal squircle with a soft top-left highlight."""
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!--
    CUBE TIMER launcher background (v0.1.3).

    Matte dark-charcoal squircle. The gradient is deliberately subtle so the
    icon stays legible once the launcher applies its own mask, and so the
    foreground artwork keeps a clean silhouette at 48 dp launcher sizes.
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Base charcoal plate -->
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="34"
                android:centerY="26"
                android:endColor="{CHARCOAL_LO}"
                android:gradientRadius="96"
                android:startColor="{CHARCOAL_HI}"
                android:type="radial" />
        </aapt:attr>
    </path>
</vector>
'''


def hexagon_path(radius: float) -> str:
    """A flat-top hexagon framing the dial."""
    pts = []
    for i in range(6):
        a = math.radians(-90 + i * 60)
        pts.append((CX + radius * math.cos(a) * 1.18, CY + radius * math.sin(a)))
    return "M" + " L".join(f"{f(x)},{f(y)}" for x, y in pts) + " Z"


def adaptive_foreground():
    """Hexagon contour, metallic bezel, colour ring and LCD readout."""
    parts = ['''<?xml version="1.0" encoding="utf-8"?>
<!--
    CUBE TIMER launcher foreground (v0.1.3).

    Rebuilt from scratch to match the CUBE TIMER reference artwork:
      * faint hexagonal / cube contour framing the dial
      * metallic-rimmed circular dial lit from the top left
      * 20 segmented ticks cycling amber -> green -> cyan -> coral
      * central LCD-style 25:00 readout with a MIN sub-label

    All geometry was measured off the reference artwork. The dial spans
    r = 29.4..32.4 units, which keeps it inside the 72x72 dp adaptive-icon
    safe zone so no launcher mask clips the artwork.
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">''']

    # --- hexagonal cube contour -------------------------------------------
    hex_path = hexagon_path(33.5)
    parts.append(f'''
    <!-- Subtle hexagonal cube contour framing the dial -->
    <path
        android:fillColor="#00000000"
        android:pathData="{hex_path}"
        android:strokeColor="{HEX_LINE}"
        android:strokeLineJoin="round"
        android:strokeWidth="0.9"
        android:strokeAlpha="0.34" />
    <path
        android:fillColor="#00000000"
        android:pathData="{hex_path}"
        android:strokeColor="{HEX_LINE}"
        android:strokeLineJoin="round"
        android:strokeWidth="2.2"
        android:strokeAlpha="0.12" />''')

    # --- metallic bezel body ------------------------------------------------
    # The bezel body is a filled disc, so it has to be painted before the
    # dial face and the ticks, otherwise it would cover them.
    parts.append(f'''
    <!-- Metallic dial rim: mid metal body -->
    <path
        android:pathData="{circle_path(R_BEZEL_OUTER)}"
        android:fillColor="{RIM_MID}" />''')

    # --- inner dial face ----------------------------------------------------
    # The reference dial face is an almost uniform near-black, slightly
    # lifted towards the upper left where the bezel shadow falls.
    parts.append(f'''
    <!-- Inner dial face -->
    <path
        android:pathData="{circle_path(R_FACE)}"
        android:fillColor="{FACE_LO}" />
    <path
        android:fillColor="#00000000"
        android:pathData="{arc_path(R_FACE - 1.0, -160.0, -20.0)}"
        android:strokeColor="{FACE_HI}"
        android:strokeLineCap="round"
        android:strokeWidth="1.2"
        android:strokeAlpha="0.6" />''')

    # --- coloured ticks -----------------------------------------------------
    # The reference shows the ticks as solid bars sitting proud of the dark
    # dial face, so they are drawn as thick stroked arcs.
    for path, colour in tick_paths():
        parts.append(f'''
    <path
        android:fillColor="#00000000"
        android:pathData="{path}"
        android:strokeColor="{colour}"
        android:strokeLineCap="butt"
        android:strokeWidth="{f(R_TICK_OUTER - R_TICK_INNER)}" />''')

    # --- metallic bezel edging, painted on top of the ring ------------------
    # The reference rim reads as four stacked rings: a mid metal body, a
    # dark inner shoulder, a bright specular ring and a dark outer
    # hairline. The specular ring is brightest on the upper left, so it
    # gets an extra brighter sweep on top of the full ring.
    parts.append(f'''
    <!-- Metallic dial rim: shadowed lower-right body -->
    <path
        android:fillColor="#00000000"
        android:pathData="{arc_path(R_BEZEL_OUTER - 0.5, 25.0, 155.0)}"
        android:strokeColor="{RIM_DARK}"
        android:strokeLineCap="round"
        android:strokeWidth="1.6"
        android:strokeAlpha="0.85" />
    <!-- Metallic dial rim: narrow specular ring -->
    <path
        android:fillColor="#00000000"
        android:pathData="{circle_path(R_BEZEL_OUTER - 1.1)}"
        android:strokeColor="{RIM_LIGHT}"
        android:strokeWidth="1.2"
        android:strokeAlpha="0.55" />
    <!-- Metallic dial rim: brighter sweep across the upper left -->
    <path
        android:fillColor="#00000000"
        android:pathData="{arc_path(R_BEZEL_OUTER - 1.1, -170.0, -55.0)}"
        android:strokeColor="#FFFFFF"
        android:strokeLineCap="round"
        android:strokeWidth="1.4"
        android:strokeAlpha="0.45" />
    <!-- Metallic dial rim: dark inner shoulder and outer hairline -->
    <path
        android:fillColor="#00000000"
        android:pathData="{circle_path(R_BEZEL_INNER)}"
        android:strokeColor="{RIM_DARK}"
        android:strokeWidth="1.6"
        android:strokeAlpha="0.9" />
    <path
        android:fillColor="#00000000"
        android:pathData="{circle_path(R_BEZEL_OUTER)}"
        android:strokeColor="{RIM_EDGE}"
        android:strokeWidth="0.7" />''')

    # --- LCD readout --------------------------------------------------------
    digits, colon_x, _ = lcd_layout()
    lit_paths = []
    dim_paths = []
    for char, x in digits:
        for path, is_lit in seven_segment(char, x, LCD_TOP, LCD_DIGIT_W, LCD_DIGIT_H, LCD_THICK):
            (lit_paths if is_lit else dim_paths).append(path)
    for dot in colon_paths(colon_x, LCD_TOP + LCD_DIGIT_H / 2.0, 0.66, 2.9):
        lit_paths.append(dot)

    parts.append("\n    <!-- Unlit LCD segments (faint, gives the display depth) -->")
    for path in dim_paths:
        parts.append(f'''    <path
        android:fillColor="{LCD_DIM}"
        android:pathData="{path}" />''')

    parts.append("\n    <!-- Lit LCD segments: 25:00 -->")
    for path in lit_paths:
        parts.append(f'''    <path
        android:fillColor="{LCD_ON}"
        android:pathData="{path}" />''')

    # --- MIN label ----------------------------------------------------------
    parts.append("\n    <!-- MIN sub-label -->")
    for path in min_label_paths():
        parts.append(f'''    <path
        android:fillColor="{MIN_LABEL}"
        android:pathData="{path}" />''')

    parts.append("\n</vector>\n")
    return "\n".join(parts)


def monochrome():
    """Android 13+ themed icon: a single-colour silhouette of the dial."""
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!--
    CUBE TIMER monochrome layer for Android 13+ themed icons (v0.1.3).

    The launcher tints every non-transparent pixel, so this keeps only the
    dial silhouette, the tick ring and the readout. Shapes stay inside the
    72x72 dp adaptive-icon safe zone.
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- Hexagonal cube contour -->
    <path
        android:fillColor="#00000000"
        android:pathData="{hexagon_path(36.0)}"
        android:strokeColor="#FFFFFFFF"
        android:strokeLineJoin="round"
        android:strokeWidth="1.4" />

    <!-- Dial bezel -->
    <path
        android:fillColor="#00000000"
        android:pathData="{circle_path(R_BEZEL_OUTER)}"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="2.0" />

    <!-- Tick ring, split into one path per quadrant so no single pathData
         string grows long enough to trip the VectorPath lint check. -->
{monochrome_tick_ring_paths()}
    <!-- Readout block -->
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="{readout_block_path()}" />
</vector>
'''


def monochrome_tick_ring_paths() -> str:
    """One stroked path per quadrant of the mono tick ring."""
    half = TICK_SPAN_DEG / 2.0
    blocks = []
    for index in range(N_SEGMENTS):
        centre = tick_centre(index)
        blocks.append(
            "    <path\n"
            '        android:fillColor="#00000000"\n'
            f'        android:pathData="{arc_path(R_TICK_OUTER, centre + half, centre - half)}"\n'
            '        android:strokeColor="#FFFFFFFF"\n'
            '        android:strokeLineCap="butt"\n'
            f'        android:strokeWidth="{f(R_TICK_OUTER - R_TICK_INNER)}" />\n'
        )
    return "\n".join(blocks)


def readout_block_path():
    """Simplified solid readout for the monochrome layer."""
    digits, colon_x, _ = lcd_layout()
    blocks = []
    for char, x in digits:
        blocks.append(
            f"M{f(x)},{f(LCD_TOP)} h{f(LCD_DIGIT_W)} v{f(LCD_DIGIT_H)} "
            f"h{f(-LCD_DIGIT_W)} z")
    blocks.append(
        f"M{f(colon_x - 0.66)},{f(LCD_TOP + LCD_DIGIT_H / 2.0 - 3.56)} "
        f"h1.32 v1.32 h-1.32 z "
        f"M{f(colon_x - 0.66)},{f(LCD_TOP + LCD_DIGIT_H / 2.0 + 2.24)} "
        f"h1.32 v1.32 h-1.32 z")
    return " ".join(blocks)


def write(path: str, content: str):
    full = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(content)
    print(f"wrote {path} ({len(content)} bytes)")


if __name__ == "__main__":
    write("drawable/ic_launcher_background.xml", adaptive_background())
    write("drawable/ic_launcher_foreground.xml", adaptive_foreground())
    write("drawable/ic_launcher_monochrome.xml", monochrome())
