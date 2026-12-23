#!/usr/bin/env python3
"""Draw assets/icon.png: the voice lines on a card. Needs Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw

S = 1024  # Drawn four times too large, then scaled down for smooth edges.
icon = Image.new('RGBA', (S, S), (0, 0, 0, 0))
draw = ImageDraw.Draw(icon)
draw.rounded_rectangle((0, 0, S - 1, S - 1), radius=216, fill='#1A2133')
heights, wide, gap = (180, 380, 600, 440, 640, 340, 200), 64, 44
left = (S - len(heights) * wide - (len(heights) - 1) * gap) / 2
start, end = (0x4F, 0xC3, 0xF7), (0xC3, 0xB4, 0xFF)
for i, tall in enumerate(heights):
    t = i / (len(heights) - 1)
    colour = tuple(round(a + (b - a) * t) for a, b in zip(start, end))
    x = left + i * (wide + gap)
    draw.rounded_rectangle((x, (S - tall) / 2, x + wide, (S + tall) / 2), radius=wide / 2, fill=colour)
icon.resize((256, 256), Image.LANCZOS).save(Path(__file__).resolve().parents[1] / 'assets/icon.png', optimize=True)
