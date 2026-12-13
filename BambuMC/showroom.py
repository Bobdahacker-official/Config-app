"""P-series floor, AMS gallery and colour stations. All heights relative to Y=220."""

import math


def build(box, dot, disk):
    black = "black_concrete"
    graphite = "gray_concrete"
    silver = "light_gray_concrete"
    white = "smooth_quartz"
    neon = "lime_concrete"
    lit = "sea_lantern"
    glass = "light_blue_stained_glass"
    brass = "cut_copper"
    colors = ["lime", "cyan", "magenta", "yellow"]
    glyphs = dict(
        P="110101110100100",
        S="111100111001111",
        A="010101111101101",
        M="101111111101101",
        C="111100100100111",
        O="111101101101111",
        B="110101110101110",
        F="111100110100100",
        I="111010010010111",
        L="100100100100111",
        E="111100110100111",
        D="110101101101110",
        R="110101110101101",
        X="101101010101101",
    )
    glyphs.update(
        {
            "1": "010110010010111",
            "2": "111001111100111",
            "4": "101101111001001",
            "+": "000010111010000",
        }
    )

    def label(text, x, y, z, material=lit):
        start = x - len(text) * 2 + 1
        for i, ch in enumerate(text):
            for j, pixel in enumerate(glyphs.get(ch, "")):
                if pixel == "1":
                    dot(start + i * 4 + j % 3, y + 4 - j // 3, z, material)

    def plate(x, z, w, d):
        for y, block, offset in [
            (0, graphite, 4),
            (1, white, 2),
            (2, black, 0),
            (3, "polished_deepslate", 0),
        ]:
            for dz in range(-d + offset, d - offset + 1):
                width = w - offset - max(0, abs(dz) - d + 12)
                box(x - width, y, z + dz, x + width, y, z + dz, block)
        for dx in range(-w + 14, w - 12, 8):
            for edge in (-d + 2, d - 2):
                box(x + dx, 3, z + edge, x + dx + 4, 3, z + edge, lit)

    # A suspended promenade links the four exhibits to the earlier P2S fan.
    plate(0, -830, 178, 76)
    plate(0, -970, 92, 58)
    for z in range(-935, -677):
        box(-8, 3, z, 8, 3, z, "polished_andesite")
        for i, hue in enumerate(colors):
            dot(i * 3 - 5, 3, z, hue + "_concrete")
        for side in (-8, 8):
            if z > -754 or -912 <= z < -906:
                dot(side, 4, z, lit if z % 8 == 0 else glass)
    for x in (-116, 0, 116):
        for side in (-1, 1):
            box(x + side * 46, 3, -892, x + side * 46, 3, -772, lit)
        for n in range(-42, 43, 7):
            box(x + n, 3, -873, x + n, 3, -800, "polished_blackstone")
            box(x - 42, 3, -836 + n, x + 42, 3, -836 + n, "polished_blackstone")
    for z in (-787, -783):
        box(-163, 3, z, 163, 3, z, white)
    for x in range(-160, 161, 8):
        box(x, 3, -785, x + 3, 3, -785, neon)

    def spool(x, y, z, r, hue):
        for row in range(-r, r + 1):
            width = math.isqrt(r * r - row * row)
            for side in (-5, 5):
                box(
                    x + side, y + row, z - width, x + side, y + row, z + width, graphite
                )
            if abs(row) < r:
                w = math.isqrt((r - 1) ** 2 - row * row)
                block = hue + "_concrete" if row % 4 else hue + "_wool"
                box(x - 4, y + row, z - w, x + 4, y + row, z + w, block)
            if abs(row) <= 3:
                w = math.isqrt(9 - row * row)
                box(x - 5, y + row, z - w, x + 5, y + row, z + w, white)
            if abs(row) <= 2:
                w = math.isqrt(4 - row * row)
                box(x - 5, y + row, z - w, x + 5, y + row, z + w, "air")

    def ams(x, y, z, pro):
        box(x - 30, y, z - 15, x + 30, y + 3, z + 15, black)
        box(x - 29, y + 4, z - 14, x + 29, y + 5, z + 14, graphite)
        for side in (-30, 30):
            box(x + side, y + 4, z - 14, x + side, y + 24, z + 14, glass)
            box(x + side, y + 4, z - 14, x + side, y + 6, z + 14, silver)
        box(x - 30, y + 25, z - 14, x + 30, y + 25, z + 14, glass)
        box(x - 29, y + 6, z - 15, x + 29, y + 24, z - 15, glass)
        for i, hue in enumerate(colors):
            a = x - 21 + i * 14
            spool(a, y + 15, z, 9, hue)
            box(a - 4, y + 3, z + 15, a + 4, y + 7, z + 17, white)
            box(a - 2, y + 4, z + 18, a + 2, y + 6, z + 18, hue + "_concrete")
            box(a - 1, y + 7, z + 16, a + 1, y + 8, z + 17, lit)
            box(a, y + 8, z + 7, a, y + 8, z + 15, hue + "_concrete")
            for dz in range(19):
                b = round(a + (x - a) * dz / 18)
                box(
                    b - 1,
                    y + 3,
                    z - 16 - dz,
                    b + 1,
                    y + 3,
                    z - 16 - dz,
                    hue + "_concrete",
                )
        if pro:
            for dx in (-28, 28):
                for j in range(5):
                    box(
                        x + dx - 1,
                        y + 1 + j,
                        z + 16,
                        x + dx + 1,
                        y + 1 + j,
                        z + 16,
                        brass if j % 2 else black,
                    )
            box(x - 3, y + 2, z + 16, x + 3, y + 3, z + 17, neon)
        box(x - 6, y, z - 37, x + 6, y + 6, z - 34, graphite)
        box(x - 4, y + 2, z - 38, x + 4, y + 4, z - 38, lit)

    def printer(x, model, combo, hue):
        z = -839
        skin = graphite if model == "P1S" else silver
        for side in (-32, 32):
            for end in (-31, 31):
                box(x + side - 2, 4, z + end - 2, x + side + 2, 66, z + end + 2, skin)
                box(x + side - 1, 6, z + end + 3, x + side + 1, 63, z + end + 3, black)
            box(x + side, 5, z - 28, x + side, 63, z + 28, glass)
            box(x + side, 5, z - 28, x + side, 20, z + 28, skin)
            for j in range(-24, 25, 4):
                box(x + side, 8, z + j, x + side, 16, z + j + 1, black)
            box(x + side - 1, 63, z - 31, x + side + 1, 66, z + 31, black)
            box(x - 32, 58, z + side - 1, x + 32, 66, z + side + 1, skin)
            box(x - 30, 57, z + side, x + 30, 57, z + side, lit)
        box(x - 30, 5, z - 31, x + 30, 57, z - 31, black)
        box(x - 30, 65, z - 30, x + 30, 65, z + 30, "tinted_glass")
        box(x - 32, 4, z - 32, x + 32, 5, z + 32, graphite)
        box(x - 29, 6, z - 28, x + 29, 6, z + 28, "yellow_terracotta")
        for dz in range(5):
            box(
                x - 10, 4, z + 33 + dz, x + 10, 6 - dz // 2, z + 33 + dz, "smooth_stone"
            )
        for side in (-26, 26):
            box(x + side, 7, z - 26, x + side, 57, z - 26, "iron_block")
            for y in range(9, 57, 4):
                box(x + side - 1, y, z - 27, x + side + 1, y, z - 25, graphite)
            box(x + side, 7, z + 30, x + side, 56, z + 30, glass)
        for y in (44, 48):
            box(x - 31, y, z - 1, x + 31, y, z + 1, "iron_block")
        box(x - 8, 36, z - 6, x + 8, 53, z + 7, white)
        box(x - 6, 39, z + 8, x + 6, 51, z + 8, black)
        for k in range(-4, 5, 2):
            box(x + k, 40, z + 9, x + k, 49, z + 9, graphite)
        for k in range(4):
            disk(x, 32 + k, z, k + 1, brass)
        box(x, 26, z, x, 31, z, hue + "_concrete")
        # Different prints on the beds: a ribbed vase, a stepped tower and a hollow gear.
        for i in range(20):
            radius = (
                round(10 + 3 * math.cos(i / 3))
                if model == "P1S"
                else (15 - i // 2 if combo else 12)
            )
            disk(x, 7 + i, z, radius, hue + ("_wool" if i % 4 == 0 else "_concrete"))
            if not combo:
                for angle in range(0, 360, 30):
                    a = round(13 * math.cos(math.radians(angle)))
                    b = round(13 * math.sin(math.radians(angle)))
                    box(
                        x + a - 2,
                        7 + i,
                        z + b - 2,
                        x + a + 2,
                        7 + i,
                        z + b + 2,
                        hue + "_concrete",
                    )
            if i < 19:
                disk(x, 7 + i, z, radius - 3, "air")
        box(x - 31, 58, z + 34, x + 31, 66, z + 35, black)
        label(model + (" COMBO" if combo else ""), x, 60, z + 36)
        # P1S has a compact button pad. P2S has a wide colour screen.
        width = 7 if model == "P1S" else 12
        box(x - 29, 43, z + 34, x - 29 + width * 2, 54, z + 36, black)
        box(x - 28, 45, z + 37, x - 31 + width * 2, 52, z + 37, "cyan_terracotta")
        if model == "P1S":
            for dx, dy in [(0, 0), (1, 1), (2, 0), (1, -1)]:
                dot(x - 19 + dx, 48 + dy, z + 38, white)
        else:
            for i, col in enumerate(colors):
                box(
                    x - 26 + i * 5,
                    47,
                    z + 38,
                    x - 24 + i * 5,
                    49,
                    z + 38,
                    col + "_concrete",
                )
            box(x - 26, 45, z + 38, x - 11, 45, z + 38, neon)
        if combo:
            ams(x, 67, z, model == "P2S")
            box(x, 43, z - 36, x, 67, z - 36, white)
            box(x, 43, z - 36, x, 43, z - 31, white)
        else:
            spool(x + 42, 38, z, 14, "cyan")
            box(x + 33, 38, z, x + 48, 38, z, "iron_block")
        for side in (-23, 23):
            box(x + side - 3, 4, z + 43, x + side + 3, 5, z + 45, graphite)
            box(x + side - 2, 6, z + 43, x + side + 2, 6, z + 45, hue + "_concrete")

    printer(-116, "P1S", True, "orange")
    printer(0, "P2S", False, "cyan")
    printer(116, "P2S", True, "lime")
    for x, pro in [(-42, False), (42, True)]:
        ams(x, 9, -972, pro)
        for side in (-24, 24):
            box(x + side - 2, 4, -984, x + side + 2, 8, -960, graphite)
        box(x - 29, 4, -956, x + 29, 11, -955, black)
        label("AMS 2 PRO" if pro else "AMS", x, 6, -954)
        for i, col in enumerate(colors):
            a = x - 21 + 14 * i
            box(a - 2, 3, -952, a + 2, 3, -934, col + "_concrete")
            box(a - 2, 4, -942, a + 2, 4, -938, lit)
    # The confetti station has four bright keys and a flared pixel flower.
    disk(0, 3, -769, 11, black)
    for i, col in enumerate(colors):
        a = i * 5 - 7
        box(a - 1, 4, -765, a + 1, 4, -763, col + "_concrete")
        dot(a, 5, -764, "stone_button[face=floor]")
    for y in range(4, 13):
        r = 3 + max(0, y - 8)
        disk(0, y, -772, r, colors[(y - 4) // 3] + "_concrete")
        disk(0, y, -772, r - 1, "air")
    for n in range(24):
        angle = n * 2.4
        radius = 6 + n % 10
        a = round(radius * math.sin(angle))
        b = round(radius * math.cos(angle))
        box(
            a,
            15 + n % 11,
            -772 + b,
            a + 1,
            16 + n % 11,
            -771 + b,
            colors[n % 4] + "_concrete",
        )
