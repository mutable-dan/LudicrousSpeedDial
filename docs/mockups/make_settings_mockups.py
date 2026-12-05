import sys
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1]
W, H = 1080, 2400
D = 2.625  # px per dp
F = "/usr/share/fonts/truetype/noto/"
BG = (0x1B, 0x22, 0x28)
PILL = (0x17, 0x3B, 0x47)
CARD = (0x26, 0x31, 0x3A)
ACCENT = (0x29, 0xB6, 0xF6)
WHITE = (255, 255, 255)
GRAY = (0x9E, 0xA7, 0xAE)
DIV = (0x33, 0x40, 0x4A)
TONAL = (0x2F, 0x4A, 0x58)


def dp(v):
    return int(round(v * D))


def font(sp, bold=False):
    return ImageFont.truetype(F + ("NotoSans-Bold.ttf" if bold else "NotoSans-Regular.ttf"), dp(sp))


def new():
    im = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(im)
    d.text((48, 38), "9:41", font=font(16), fill=WHITE, anchor="lm")
    for i, h in enumerate([10, 18, 26, 34]):
        d.rectangle((895 + i * 18, 52 - h, 907 + i * 18, 52), fill=WHITE)
    d.rounded_rectangle((968, 22, 1026, 52), 8, outline=WHITE, width=4)
    d.rounded_rectangle((975, 29, 1012, 45), 3, fill=WHITE)
    d.rectangle((1028, 31, 1033, 43), fill=WHITE)
    d.rounded_rectangle((378, 2364, 702, 2376), 6, fill=(0xC8, 0xCC, 0xD0))
    return im, d


def back_arrow(d, cx, cy, c=WHITE):
    s = dp(9)
    d.line((cx - s, cy, cx + s, cy), fill=c, width=dp(2.4))
    d.line((cx - s, cy, cx - s + dp(7), cy - dp(7)), fill=c, width=dp(2.4))
    d.line((cx - s, cy, cx - s + dp(7), cy + dp(7)), fill=c, width=dp(2.4))


def top_bar(d, title):
    """Same rounded pill as the main screen, with a back arrow and a title."""
    top = 96
    d.rounded_rectangle((36, top, W - 36, top + dp(64)), dp(32), fill=PILL)
    cy = top + dp(32)
    back_arrow(d, 36 + dp(32), cy)
    d.text((36 + dp(64), cy), title, font=font(24, True), fill=WHITE, anchor="lm")
    return top + dp(64) + dp(16)


def chevron(d, x, y):
    d.line((x, y - dp(7), x + dp(7), y), fill=GRAY, width=dp(2.2))
    d.line((x + dp(7), y, x, y + dp(7)), fill=GRAY, width=dp(2.2))


def icon_box(d, x, y, color, kind):
    s = dp(44)
    d.rounded_rectangle((x, y, x + s, y + s), dp(12), fill=color)
    cx, cy = x + s // 2, y + s // 2
    if kind == "display":  # phone outline with a 2x2 grid of dots
        d.rounded_rectangle((cx - dp(10), cy - dp(15), cx + dp(10), cy + dp(15)), dp(3), outline=WHITE, width=dp(2.4))
        for ox in (-4.5, 4.5):
            for oy in (-5.5, 3.5):
                r = dp(3)
                px, py = cx + dp(ox), cy + dp(oy)
                d.ellipse((px - r, py - r, px + r, py + r), fill=WHITE)
    elif kind == "lock":
        d.rounded_rectangle((cx - dp(11), cy - dp(2), cx + dp(11), cy + dp(14)), dp(3), fill=WHITE)
        d.arc((cx - dp(7.5), cy - dp(15), cx + dp(7.5), cy + dp(2)), 180, 360, fill=WHITE, width=dp(3))
        d.line((cx - dp(7.5) + dp(1.4), cy - dp(6.5), cx - dp(7.5) + dp(1.4), cy - dp(1)), fill=WHITE, width=dp(3))
        d.line((cx + dp(7.5) - dp(1.4), cy - dp(6.5), cx + dp(7.5) - dp(1.4), cy - dp(1)), fill=WHITE, width=dp(3))
        d.ellipse((cx - dp(2.5), cy + dp(3), cx + dp(2.5), cy + dp(8)), fill=color)
    elif kind == "info":
        d.ellipse((cx - dp(14), cy - dp(14), cx + dp(14), cy + dp(14)), outline=WHITE, width=dp(2.6))
        d.text((cx, cy + dp(1)), "i", font=font(19, True), fill=WHITE, anchor="mm")


def section_label(d, y, text):
    d.text((36 + dp(20), y), text, font=font(16, True), fill=ACCENT, anchor="lm")
    return y + dp(22)


def card(d, y, h):
    d.rounded_rectangle((36, y, W - 36, y + h), dp(24), fill=CARD)


