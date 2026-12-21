"""Generates original abstract images (geometric patterns in a Tunisian palette) so the demo has covers and avatars
without using anybody's photographs or book jackets."""
import io, math, random
from PIL import Image, ImageDraw, ImageFont

PALETTE = [  # (background, accent, light)
    ("#1F4E79", "#E8A33D", "#F5EFE6"),   # Sidi Bou Saïd blue / ochre / cream
    ("#B5532F", "#F5EFE6", "#E8A33D"),   # terracotta
    ("#2F5D50", "#E8C27B", "#F5EFE6"),   # olive green
    ("#3B3A36", "#C9704B", "#F5EFE6"),   # charcoal
    ("#7A3E2C", "#E8A33D", "#F1DFC8"),   # clay
    ("#244B6B", "#F5EFE6", "#6FA3C7"),   # sea
    ("#8C6A2F", "#F5EFE6", "#2F5D50"),   # dates
]
FONT = "C:/Windows/Fonts/georgia.ttf"


def _jpeg(img: Image.Image, quality=82) -> bytes:
    buf = io.BytesIO()
    img.convert("RGB").save(buf, "JPEG", quality=quality, optimize=True)
    return buf.getvalue()


def _star(d, cx, cy, r, color, points=8, inner=0.55):
    pts = []
    for i in range(points * 2):
        ang = math.pi * i / points - math.pi / 2
        rad = r if i % 2 == 0 else r * inner
        pts.append((cx + rad * math.cos(ang), cy + rad * math.sin(ang)))
    d.polygon(pts, fill=color)


def pattern(seed: int, size=(1200, 630)) -> bytes:
    """A tiled geometric pattern (eight-pointed stars, diamonds, arcs), different for each seed."""
    rng = random.Random(seed)
    bg, accent, light = rng.choice(PALETTE)
    w, h = size
    img = Image.new("RGB", size, bg)
    d = ImageDraw.Draw(img)
    cell = rng.choice([90, 110, 130, 150])
    shape = rng.choice(["star", "diamond", "arc", "dots"])
    for gy in range(-1, h // cell + 2):
        for gx in range(-1, w // cell + 2):
            cx = gx * cell + (cell // 2 if gy % 2 else 0)
            cy = gy * cell
            c = accent if (gx + gy) % 2 == 0 else light
            if shape == "star":
                _star(d, cx, cy, cell * 0.42, c)
            elif shape == "diamond":
                r = cell * 0.4
                d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=c)
            elif shape == "arc":
                d.pieslice((cx - cell // 2, cy - cell // 2, cx + cell // 2, cy + cell // 2), 180, 360, fill=c)
            else:
                d.ellipse((cx - cell // 5, cy - cell // 5, cx + cell // 5, cy + cell // 5), fill=c)
    # soft vignette band so text areas stay readable
    band = Image.new("RGBA", size, (0, 0, 0, 0))
    bd = ImageDraw.Draw(band)
    for i in range(h // 2):
        bd.rectangle((0, h - i, w, h - i), fill=(0, 0, 0, int(110 * (1 - i / (h / 2)))))
    img = Image.alpha_composite(img.convert("RGBA"), band)
    return _jpeg(img)


def avatar(seed: int, initials: str, size=512) -> bytes:
    rng = random.Random(seed)
    bg, accent, light = rng.choice(PALETTE)
    img = Image.new("RGB", (size, size), bg)
    d = ImageDraw.Draw(img)
    _star(d, size * 0.5, size * 0.5, size * 0.46, accent, points=rng.choice([6, 8, 10]), inner=0.7)
    if initials:
        font = ImageFont.truetype(FONT, int(size * 0.34))
        box = d.textbbox((0, 0), initials, font=font)
        d.text(((size - (box[2] - box[0])) / 2 - box[0], (size - (box[3] - box[1])) / 2 - box[1]), initials,
               font=font, fill=bg)
    return _jpeg(img, 85)


def book_cover(seed: int, title: str, author: str, size=(400, 600)) -> bytes:
    rng = random.Random(seed)
    bg, accent, light = rng.choice(PALETTE)
    w, h = size
    img = Image.new("RGB", size, bg)
    d = ImageDraw.Draw(img)
    cx, cy = w // 2, int(h * 0.3)
    _star(d, cx, cy, w * 0.28, accent, points=rng.choice([6, 8, 12]), inner=0.62)
    _star(d, cx, cy, w * 0.12, bg, points=8, inner=0.6)
    d.rectangle((24, 24, w - 24, h - 24), outline=light, width=3)
    tfont = ImageFont.truetype(FONT, 34)
    afont = ImageFont.truetype(FONT, 22)

    def wrap(text, font, max_w):
        lines, line = [], ""
        for word in text.split():
            test = f"{line} {word}".strip()
            if d.textlength(test, font=font) <= max_w:
                line = test
            else:
                lines.append(line)
                line = word
        return lines + [line] if line else lines

    y = int(h * 0.55)
    for line in wrap(title, tfont, w - 80)[:4]:
        d.text(((w - d.textlength(line, font=tfont)) / 2, y), line, font=tfont, fill=light)
        y += 42
    y = int(h * 0.88) - 10
    for line in wrap(author, afont, w - 80)[:2]:
        d.text(((w - d.textlength(line, font=afont)) / 2, y), line, font=afont, fill=accent)
        y += 28
    return _jpeg(img, 85)
