"""BambuMC expansion. Coordinates are relative to the workshop floor at Y=223."""

import math


def build(box, dot, disk):
    shell = "smooth_quartz"
    dark = "polished_blackstone"
    frame = "gray_concrete"
    lamp = "sea_lantern"
    glass = "light_blue_stained_glass"
    colors = [
        "lime",
        "orange",
        "cyan",
        "magenta",
        "yellow",
        "red",
        "blue",
        "pink",
        "purple",
    ]

    def letters(word, x, y, z, material):
        shapes = {
            "B": "110101110101110",
            "A": "010101111101101",
            "M": "101111111101101",
            "U": "101101101101111",
            "C": "111100100100111",
            "P": "110101110100100",
            "3": "111001111001111",
            "H": "101101111101101",
            "2": "111001111100111",
            "L": "100100100100111",
            "S": "111100111001111",
        }
        for index, char in enumerate(word):
            for pixel, bit in enumerate(shapes[char]):
                if bit == "1":
                    dot(x + 4 * index + pixel % 3, y + 4 - pixel // 3, z, material)

    # Two-sided illuminated marquee, touch panel and a segmented progress bar.
    box(-16, 15, 22, 16, 23, 23, dark)
    for z in (21, 24):
        letters("BAMBUMC", -13, 17, z, lamp)
    for x in (-16, 16):
        box(x, 4, 22, x, 15, 23, frame)
    box(-9, 4, -31, 9, 12, -30, dark)
    letters("P3C", -5, 7, -29, "lime_concrete")
    for x in range(-7, 8):
        dot(x, 5, -29, "lime_concrete" if x < 5 else "light_gray_concrete")
    for x in (-22, 22):
        box(x - 5, 4, -20, x + 5, 4, -17, "spruce_planks")
        box(x - 5, 5, -20, x + 5, 6, -20, "bookshelf")
        for offset, block in enumerate(
            [
                "crafting_table",
                "stonecutter",
                "smithing_table",
                "loom",
                "cartography_table",
                "grindstone",
                "ender_chest",
            ]
        ):
            dot(x - 3 + offset, 5, -18, block)
        for dx in (-5, 5):
            box(x + dx, 5, -18, x + dx, 9, -18, "stripped_spruce_log")
            dot(x + dx, 10, -18, "lantern")

    # PTFE tubes running down to the nozzle carriage.
    for lane, color in enumerate(colors[:4]):
        for n in range(33):
            height = 55 + round(18 * math.sin(math.pi * n / 32)) + n // 4
            box(
                n,
                height,
                lane * 3 - 5,
                n,
                height + 2,
                lane * 3 - 4,
                color + "_concrete",
            )

    # Beyond each original island is a full-size workshop.
    for dx, dz, color in [
        (1, 0, "orange"),
        (-1, 0, "cyan"),
        (0, 1, "lime"),
        (0, -1, "magenta"),
    ]:
        for t in range(428, 536):
            for width in range(-5, 6):
                x, z = dx * t + dz * width, dz * t + dx * width
                dot(x, 3, z, color + "_concrete" if abs(width) == 3 else dark)
                if abs(width) == 5:
                    dot(x, 4, z, lamp if t % 8 == 0 else glass)
                    if t % 24 == 0:
                        box(x, 5, z, x, 12, z, frame)
                        box(
                            x - abs(dz) * 5,
                            12,
                            z - abs(dx) * 5,
                            x + abs(dz) * 5,
                            12,
                            z + abs(dx) * 5,
                            lamp,
                        )

    def deck(x, z, r):
        disk(x, 1, z, r - 3, frame)
        disk(x, 2, z, r, dark)
        disk(x, 3, z, r, shell)
        disk(x, 3, z, r - 3, "polished_andesite")
        for angle in range(0, 360, 15):
            a = round((r - 6) * math.cos(math.radians(angle)))
            b = round((r - 6) * math.sin(math.radians(angle)))
            box(x + a - 1, 3, z + b - 1, x + a + 1, 3, z + b + 1, lamp)

    def rack(x, z, slots, label):
        deck(x, z, 88)
        width = slots * 7 + 4
        box(x - width, 3, z - 30, x + width, 3, z + 31, dark)
        for side in (-1, 1):
            for end in (-30, 30):
                a = x + side * width
                box(a - 2, 4, z + end - 2, a + 2, 56, z + end + 2, shell)
                box(a - 1, 4, z + end + 3, a + 1, 54, z + end + 3, frame)
            box(
                x - width,
                53,
                z + 30 * side - 2,
                x + width,
                57,
                z + 30 * side + 2,
                frame,
            )
            box(x - width, 52, z + 30 * side, x + width, 52, z + 30 * side, lamp)
            box(x + side * width, 4, z - 28, x + side * width, 54, z + 28, glass)
            box(
                x + side * width - 2,
                54,
                z - 30,
                x + side * width + 2,
                57,
                z + 30,
                frame,
            )
        box(x - width, 4, z - 30, x + width, 52, z - 30, "black_stained_glass")
        box(x - 9, 50, z + 33, x + 9, 58, z + 34, dark)
        letters(label, x - 5, 52, z + 35, lamp)
        for i in range(slots):
            a = x + 14 * (i - slots // 2)
            hue = colors[i] + "_concrete"
            box(a - 5, 4, z - 25, a + 5, 39, z - 23, frame)
            box(a - 5, 4, z - 22, a + 5, 5, z - 15, dark)
            box(a - 4, 3, z - 14, a + 4, 3, z + 23, hue)
            for k in range(i + 1):
                dot(a - 4 + k, 6, z - 22, lamp)
            if slots == 7 and i >= 5:
                continue
            box(a - 4, 17, z - 22, a + 4, 35, z - 14, shell)
            box(a - 3, 24, z - 13, a + 3, 32, z - 13, dark)
            for offset in (-2, 0, 2):
                box(a + offset, 25, z - 12, a + offset, 31, z - 12, "iron_bars")
            box(a - 4, 18, z - 13, a + 4, 21, z - 13, hue)
            for k in range(4):
                box(
                    a - k,
                    10 + k * 2,
                    z - 18 - k,
                    a + k,
                    11 + k * 2,
                    z - 18 + k,
                    "cut_copper",
                )
            box(a, 36, z - 19, a, 48, z - 19, hue)
            box(a, 48, z - 19, a, 49, z + 12, hue)
            box(a - 1, 4, z + 16, a + 1, 5, z + 18, lamp)
        # Twin cross rails with a moving-head inspection platform.
        for zrail in (10, 15):
            box(x - width, 42, z + zrail, x + width, 43, z + zrail, "iron_block")
        box(x - 7, 38, z + 7, x + 7, 47, z + 18, dark)
        box(x - 6, 39, z + 19, x + 6, 46, z + 19, "lime_stained_glass")
        for side in (-1, 1):
            box(x + side * 26, 4, z + 40, x + side * 26 + 7, 4, z + 42, "spruce_planks")
            for k in range(7):
                dot(
                    x + side * 26 + k,
                    5,
                    z + 41,
                    colors[k] + "_candle[candles=4,lit=true]",
                )

    rack(600, 0, 7, "P3C")
    rack(-600, 0, 9, "H3C")

    # A2L: open frame with a 66 by 64 plate at one block per 5 mm.
    deck(0, 600, 86)
    box(-33, 3, 568, 32, 3, 631, "yellow_terracotta")
    for side in (-38, 38):
        box(side - 2, 4, 597, side + 2, 71, 603, shell)
        box(side - 1, 4, 604, side + 1, 70, 604, "iron_block")
    box(-40, 69, 597, 40, 73, 603, shell)
    box(-38, 50, 599, 38, 53, 602, frame)
    box(-7, 42, 595, 7, 58, 606, dark)
    letters("A2L", -5, 48, 607, lamp)
    box(-1, 39, 599, 1, 41, 601, "gold_block")
    box(-29, 4, 575, 29, 4, 625, "water")
    # Alternating jumps trace a rising helix. The pool catches missed jumps.
    for step in range(56):
        angle = step * math.pi / 20
        a, b = round(18 * math.sin(angle)), 600 - round(18 * math.cos(angle))
        box(
            a - 1,
            5 + step // 3,
            b - 1,
            a + 1,
            5 + step // 3,
            b + 1,
            colors[step // 7] + "_concrete",
        )
    box(7, 23, 610, 14, 23, 618, lamp)
    box(-2, 4, 568, 2, 4, 579, "bamboo_planks")

    # P2S: enclosed cooling chamber with a walk-through radial fan.
    deck(0, -600, 86)
    for side in (-42, 42):
        box(side, 4, -644, side, 61, -558, glass)
        box(side - 2, 4, -560, side + 2, 65, -556, shell)
        box(side - 2, 4, -645, side + 2, 65, -641, shell)
        box(-42, 61, -601 + side, 42, 65, -601 + side, frame)
    box(-42, 61, -640, 42, 61, -562, "tinted_glass")
    box(-9, 55, -555, 9, 64, -554, dark)
    letters("P2S", -5, 57, -553, lamp)
    for x in range(-32, 33):
        for y in range(-32, 33):
            radius = math.hypot(x, y)
            theta = (math.atan2(y, x) + radius / 55) * 7
            if 29 < radius < 32 or radius < 6 or (radius <= 28 and math.cos(theta) > 0):
                block = (
                    lamp
                    if 29 < radius < 30
                    else (dark if radius > 28 else "cyan_concrete")
                )
                box(x, 36 + y, -630, x, 36 + y, -628, block)
    for side in (-1, 1):
        for i in range(6):
            x = side * (15 + i * 4)
            box(x, 3, -621, x + 1, 3, -570, "packed_ice")
            box(x, 4, -621, x + 1, 4, -620, lamp)
    box(-4, 3, -649, 4, 3, -552, "prismarine_bricks")
