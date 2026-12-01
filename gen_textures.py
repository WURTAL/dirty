# Generates all overlay textures (7 effects x 10 colors x 3 levels) at build time.
import os, random, struct, zlib

W = H = 64
OUT = os.path.join("src", "main", "resources", "assets", "dirtyskin", "textures", "entity")
os.makedirs(OUT, exist_ok=True)

COLORS = {
    "brown": (110, 78, 48), "black": (38, 38, 42), "gray": (130, 130, 135),
    "red": (150, 45, 40), "orange": (205, 120, 40), "yellow": (205, 185, 70),
    "green": (70, 130, 60), "blue": (70, 120, 200), "purple": (130, 70, 170),
    "pink": (215, 120, 160),
}
CAP = 215  # no channel goes above this, so nothing is ever pure white
LEVELS = (0.35, 0.7, 1.0)

def shade(c, f):
    return tuple(max(0, min(CAP, int(v * f))) for v in c)

def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

def new():
    return [[(0, 0, 0, 0)] * W for _ in range(H)]

def save(img, name):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in img)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9))
           + chunk(b"IEND", b""))
    with open(os.path.join(OUT, name), "wb") as f:
        f.write(png)

# (x0, y0, x1, y1, bottom_row) of the leg side faces: base layer + outer (pants) layer
LEG_FACES = [(0, 20, 16, 32, 31), (0, 36, 16, 48, 47), (16, 52, 32, 64, 63), (0, 52, 16, 64, 63)]
# whole 16x16 leg blocks (for wet legs)
LEG_BLOCKS = [(0, 16, 16, 32), (0, 32, 16, 48), (16, 48, 32, 64), (0, 48, 16, 64)]

def cells_legs(rng):
    out = []
    for (x0, y0, x1, y1, bottom) in LEG_FACES:
        for y in range(y0, y1):
            t = (bottom - y) / 11.0
            p = max(0.0, 0.95 - t * 1.0)
            for x in range(x0, x1):
                out.append((x, y, p))
    return out

def cells_belly(rng):
    out = []
    for ya in (20, 36):
        for y in range(ya, ya + 12):
            p = 0.15 + 0.55 * ((y - ya) / 11.0)
            for x in range(20, 28):
                out.append((x, y, p))
    return out

def cells_chest(rng):
    # whole chest area of the skin sheet: base layer y17-27, jacket layer y33-43 (x16-32).
    # Female Gender Mod's default breast UVs sample exactly this area.
    out = []
    for ya in (17, 33):
        for y in range(ya, ya + 10):
            p = 0.30 + 0.35 * ((y - ya) / 9.0)
            for x in range(16, 32):
                out.append((x, y, p))
    return out

def cells_stone(rng):
    out = []
    for (x0, y0, x1, y1, bottom) in LEG_FACES:
        for y in range(y0, y1):
            t = (bottom - y) / 11.0
            if t < 0.5:
                p = 0.6 * (1 - t / 0.5)
                for x in range(x0, x1):
                    out.append((x, y, p))
    return out

def cells_dust(rng):
    return [(x, y, 0.22) for y in range(H) for x in range(W)]

# name, cell function, seed, shade factors, alpha range
EFFECTS = [
    ("legs",  cells_legs,  11, [0.83, 1.0, 0.69, 1.14], (200, 240)),
    ("belly", cells_belly, 12, [0.83, 1.0, 0.69, 1.14], (190, 235)),
    ("chest", cells_chest, 13, [0.83, 1.0, 0.69, 1.14], (190, 235)),
    ("stone", cells_stone, 14, [1.1, 1.25, 1.4, 1.5],   (90, 140)),
    ("dust",  cells_dust,  15, [0.95, 1.1, 1.25, 1.4],  (110, 170)),
]

for (name, fn, seed, factors, (a0, a1)) in EFFECTS:
    rng = random.Random(seed)
    cells = []
    for (x, y, p) in fn(rng):
        cells.append((x, y, p, rng.random(), rng.randrange(len(factors)), rng.randint(a0, a1)))
    for cname, base in COLORS.items():
        for lvl, k in enumerate(LEVELS, 1):
            img = new()
            for (x, y, p, r, si, a) in cells:
                if r < p * k:
                    img[y][x] = (*shade(base, factors[si]), a)
            save(img, f"{name}_{cname}_{lvl}.png")

# ---- wet: faint dark haze + small droplets with short runs (not a flat color gradient) ----
def in_blocks(x, y):
    return any(x0 <= x < x1 and y0 <= y < y1 for (x0, y0, x1, y1) in LEG_BLOCKS)

HAZE = (14, 22, 32)
DROPS = (0.04, 0.09, 0.16)
for region in ("wetlegs", "wetbody"):
    rng = random.Random(21 if region == "wetlegs" else 22)
    want_legs = region == "wetlegs"
    pts = [(x, y) for y in range(H) for x in range(W) if in_blocks(x, y) == want_legs]
    rolls = {pt: rng.random() for pt in pts}
    for cname, base in COLORS.items():
        dark = shade(base, 0.35)
        light = tuple(min(CAP, v) for v in mix(base, (225, 232, 245), 0.55))
        for lvl in (1, 2, 3):
            img = new()
            for (x, y) in pts:
                img[y][x] = (*dark, HAZE[lvl - 1])
            for (x, y) in pts:
                if rolls[(x, y)] < DROPS[lvl - 1]:
                    img[y][x] = (*light, 135)
                    if (x, y + 1) in rolls and rolls[(x, y + 1)] >= DROPS[lvl - 1]:
                        img[y + 1][x] = (*light, 70)
            save(img, f"{region}_{cname}_{lvl}.png")

print("textures:", len(os.listdir(OUT)))
