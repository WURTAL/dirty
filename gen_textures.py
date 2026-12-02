# Generates gray overlay masks at build time.
# The game tints them with the colors from the config, so the masks are gray, not colored.
# Static: legs, belly, chest, stone, dust, soot (3 levels each).
# Animated (4 frames, droplets and drips run down): wetlegs, wetbody, blood (3 levels x 4 frames).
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

# ---- blood (animated): stains on torso, arms and legs (never the head); drips grow down, 4 frames ----
BODY_RECTS = [(16, 16, 40, 48), (40, 16, 56, 48), (32, 48, 48, 64), (48, 48, 64, 64),
              (0, 16, 16, 48), (16, 48, 32, 64), (0, 48, 16, 64)]
def in_body(x, y):
    return any(x0 <= x < x1 and y0 <= y < y1 for (x0, y0, x1, y1) in BODY_RECTS)

NB = Noise(41)
rb = random.Random(42)
cand = {}
for y in range(H):
    for x in range(W):
        if in_body(x, y):
            cand[(x, y)] = (NB.fbm(x * 1.15, y * 1.15), rb.uniform(0.6, 1.0), rb.random(), rb.randint(2, 5))
for lvl, thr in ((1, 0.66), (2, 0.57), (3, 0.48)):
    for f in range(4):
        img = new()
        for (x, y), (n, sh, r, ln) in cand.items():
            if n > thr:
                img[y][x] = (*gray(sh), 225)
        for (x, y), (n, sh, r, ln) in cand.items():
            if n > thr and r < 0.18:                 # a drip, longer in later frames
                for k in range(1, min(ln, 1 + f) + 1):
                    yy = y + k
                    if (x, yy) in cand and img[yy][x][3] == 0:
                        img[yy][x] = (*gray(sh * 0.85), 190)
        save(img, f"blood_{lvl}_f{f}.png")

print("textures:", len(os.listdir(OUT)))
