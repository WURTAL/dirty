# Generates placeholder overlay textures (64x64 RGBA) with pure Python.
import random, struct, zlib, os
random.seed(7)
W = H = 64
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/dirtyskin/textures/entity")

def new(): return [[(0, 0, 0, 0)] * W for _ in range(H)]

def save(img, name):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in img)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    open(os.path.join(OUT, name), "wb").write(png)

BROWN = [(92, 64, 40), (110, 78, 48), (76, 52, 32), (125, 92, 58)]

# Legs (base layer): right leg x0-16,y16-32 ; left leg x16-32,y48-64. Faces start 4px below top.
img = new()
for (x0, y0) in [(0, 16), (16, 48)]:
    for y in range(y0 + 4, y0 + 16):
        t = (y0 + 15 - y) / 11.0          # 0 at the bottom, 1 near the knee
        p = max(0.0, 0.95 - t * 1.0)       # more dirt near feet
        for x in range(x0, x0 + 16):
            if random.random() < p:
                c = random.choice(BROWN)
                img[y][x] = (*c, random.randint(190, 235))
save(img, "dirt_legs.png")

# Belly: body front face x20-28, y20-32 — a few small blobs near the bottom.
img = new()
for _ in range(4):
    cx, cy = random.randint(21, 26), random.randint(26, 31)
    for dx in range(-2, 3):
        for dy in range(-1, 2):
            if random.random() < 0.7 and 20 <= cx + dx < 28 and 20 <= cy + dy < 32:
                img[cy + dy][cx + dx] = (*random.choice(BROWN), random.randint(180, 230))
save(img, "dirt_belly.png")

# Wet: faint bluish sheen over the whole body + a few darker streaks.
img = new()
for y in range(H):
    for x in range(W):
        img[y][x] = (190, 215, 245, 60) if random.random() < 0.85 else (120, 150, 190, 90)
save(img, "wet.png")

# Gray dust: scattered gray pixels over the whole body.
img = new()
for y in range(H):
    for x in range(W):
        if random.random() < 0.4:
            g = random.randint(120, 175)
            img[y][x] = (g, g, g, random.randint(110, 170))
save(img, "dust_gray.png")
print("ok")
