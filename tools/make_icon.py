#!/usr/bin/env python3
"""Draw assets/icon.png, and with a font file also assets/voice-skin.png and docs/logo.png. Needs Pillow:
python3 tools/make_icon.py path/to/Montserrat-VariableFont.ttf"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
S = 1024  # Drawn four times too large, then scaled down for smooth edges.
BACK, CREAM = '#1A2133', '#F5F0E6'
START, END = (0x4F, 0xC3, 0xF7), (0xC3, 0xB4, 0xFF)


def lines(draw, middle, centre, heights, wide, gap):
    left = middle - (len(heights) * wide + (len(heights) - 1) * gap) / 2
    for i, tall in enumerate(heights):
        t = i / (len(heights) - 1)
        colour = tuple(round(a + (b - a) * t) for a, b in zip(START, END))
        x = left + i * (wide + gap)
        draw.rounded_rectangle((x, centre - tall / 2, x + wide, centre + tall / 2), radius=wide / 2, fill=colour)


def icon():
    """The voice lines on a card."""
    image = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((0, 0, S - 1, S - 1), radius=216, fill=BACK)
    lines(draw, S / 2, S / 2, (180, 380, 600, 440, 640, 340, 200), 64, 44)
    return image


def face(font, size, weight):
    made = ImageFont.truetype(font, size)
    made.set_variation_by_axes([weight])
    return made


def logo(picture, name, line, font):
    """The icon beside the name, on its own background so it reads in light and dark pages."""
    wide, tall, pad = 2560, 640, 112
    image = Image.new('RGBA', (wide, tall), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((0, 0, wide - 1, tall - 1), radius=96, fill=BACK)
    size = tall - 2 * pad + 60
    image.alpha_composite(picture.resize((size, size), Image.LANCZOS), (pad - 30, (tall - size) // 2))
    x = pad + size + 30
    draw.text((x, 322), name, font=face(font, 168, 700), fill=CREAM, anchor='ls')
    draw.text((x + 6, 454), line, font=face(font, 72, 500), fill='#AAB4CC', anchor='ls')
    return image.resize((wide // 2, tall // 2), Image.LANCZOS)


def thumbnail(font):
    """For Kiosk Satellite's skin picker: the lines over a short answer, as the plugin shows them."""
    wide, tall = 1280, 800
    image = Image.new('RGB', (wide, tall), '#0B111D')
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((120, 140, wide - 120, tall - 140), radius=72, fill=BACK, outline='#5E6476', width=4)
    lines(draw, wide / 2, 310, (28, 36, 60, 110, 150, 120, 165, 130, 175, 140, 100, 56, 36, 28), 24, 26)
    draw.text((wide / 2, 530), '7:42 PM', font=face(font, 150, 600), fill=CREAM, anchor='mm')
    return image.resize((wide // 2, tall // 2), Image.LANCZOS)


drawn = icon()
drawn.resize((256, 256), Image.LANCZOS).save(ROOT / 'assets/icon.png', optimize=True)
if len(sys.argv) > 1:
    logo(drawn, 'Voice Bar', 'See your assistant from across the room', sys.argv[1]).save(ROOT / 'docs/logo.png', optimize=True)
    thumbnail(sys.argv[1]).save(ROOT / 'assets/voice-skin.png', optimize=True)