def stepper(d, y, label, value, can_dec=True, can_inc=True):
    left = 36 + dp(20)
    right = W - 36 - dp(20)
    d.text((left, y), label, font=font(20), fill=WHITE, anchor="lm")
    b = dp(24)
    pc = right - b
    vc = pc - b - dp(32)
    mc = vc - dp(32) - b
    for c, sym, on in ((mc, "−", can_dec), (pc, "+", can_inc)):
        d.ellipse((c - b, y - b, c + b, y + b), fill=TONAL if on else (0x2A, 0x33, 0x3B))
        fg = WHITE if on else (0x5A, 0x66, 0x70)
        if sym == "+":
            d.text((c, y - dp(1)), sym, font=font(26), fill=fg, anchor="mm")
        else:
            d.line((c - dp(7), y, c + dp(7), y), fill=fg, width=dp(2.2))
    d.text((vc, y), value, font=font(22, True), fill=WHITE, anchor="mm")


def switch(d, x, y, on=True):
    w, h = dp(52), dp(32)
    d.rounded_rectangle((x - w, y - h // 2, x, y + h // 2), h // 2, fill=ACCENT if on else (0x44, 0x50, 0x5A))
    r = dp(12)
    kx = x - h // 2 if on else x - w + h // 2
    d.ellipse((kx - r, y - r, kx + r, y + r), fill=(0x00, 0x33, 0x4A) if on else GRAY)


def wrap(d, text, f, width):
    lines, line = [], ""
    for w in text.split():
        t = (line + " " + w).strip()
        if d.textlength(t, font=f) <= width:
            line = t
        else:
            lines.append(line)
            line = w
    lines.append(line)
    return lines


# --- 1. Settings list -------------------------------------------------------------------
im, d = new()
y = top_bar(d, "Settings")
y += dp(8)
rows = [
    ("Display", "Tiles per row, name size, calling", (0x1E, 0x88, 0xE5), "display"),
    ("Privacy and security", "No data collected, permissions", (0x2E, 0x9D, 0x4F), "lock"),
    ("About", "Version, build, GitHub", (0xF0, 0x8C, 0x1A), "info"),
]
rh = dp(80)
card(d, y, rh * len(rows))
for i, (t, sub, c, k) in enumerate(rows):
    ry = y + i * rh
    icon_box(d, 36 + dp(18), ry + (rh - dp(44)) // 2, c, k)
    tx = 36 + dp(18) + dp(44) + dp(18)
    d.text((tx, ry + dp(28)), t, font=font(21), fill=WHITE, anchor="lm")
    d.text((tx, ry + dp(54)), sub, font=font(15), fill=GRAY, anchor="lm")
    chevron(d, W - 36 - dp(30), ry + rh // 2)
    if i < len(rows) - 1:
        d.line((tx, ry + rh, W - 36, ry + rh), fill=DIV, width=2)
im.save(OUT + "/mockup-settings-1-list.png")

# --- 2. Display ------------------------------------------------------------------------
im, d = new()
y = top_bar(d, "Display")
y = section_label(d, y + dp(10), "Tiles")
card(d, y, dp(150))
stepper(d, y + dp(42), "Tiles per row", "3")
d.line((36 + dp(20), y + dp(75), W - 36 - dp(20), y + dp(75)), fill=DIV, width=2)
stepper(d, y + dp(108), "Name text size", "70%", can_dec=False)
y += dp(150) + dp(8)
d.text((36 + dp(20), y + dp(10)), "70% to 150%. Only the names under the tiles change.",
       font=font(14), fill=GRAY, anchor="lm")
y = section_label(d, y + dp(44), "Calling")
card(d, y, dp(84))
d.text((36 + dp(20), y + dp(30)), "Ask before calling", font=font(20), fill=WHITE, anchor="lm")
d.text((36 + dp(20), y + dp(57)), "Shows big YES / NO buttons", font=font(14), fill=GRAY, anchor="lm")
switch(d, W - 36 - dp(20), y + dp(42), True)
y = section_label(d, y + dp(84) + dp(26), "Favorites")
card(d, y, dp(84))
by = y + dp(42)
d.rounded_rectangle((36 + dp(20), by - dp(24), W - 36 - dp(20), by + dp(24)), dp(24), outline=GRAY, width=3)
d.text((W // 2, by), "Choose favorites in Contacts", font=font(18), fill=ACCENT, anchor="mm")
im.save(OUT + "/mockup-settings-2-display.png")

# --- 3. Privacy and security -------------------------------------------------------------
im, d = new()
y = top_bar(d, "Privacy and security")
y += dp(6)
pad = 36 + dp(20)
tw = W - 36 - dp(20) - pad
items = [
    ("Collects no data", "Nothing you do in the app is recorded or sent anywhere."),
    ("No internet access", "The app doesn't have the internet permission, so it can't send anything off the phone."),
    ("No ads, analytics or tracking", "There are no ad, analytics or tracking libraries in the app."),
    ("Contacts stay on your phone", "Your starred contacts are read only to show the tiles."),
]
fb, fs = font(19, True), font(16)
blocks = []
for t, s in items:
    lines = wrap(d, s, fs, tw - dp(36))
    blocks.append((t, lines, dp(26) + len(lines) * dp(22) + dp(18)))
ch = sum(b[2] for b in blocks) + dp(12)
card(d, y, ch)
yy = y + dp(16)
for i, (t, lines, h) in enumerate(blocks):
    d.ellipse((pad, yy + dp(4), pad + dp(20), yy + dp(24)), fill=(0x2E, 0x9D, 0x4F))
    d.line((pad + dp(5), yy + dp(14), pad + dp(9), yy + dp(18)), fill=WHITE, width=dp(2.4))
    d.line((pad + dp(9), yy + dp(18), pad + dp(16), yy + dp(9)), fill=WHITE, width=dp(2.4))
    d.text((pad + dp(36), yy), t, font=fb, fill=WHITE)
    for j, ln in enumerate(lines):
        d.text((pad + dp(36), yy + dp(28) + j * dp(22)), ln, font=fs, fill=GRAY)
    yy += h
y += ch + dp(10)
y = section_label(d, y + dp(16), "Permissions")
perms = [
    ("Contacts", "Required. Reads your starred contacts."),
    ("Phone", "Optional. Places calls directly. Without it, the dialer opens with the number filled in."),
]
pblocks = []
for t, s in perms:
    lines = wrap(d, s, fs, tw)
    pblocks.append((t, lines, dp(26) + len(lines) * dp(22) + dp(18)))
ch = sum(b[2] for b in pblocks) + dp(12)
card(d, y, ch)
yy = y + dp(16)
for t, lines, h in pblocks:
    d.text((pad, yy), t, font=fb, fill=WHITE)
    for j, ln in enumerate(lines):
        d.text((pad, yy + dp(28) + j * dp(22)), ln, font=fs, fill=GRAY)
    yy += h
y += ch + dp(18)
by = y + dp(24)
d.rounded_rectangle((pad, by - dp(24), W - 36 - dp(20), by + dp(24)), dp(24), outline=GRAY, width=3)
d.text((W // 2, by), "Open app permissions", font=font(18), fill=ACCENT, anchor="mm")
im.save(OUT + "/mockup-settings-3-privacy.png")

# --- 4. About ----------------------------------------------------------------------------
im, d = new()
y = top_bar(d, "About")
icon = Image.new("RGB", (dp(96), dp(96)), (0x10, 0x16, 0x30))
idr = ImageDraw.Draw(icon)
for sx, sy in [(20, 30), (70, 18), (150, 60), (210, 25), (40, 200), (220, 210), (190, 140)]:
    idr.ellipse((sx, sy, sx + 5, sy + 5), fill=WHITE)
idr.ellipse((60, 60, 190, 190), fill=ACCENT)
idr.ellipse((85, 80, 125, 110), fill=(0xB3, 0xE5, 0xFC))
mask = Image.new("L", icon.size, 0)
ImageDraw.Draw(mask).ellipse((0, 0, icon.size[0] - 1, icon.size[1] - 1), fill=255)
ix = (W - dp(96)) // 2
iy = y + dp(20)
im.paste(icon, (ix, iy), mask)
y = iy + dp(96) + dp(16)
d.text((W // 2, y), "Ludicrous Speed Dial", font=font(26, True), fill=WHITE, anchor="mt")
d.text((W // 2, y + dp(40)), "Version 1.2", font=font(18), fill=GRAY, anchor="mt")
y += dp(84)
y = section_label(d, y + dp(10), "Build")
rows = [
    ("Version", "1.2"),
    ("Version code", "17"),
    ("Build type", "debug"),
    ("Package", "com.mutable_dan.lsd"),
    ("Android", "8.0 or newer (API 26+)"),
]
rh = dp(58)
card(d, y, rh * len(rows))
for i, (k, v) in enumerate(rows):
    ry = y + i * rh + rh // 2
    d.text((pad, ry), k, font=font(18), fill=GRAY, anchor="lm")
    d.text((W - 36 - dp(20), ry), v, font=font(18), fill=WHITE, anchor="rm")
    if i < len(rows) - 1:
        d.line((pad, y + (i + 1) * rh, W - 36 - dp(20), y + (i + 1) * rh), fill=DIV, width=2)
y += rh * len(rows)
y = section_label(d, y + dp(26), "Source code")
card(d, y, dp(84))
d.text((pad, y + dp(30)), "GitHub", font=font(20), fill=WHITE, anchor="lm")
d.text((pad, y + dp(57)), "github.com/mutable-dan/LudicrousSpeedDial", font=font(15), fill=ACCENT, anchor="lm")
chevron(d, W - 36 - dp(30), y + dp(42))
im.save(OUT + "/mockup-settings-4-about.png")
