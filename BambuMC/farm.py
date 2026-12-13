import math


def build(box, dot, disk):
    colors = ["lime", "cyan", "orange", "magenta", "red", "blue", "yellow", "purple"]
    steel = "gray_concrete"
    rim = "smooth_quartz"
    lamp = "sea_lantern"
    for x in range(188, 325, 16):
        end = min(x + 15, 324)
        box(x, 1, 105, end, 2, 214, steel)
        box(x, 3, 105, end, 3, 214, "polished_deepslate")
    for x in range(192, 324, 8):
        box(x, 3, 105, x, 3, 214, "polished_andesite")
        for z in [110, 157, 211]:
            box(x, 3, z, x + 3, 3, z, lamp)
    box(251, 3, 16, 261, 3, 115, "polished_andesite")
    for x in [251, 261]:
        box(x, 4, 22, x, 4, 104, "lime_stained_glass")
    box(255, 3, 16, 257, 3, 115, "lime_concrete")
    for index, color in enumerate(colors):
        x, z = 208 + 32 * (index % 4), 136 + 48 * (index // 4)
        hue = color + "_concrete"
        box(x - 13, 4, z - 12, x + 13, 4, z + 12, steel)
        box(x - 10, 5, z - 10, x + 10, 5, z + 10, hue)
        box(x - 8, 5, z - 8, x + 8, 5, z + 8, "smooth_stone")
        for side in (-12, 12):
            for end in (-11, 11):
                box(x + side - 1, 4, z + end - 1, x + side + 1, 30, z + end + 1, rim)
                box(x + side, 6, z + end + 2, x + side, 28, z + end + 2, hue)
            box(x + side - 1, 29, z - 11, x + side + 1, 31, z + 11, steel)
            box(x - 12, 29, z + side, x + 12, 31, z + side, steel)
            box(x - 10, 28, z + side, x + 10, 28, z + side, lamp)
        box(x - 12, 26, z, x + 12, 26, z, "iron_block")
        box(x - 2, 23, z - 2, x + 2, 27, z + 2, rim)
        box(x - 1, 24, z + 3, x + 1, 26, z + 3, "black_concrete")
        dot(x, 22, z, "gold_block")
        for bit in range(index + 1):
            dot(x - 4 + bit, 30, z + 13, hue)
        for dx in (-7, 7):
            box(x + dx, 4, z + 13, x + dx + 2, 4, z + 14, hue)
        box(x - 4, 4, z + 12, x + 4, 4, z + 13, "smooth_stone")
    for x in range(-10, 11):
        for y in range(-10, 11):
            r = math.hypot(x, y)
            if r > 10:
                continue
            segment = int((math.atan2(y, x) + math.pi) * 4 / math.pi) % 8
            material = lamp if r < 2 or r > 9 else colors[segment] + "_concrete"
            box(256 + x, 15 + y, 206, 256 + x, 15 + y, 207, material)
    for x in (244, 268):
        box(x - 1, 4, 205, x + 1, 26, 207, rim)
    box(244, 26, 206, 268, 27, 207, steel)
    box(255, 24, 205, 257, 26, 205, "gold_block")
    dot(256, 15, 205, "stone_button[face=wall,facing=north]")


def access(box,dot):
    box(251,3,6,261,3,16,"polished_andesite")
    box(255,3,6,257,3,16,"lime_concrete")
    box(254,4,6,258,5,15,"air")
    box(255,4,201,257,4,202,"gold_block")
    dot(256,5,201,"stone_button[face=floor]")
