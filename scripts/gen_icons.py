#!/usr/bin/env python3
"""Render the ScanNova Fastlane icons with Pillow.

The layout mirrors the foreground VectorDrawable. Android launcher and splash
icons use the XML resources directly.

Usage: python scripts/gen_icons.py
"""

from pathlib import Path
from xml.etree import ElementTree

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
STORE = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images"
COLORS = ROOT / "app" / "src" / "main" / "res" / "values" / "colors.xml"
SIZE = 512
SUPERSAMPLE = 4
VISIBLE_VIEWPORT = 72
OFFSET = (108 - VISIBLE_VIEWPORT) / 2
SCALE = SIZE * SUPERSAMPLE / VISIBLE_VIEWPORT


def stroke(draw, points, width, color):
    pixels = [((x - OFFSET) * SCALE, (y - OFFSET) * SCALE) for x, y in points]
    radius = width * SCALE / 2
    draw.line(pixels, fill=color, width=round(2 * radius), joint="curve")
    for x, y in (pixels[0], pixels[-1]):
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)


def main():
    colors = {color.attrib["name"]: color.text for color in ElementTree.parse(COLORS).iter("color")}
    canvas = Image.new("RGB", (SIZE * SUPERSAMPLE,) * 2, colors["scanova_primary"])
    draw = ImageDraw.Draw(canvas)

    corner = [(41, 31), (35, 31), (33, 31.5), (31.5, 33), (31, 35), (31, 41)]
    for mirror_x, mirror_y in ((False, False), (True, False), (False, True), (True, True)):
        points = [(108 - x if mirror_x else x, 108 - y if mirror_y else y) for x, y in corner]
        stroke(draw, points, 3.5, "white")

    stroke(draw, [(43, 54), (43, 40), (44, 38), (46, 37), (58, 37), (65, 44), (65, 54)], 3, "white")
    stroke(draw, [(43, 62), (43, 68), (44, 70), (46, 71), (62, 71), (64, 70), (65, 68), (65, 62)], 3, "white")
    stroke(draw, [(58, 38), (58, 45), (64, 45)], 3, "white")
    stroke(draw, [(38, 58), (70, 58)], 3.5, colors["scanova_secondary"])

    icon = canvas.resize((SIZE, SIZE), Image.Resampling.LANCZOS)
    icon.save(STORE / "icon.png")
    icon.save(STORE / "icon.webp", quality=90, method=6)


if __name__ == "__main__":
    main()
