# Generates gray overlay masks at build time.
# The game tints them with the colors from the config, so the masks are gray, not colored.
# Static: legs, belly, chest, stone, dust, soot (3 levels each).
# Animated (4 frames, droplets run down): wetlegs, wetbody, sweat (3 levels x 4 frames).
# Blood: the 11 blood masks from Adaptive Skin Weathering (LGPL-3.0-or-later), written unchanged.
import math, os, random, struct, zlib

W = H = 64
OUT = os.path.join("src", "main", "resources", "assets", "dirtyskin", "textures", "entity")
os.makedirs(OUT, exist_ok=True)
LEVELS = (0.35, 0.7, 1.0)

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

def gray(v):
    g = max(0, min(255, int(v * 255)))
    return (g, g, g)

class Noise:
    def __init__(self, seed):
        r = random.Random(seed)
        self.g = [[r.random() for _ in range(40)] for _ in range(40)]
    def at(self, x, y, s):
        fx, fy = x / s, y / s
        x0, y0 = int(math.floor(fx)), int(math.floor(fy))
        tx, ty = fx - x0, fy - y0
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        g = self.g
        a = g[y0 % 40][x0 % 40]; b = g[y0 % 40][(x0 + 1) % 40]
        c = g[(y0 + 1) % 40][x0 % 40]; d = g[(y0 + 1) % 40][(x0 + 1) % 40]
        return (a * (1 - tx) + b * tx) * (1 - ty) + (c * (1 - tx) + d * tx) * ty
    def fbm(self, x, y):
        return 0.55 * self.at(x, y, 6.0) + 0.3 * self.at(x + 17, y + 9, 3.0) + 0.15 * self.at(x + 5, y + 31, 1.6)

# leg side faces: base layer + outer (pants) layer; last item = bottom row of the face
LEG_FACES = [(0, 20, 16, 32, 31), (0, 36, 16, 48, 47), (16, 52, 32, 64, 63), (0, 52, 16, 64, 63)]
LEG_BLOCKS = [(0, 16, 16, 32), (0, 32, 16, 48), (16, 48, 32, 64), (0, 48, 16, 64)]

def cells_legs():
    out = []
    for (x0, y0, x1, y1, bottom) in LEG_FACES:
        for y in range(y0, y1):
            t = (bottom - y) / 11.0
            p = max(0.0, 0.95 - t)
            for x in range(x0, x1):
                out.append((x, y, p))
    return out

def cells_belly():
    out = []
    for ya in (20, 36):
        for y in range(ya, ya + 12):
            p = 0.15 + 0.55 * ((y - ya) / 11.0)
            for x in range(20, 28):
                out.append((x, y, p))
    return out

def cells_chest():
    # whole chest area of the skin sheet (also where Female Gender Mod's default breast UVs sample)
    out = []
    for ya in (17, 33):
        for y in range(ya, ya + 10):
            p = 0.30 + 0.35 * ((y - ya) / 9.0)
            for x in range(16, 32):
                out.append((x, y, p))
    return out

def cells_stone():
    out = []
    for (x0, y0, x1, y1, bottom) in LEG_FACES:
        for y in range(y0, y1):
            t = (bottom - y) / 11.0
            if t < 0.5:
                p = 0.6 * (1 - t / 0.5)
                for x in range(x0, x1):
                    out.append((x, y, p))
    return out

def cells_dust():
    return [(x, y, 0.22) for y in range(H) for x in range(W)]

SPECKLE = [
    ("legs",  cells_legs,  11, (0.70, 1.0),  (200, 240)),
    ("belly", cells_belly, 12, (0.70, 1.0),  (190, 235)),
    ("chest", cells_chest, 13, (0.70, 1.0),  (190, 235)),
    ("stone", cells_stone, 14, (0.85, 1.0),  (90, 140)),
    ("dust",  cells_dust,  15, (0.80, 1.0),  (110, 170)),
]
for (name, fn, seed, (b0, b1), (a0, a1)) in SPECKLE:
    rng = random.Random(seed)
    cells = [(x, y, p, rng.random(), rng.uniform(b0, b1), rng.randint(a0, a1)) for (x, y, p) in fn()]
    for lvl, k in enumerate(LEVELS, 1):
        img = new()
        for (x, y, p, r, b, a) in cells:
            if r < p * k:
                img[y][x] = (*gray(b), a)
        save(img, f"{name}_{lvl}.png")

