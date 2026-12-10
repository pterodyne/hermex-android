"""Generate Android icons from NousResearch/hermes-agent apps/desktop/public/nous-girl.png.

Usage: python tools/generate_hermes_icons.py /path/to/nous-girl.png (requires Pillow).
"""
import argparse
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageOps

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('artwork', type=Path)
source = Image.open(parser.parse_args().artwork).convert('RGBA')
res = Path(__file__).resolve().parents[1] / 'app/src/main/res'
mask = ImageChops.multiply(ImageOps.invert(ImageOps.grayscale(source)), source.getchannel('A'))
mask = mask.crop(mask.getbbox())


def mark(size, color, scale):
    layer = Image.new('RGBA', (size, size))
    fitted = ImageOps.contain(mask, (round(size * scale),) * 2, Image.Resampling.LANCZOS)
    layer.paste(color, ((size - fitted.width) // 2, (size - fitted.height) // 2), fitted)
    return layer


# Paste an opaque swatch through the mask into an alpha channel, keeping RGB solid
# so antialiased edges don't acquire a dark halo when Android composites them.
def glyph(size, color, scale):
    alpha = mark(size, (255, 255, 255, 255), scale).getchannel('A')
    layer = Image.new('RGBA', (size, size), color)
    layer.putalpha(alpha)
    return layer


nodpi = res / 'drawable-nodpi'
for suffix, color in {'': '#171318', '_dark': '#f5e9ca', '_disco': '#fd89d4', '_monochrome': '#ffffff'}.items():
    name = 'ic_launcher_monochrome' if suffix == '_monochrome' else 'ic_launcher_foreground' + suffix
    glyph(432, color, .56).save(nodpi / (name + '.png'))
glyph(192, '#000000', .96).save(nodpi / 'hermes_lady.png')

for density, size in {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}.items():
    for style, (bg, fg) in {'light': ('#f3f3f3', '#171318'), 'dark': ('#040405', '#f5e9ca'), 'disco': ('#000000', '#fd89d4')}.items():
        for round_icon in (False, True):
            working_size = size * 3
            canvas = Image.new('RGBA', (working_size, working_size))
            draw = ImageDraw.Draw(canvas)
            bounds = (0, 0, working_size - 1, working_size - 1)
            if round_icon:
                draw.ellipse(bounds, fill=bg)
            else:
                draw.rounded_rectangle(bounds, radius=working_size // 6, fill=bg)
            canvas.alpha_composite(glyph(working_size, fg, .74))
            suffix = '_round' if round_icon else ''
            canvas.resize((size, size), Image.Resampling.LANCZOS).save(res / f'mipmap-{density}/ic_launcher_{style}{suffix}.png')
