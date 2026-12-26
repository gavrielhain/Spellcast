#!/usr/bin/env python3
"""Contact sheets of the backgrounds: python3 tools/bg_sheet.py OUT.jpg COLUMNS WIDTH FILE[:LABEL]..."""
import sys
from PIL import Image, ImageDraw, ImageFont
out, cols, tw = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
items = [(a.split(':') + [''])[:2] for a in sys.argv[4:]]
font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', max(12, tw // 16))
cells = []
for f, label in items:
    im = Image.open(f).convert('RGB')
    cells.append((im.resize((tw, im.height * tw // im.width), Image.LANCZOS), label))
pad, cap = 6, (tw // 11 if any(l for _, l in cells) else 0)
ch = max(c.height for c, _ in cells) + cap + pad
rows = (len(cells) + cols - 1) // cols
sheet = Image.new('RGB', (cols * (tw + pad) + pad, rows * ch + pad), (12, 8, 24))
d = ImageDraw.Draw(sheet)
for i, (im, label) in enumerate(cells):
    x, y = pad + (i % cols) * (tw + pad), pad + (i // cols) * ch
    if label: d.text((x + 4, y + 2), label, font=font, fill=(255, 214, 120))
    sheet.paste(im, (x, y + cap))
sheet.save(out, quality=88)
