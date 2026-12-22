"""Paints the curse textures. Head/face sizes must match CurseModel.SPECS (headW, headH, headD)."""
import random
from PIL import Image

HEADS = {  # name: (headW, headH, headD)
    'curse_special': (12, 14, 12), 'curse_grade_1': (7, 9, 7), 'curse_grade_2': (7, 7, 7),
    'curse_grade_3': (8, 8, 8), 'curse_grade_4': (10, 10, 10),
}
COLORS = {  # base, vein, eye, mouth
    'curse_grade_4': ((34, 28, 44), (70, 50, 90), (255, 230, 90), (10, 5, 12)),
    'curse_grade_3': ((28, 30, 34), (60, 80, 70), (120, 255, 160), (8, 10, 8)),
    'curse_grade_2': ((36, 24, 28), (110, 40, 50), (255, 90, 70), (8, 4, 4)),
    'curse_grade_1': ((22, 22, 40), (60, 50, 130), (150, 170, 255), (5, 5, 14)),
    'curse_special': ((10, 6, 14), (120, 20, 120), (255, 40, 60), (0, 0, 0)),
}
OUT = 'src/main/resources/assets/cursedshenanigans/textures/entity/'

for name, (base, vein, eye, mouth) in COLORS.items():
    random.seed(name)
    hw, hh, hd = HEADS[name]
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 255))
    px = im.load()
    for y in range(64):
        for x in range(64):
            j = random.randint(-9, 9)
            c = tuple(max(0, min(255, v + j)) for v in base)
            if random.random() < 0.07:
                c = vein
            px[x, y] = c + (255,)
    # glowing eye texels for the extra eye cubes, at (60..64, 0..2)
    for x in range(60, 64):
        for y in range(0, 2):
            px[x, y] = eye + (255,)
    # face: the front of the head box at texOffs(0,0) starts at (hd, hd)
    fx, fy = hd, hd
    for y in range(fy, fy + hh):
        for x in range(fx, fx + hw):
            px[x, y] = tuple(max(0, v + random.randint(-5, 5)) for v in base) + (255,)
    ew = max(1, hw // 4)
    eh = max(1, hh // 5)
    ey = fy + hh * 2 // 5
    for ex in (fx + hw // 4 - ew // 2, fx + hw - hw // 4 - ew // 2 - 1):
        for dy in range(eh):
            for dx in range(ew):
                px[ex + dx, ey + dy] = eye + (255,)
    my = fy + hh - max(2, hh // 4)
    for x in range(fx + 1, fx + hw - 1):
        px[x, my] = mouth + (255,)
        if (x - fx) % 2 == 0:
            px[x, my + 1] = mouth + (255,)
    im.save(OUT + name + '.png')
