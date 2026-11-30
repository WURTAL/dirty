# Generates all overlay textures: 6 effects x 10 colors x 3 levels (64x64 RGBA).
# Run from the repository root. Pure Python, no extra packages.
import random, struct, zlib, os

W = H = 64
OUT = "src/main/resources/assets/dirtyskin/textures/entity"
os.makedirs(OUT, exist_ok=True)

PALETTES = {
    "brown":     [(92,64,40), (110,78,48), (76,52,32), (125,92,58)],
    "gray":      [(120,120,124), (145,145,150), (165,165,170), (135,135,140)],
    "dark_gray": [(60,60,64), (80,80,84), (95,95,100), (70,70,74)],
    "black":     [(18,18,20), (30,30,34), (42,42,46), (24,24,26)],
    "red":       [(150,28,28), (175,40,36), (125,22,24), (190,55,45)],
    "orange":    [(210,110,30), (225,135,45), (185,90,25), (240,160,70)],
    "green":     [(60,120,45), (80,145,55), (45,95,38), (100,160,70)],
    "blue":      [(50,90,170), (70,115,200), (40,75,145), (95,140,215)],
    "yellow":    [(215,190,50), (230,205,75), (190,165,40), (240,220,100)],
    "purple":    [(110,55,160), (135,75,185), (90,45,135), (155,100,205)],
}

def new():
    return [[(0, 0, 0, 0)] * W for _ in range(H)]

def save(img, name):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in img)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    with open(os.path.join(OUT, name), "wb") as f:
        f.write(png)

def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

def make(name, color, cells, color_fn, alpha_fn):
    """cells: [(x, y, p)]. A pixel is shown on level k when r < p*k/3 -> levels are nested."""
    rs = {(x, y): random.random() for (x, y, _) in cells}
    cols = {(x, y): color_fn() for (x, y, _) in cells}
    als = {(x, y): alpha_fn() for (x, y, _) in cells}
    for lvl, k in ((1, 0.35), (2, 0.7), (3, 1.0)):
        img = new()
        for (x, y, p) in cells:
            if rs[(x, y)] < p * k:
                img[y][x] = (*cols[(x, y)], als[(x, y)])
        save(img, f"{name}_{color}_{lvl}.png")

# legs: right leg base/outer, left leg base/outer (side faces start 4 px below the top)
LEG_FACES = [(0, 16), (0, 32), (16, 48), (0, 48)]
# torso front: base layer and jacket layer
BODY_FRONT = [(20, 20), (20, 36)]

for ci, (color, pal) in enumerate(PALETTES.items()):
    random.seed(1000 + ci)
    pick = lambda: random.choice(pal)

    # --- dirt on legs: more near the feet ---
    cells = []
    for (x0, y0) in LEG_FACES:
        for y in range(y0 + 4, y0 + 16):
            t = (y0 + 15 - y) / 11.0
            p = max(0.0, 0.98 - t * 0.9)
            for x in range(x0, x0 + 16):
                cells.append((x, y, p))
    make("dirt_legs", color, cells, pick, lambda: random.randint(190, 235))

    # --- dirt on belly: lower part of the torso front, patchy ---
    cells = []
    for (x0, y0) in BODY_FRONT:
        for y in range(y0, y0 + 12):
            for x in range(x0, x0 + 8):
                bottom = (y - y0) / 11.0
                if bottom > 0.4:
                    cells.append((x, y, 0.15 + 0.5 * bottom))
    make("dirt_belly", color, cells, pick, lambda: random.randint(180, 230))

    # --- dirt on chest: upper part of the torso front ---
    cells = []
    for (x0, y0) in BODY_FRONT:
        for y in range(y0, y0 + 6):
            for x in range(x0, x0 + 8):
                cells.append((x, y, 0.5))
    make("dirt_chest", color, cells, pick, lambda: random.randint(180, 230))

    # --- stone dust: sparse, only the lower half of the legs ---
    cells = []
    for (x0, y0) in LEG_FACES:
        for y in range(y0 + 4, y0 + 16):
            t = (y0 + 15 - y) / 11.0
            p = max(0.0, 0.65 - t * 1.1)
            for x in range(x0, x0 + 16):
                cells.append((x, y, p))
    make("stone_dust", color, cells, pick, lambda: random.randint(150, 200))

    # --- wet: light sheen over the whole body, some darker streaks ---
    light = mix(pal[1], (255, 255, 255), 0.55)
    dark = mix(pal[0], (0, 0, 0), 0.15)
    cells = [(x, y, 1.0) for y in range(H) for x in range(W)]
    wet_cols = {}
    def wet_color():
        return light if random.random() < 0.85 else dark
    def wet_alpha():
        return random.choice([60, 60, 60, 90])
    make("wet", color, cells, wet_color, wet_alpha)

    # --- hit dust: scattered speckles over the whole body ---
    cells = [(x, y, 0.4) for y in range(H) for x in range(W)]
    make("hit_dust", color, cells, pick, lambda: random.randint(110, 170))

print("textures:", len(os.listdir(OUT)))