# ---- wet (animated): faint dark haze + droplets that run down, 4 frames ----
def in_blocks(x, y):
    return any(x0 <= x < x1 and y0 <= y < y1 for (x0, y0, x1, y1) in LEG_BLOCKS)

HAZE = (22, 36, 50)
DROPS = (0.04, 0.09, 0.16)
for region in ("wetlegs", "wetbody"):
    rng = random.Random(21 if region == "wetlegs" else 22)
    want_legs = region == "wetlegs"
    pts = [(x, y) for y in range(H) for x in range(W) if in_blocks(x, y) == want_legs]
    ptset = set(pts)
    rolls = {pt: rng.random() for pt in pts}
    for lvl in (1, 2, 3):
        for f in range(4):
            img = new()
            for (x, y) in pts:
                img[y][x] = (*gray(0.30), HAZE[lvl - 1])
            for (x, y) in pts:
                if rolls[(x, y)] < DROPS[lvl - 1]:
                    yy = y + f                      # the droplet has moved down by f pixels
                    if (x, yy) in ptset:
                        img[yy][x] = (*gray(1.0), 135)
                        if f > 0 and (x, yy - 1) in ptset:
                            img[yy - 1][x] = (*gray(1.0), 70)   # wet trail above it
            save(img, f"{region}_{lvl}_f{f}.png")

# ---- soot: smudgy patches over the whole body ----
N = Noise(31)
rng = random.Random(32)
shade = {(x, y): rng.uniform(0.55, 1.0) for y in range(H) for x in range(W)}
for lvl, thr in ((1, 0.60), (2, 0.50), (3, 0.40)):
    img = new()
    for y in range(H):
        for x in range(W):
            if N.fbm(x, y) > thr:
                img[y][x] = (*gray(shade[(x, y)]), 190)
    save(img, f"soot_{lvl}.png")

# ---- sweat (animated): light sheen + small droplets running down; torso, arms and legs, no head ----
SWEAT_RECTS = [(16, 16, 40, 48), (40, 16, 56, 48), (32, 48, 48, 64), (48, 48, 64, 64),
               (0, 16, 16, 48), (16, 48, 32, 64), (0, 48, 16, 64)]
def in_sweat(x, y):
    return any(x0 <= x < x1 and y0 <= y < y1 for (x0, y0, x1, y1) in SWEAT_RECTS)

SHEEN = (10, 18, 26)
SDROPS = (0.03, 0.06, 0.10)
rng = random.Random(51)
spts = [(x, y) for y in range(H) for x in range(W) if in_sweat(x, y)]
sset = set(spts)
srolls = {pt: rng.random() for pt in spts}
for lvl in (1, 2, 3):
    for f in range(4):
        img = new()
        for (x, y) in spts:
            img[y][x] = (*gray(0.85), SHEEN[lvl - 1])
        for (x, y) in spts:
            if srolls[(x, y)] < SDROPS[lvl - 1]:
                yy = y + f
                if (x, yy) in sset:
                    img[yy][x] = (*gray(1.0), 120)
                    if f > 0 and (x, yy - 1) in sset:
                        img[yy - 1][x] = (*gray(1.0), 60)
        save(img, f"sweat_{lvl}_f{f}.png")

# ---- blood: masks from Adaptive Skin Weathering by blagoslav (LGPL-3.0-or-later) ----
# https://modrinth.com/mod/adaptive-skin-weathering
import base64
ASW_BLOOD = [
    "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",
]
for i, data in enumerate(ASW_BLOOD):
    with open(os.path.join(OUT, f"bloodmask_{i}.png"), "wb") as f:
        f.write(base64.b64decode(data))

NOTICE = """The blood overlay masks (bloodmask_0..10.png) are taken from the mod
Adaptive Skin Weathering by blagoslav, licensed under the GNU LGPL-3.0-or-later.
https://modrinth.com/mod/adaptive-skin-weathering
If you share this mod, keep this notice and license the combined work under the LGPL.
"""
with open(os.path.join("src", "main", "resources", "NOTICE-ASW.txt"), "w") as f:
    f.write(NOTICE)
print("textures:", len(os.listdir(OUT)))
