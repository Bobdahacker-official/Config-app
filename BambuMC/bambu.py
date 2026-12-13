"""BambuMC • run with Python 3.10+ and Java 25."""

from pathlib import Path
import hashlib
import json
import math
import os
import sys
import workshop
import showroom
import farm
import integrations
import runtime
import re
import urllib.request
from urllib.parse import urlsplit

os.chdir(Path(__file__).resolve().parent)
paper = "f0904dab9d0c12cf3880fb95021337aa1a0d58ac77c3474c14b7df60d17b414f"
plugins = {
    "ViaVersion-5.13.0": "ee701c51831df6a3e448fcbd25524c44a91fda0f5ce43b05cc4fe384c44f0c6f",
    "ViaBackwards-5.13.0": "29bf2a19ea4cb32029694053646fb4f60cddf71987394c1fd6e48444854bc0bf",
    "ViaRewind-4.2.1": "6a3e948325025d521c881fc1be55aca4069ad58e1e8eca00aea90f0c2d4f74a6",
}


def download(path, url, digest):
    if path.exists() and hashlib.sha256(path.read_bytes()).hexdigest() == digest:
        return
    request = urllib.request.Request(
        url,
        headers={
            "User-Agent": "BambuMC/1.0 (https://github.com/Bobdahacker-official/Config-app)"
        },
    )
    with urllib.request.urlopen(request, timeout=90) as response:
        data = response.read()
    if hashlib.sha256(data).hexdigest() != digest:
        raise ValueError(f"Checksum mismatch for {path}")
    path.parent.mkdir(exist_ok=True)
    temp = path.with_suffix(".part")
    temp.write_bytes(data)
    temp.replace(path)


def install():
    if (
        not Path("server-icon.png").exists()
        or hashlib.sha256(Path("server-icon.png").read_bytes()).hexdigest()
        == "811a2e9fd7fc8ee05c6d7f509fad59683f43d57f759de755b1ac3c7b8cc36d94"
    ):
        Path("server-icon.png").write_bytes(Path("dist/server-icon.png").read_bytes())
    download(
        Path("paper.jar"),
        f"https://fill-data.papermc.io/v1/objects/{paper}/paper-26.4-65.jar",
        paper,
    )
    download(
        Path("cache/mojang_26.4.jar"),
        "https://piston-data.mojang.com/v1/objects/61082a6d523bb729ae1e775a0c3c74bdee576c27/server.jar",
        "1b7108022d738aa558ae4834cc361f9fc0082f63b9d4962f21b191866e62465d",
    )
    for artifact, digest in plugins.items():
        name, version = artifact.split("-")
        download(
            Path("plugins", artifact + ".jar"),
            f"https://github.com/ViaVersion/{name}/releases/download/{version}/{artifact}.jar",
            digest,
        )

    integrations.setup(download)


if "--install" in sys.argv:
    install()
    runtime.install_plugin()
    sys.exit()

properties = Path("server.properties")
if not properties.exists():
    properties.write_text(
        """motd=\\u00a7aBambuMC  \\u00a7f|  Printer Works  \\u00a77+ Survival
level-name=BambuMC
level-seed=2604256
online-mode=true
spawn-protection=40
view-distance=6
simulation-distance=4
max-players=100
"""
    )


def configure():
    settings = properties.read_text().splitlines()
    required = {
        "motd": "§a§lBambuMC  §8┃  §f3D Printing + Survival  §b26.4\\n§a■ §b■ §d■ §e■  §fBenchy or custom?  §a/print  §6/wheel",
        "online-mode": "true",
        "enable-rcon": "false",
        "enable-query": "false",
        "management-server-enabled": "false",
        "rate-limit": "100",
        "spawn-protection": "0",
        "pause-when-empty-seconds": "-1",
    }
    settings = [line for line in settings if line.partition("=")[0] not in required]
    settings.extend(f"{key}={value}" for key, value in required.items())
    properties.write_text("\n".join(settings) + "\n")
    world = Path("config/paper-world-defaults.yml")
    world.parent.mkdir(exist_ok=True)
    if world.exists():
        text = world.read_text()
        text = re.sub(
            r"(  anti-xray:\n(?:    #.*\n)*    enabled:) false", r"\1 true", text
        )
    else:
        text = "_version: 33\nanticheat:\n  anti-xray:\n    enabled: true\n    engine-mode: 1\n"
    world.write_text(text)


configure()
if "--accept-eula" in sys.argv:
    Path("eula.txt").write_text("eula=true\n")

pack = Path("BambuMC/datapacks/foundry")
functions = pack / "data/bambu/function"
functions.mkdir(parents=True, exist_ok=True)
(pack / "pack.mcmeta").write_text(
    json.dumps(
        {
            "pack": {
                "description": "BambuMC Printer Works",
                "min_format": 129,
                "max_format": 129,
            }
        }
    )
)
tags = pack / "data/minecraft/tags/function"
tags.mkdir(parents=True, exist_ok=True)
(tags / "load.json").write_text('{"values":["bambu:load"]}')


def write(name, lines):
    (functions / (name + ".mcfunction")).write_text("\n".join(lines) + "\n")


tiles = {}


def box(x, y, z, X, Y, Z, block):
    assert x <= X and y <= Y and z <= Z and 0 <= y <= 95
    for i in range(x // 64, X // 64 + 1):
        for j in range(z // 64, Z // 64 + 1):
            a, b = max(x, i * 64), max(z, j * 64)
            c, d = min(X, i * 64 + 63), min(Z, j * 64 + 63)
            assert (c - a + 1) * (d - b + 1) * (Y - y + 1) <= 32768
            tiles.setdefault((i, j), []).append(
                f"fill {a} {220+y} {b} {c} {220+Y} {d} {block}"
            )


def dot(x, y, z, block):
    box(x, y, z, x, y, z, block)


steel, white, green, light = (
    "gray_concrete",
    "white_concrete",
    "lime_concrete",
    "sea_lantern",
)


def disk(x, y, z, r, material):
    for offset in range(-r, r + 1):
        width = math.isqrt(r * r - offset * offset)
        box(x - width, y, z + offset, x + width, y, z + offset, material)


# A textured build plate, belt gantry and brass hot end.
box(-40, 0, -40, 40, 2, 40, steel)
box(-38, 3, -38, 38, 3, 38, "polished_deepslate")
for n in range(-32, 33, 8):
    box(n, 3, -32, n, 3, 32, "smooth_stone")
    box(-32, 3, n, 32, 3, n, "smooth_stone")
for side in (-36, 36):
    for corner in (-36, 36):
        box(side - 2, 3, corner - 2, side + 2, 64, corner + 2, white)
        box(side, 4, corner, side, 63, corner + 2, green)
    box(side - 2, 60, -36, side + 2, 64, 36, steel)
    box(-36, 60, side - 2, 36, 64, side + 2, steel)
    box(-33, 59, side, 33, 59, side, light)
box(-36, 49, -3, 36, 51, 3, "iron_block")
box(-8, 37, -7, 8, 54, 7, white)
box(-7, 38, 7, 7, 53, 8, "black_concrete")
for r in range(6, 0, -1):
    for row in range(-r, r + 1):
        w = math.isqrt(r * r - row * row)
        box(-w, 46 + row, 9, w, 46 + row, 9, steel if r % 2 else "black_concrete")
for radius in range(1, 6):
    disk(0, 26 + radius * 2, 0, radius, "gold_block")
    disk(0, 27 + radius * 2, 0, radius, "gold_block")
box(0, 5, 0, 0, 27, 0, green)
for y in range(4, 21):
    radius = round(8 + 3 * math.cos(y * 0.4))
    disk(0, y, 0, radius, green if y % 4 else "emerald_block")
    disk(0, y, 0, radius - 2, "air")
box(-1, 20, 0, 1, 20, 10, green)
box(-1, 20, -10, 1, 20, 0, green)
box(0, 20, 0, 0, 27, 0, green)

# Four filament tracks with bends, lit guardrails and rest stops.
for dx, dz, color in [
    (1, 0, "orange"),
    (-1, 0, "cyan"),
    (0, 1, "lime"),
    (0, -1, "magenta"),
]:
    for t in range(30, 360):
        bend = round(
            22
            * math.sin(math.pi * (t - 30) / 330) ** 2
            * math.sin(t / 44 + dx + 2 * dz)
        )
        x, z = dx * t + dz * bend, dz * t + dx * bend
        box(
            x - 4 * abs(dz),
            3,
            z - 4 * abs(dx),
            x + 4 * abs(dz),
            3,
            z + 4 * abs(dx),
            steel,
        )
        box(
            x - abs(dz),
            3,
            z - abs(dx),
            x + abs(dz),
            3,
            z + abs(dx),
            color + "_concrete",
        )
        for side in (-4, 4):
            dot(
                x + side * dz,
                4,
                z + side * dx,
                light if t % 12 == 0 else color + "_stained_glass",
            )
        if t in (124, 245):
            disk(x, 2, z, 14, white)
            disk(x, 3, z, 13, color + "_terracotta")
            dot(x + 8 * dz, 4, z + 8 * dx, "crafting_table")
            dot(x - 8 * dz, 4, z - 8 * dx, "ender_chest")

# West: a flooded cooling basin with four waterfall arches.
disk(-370, 1, 0, 70, steel)
disk(-370, 2, 0, 68, "prismarine")
disk(-370, 3, 0, 67, "dark_prismarine")
disk(-370, 3, 0, 57, "water")
for size in (4, 16, 30, 47):
    disk(-370, 3, 0, size, "prismarine_bricks")
    disk(-370, 3, 0, size - 3, "water")
box(-436, 3, -2, -304, 3, 2, white)
for step in (-404, -380, -360, -336):
    height = 24 + (step % 15)
    for side in (-12, 12):
        box(step - 2, 3, side - 2, step + 2, height, side + 2, "prismarine_bricks")
        dot(step + 3, height, side, "water")
    box(step - 2, height, -12, step + 2, height + 2, 12, light)

# East: four upright reels, cut through the hubs.
box(302, 1, -62, 436, 3, 62, "polished_blackstone_bricks")
for x, z, r, color in [
    (340, -30, 21, "orange"),
    (394, -27, 26, "cyan"),
    (344, 30, 24, "lime"),
    (401, 31, 19, "magenta"),
]:
    for layer in range(-r, r + 1):
        w = math.isqrt(r * r - layer * layer)
        y = 4 + r + layer
        box(x - w, y, z - 10, x + w, y, z + 10, white)
        if abs(layer) <= r - 3:
            width = math.isqrt((r - 3) ** 2 - layer**2)
            box(x - width, y, z - 8, x + width, y, z + 8, color + "_concrete")
            for side in (-1, 1):
                box(x - w, y, z + side * 10, x + w, y, z + side * 10, steel)
        if abs(layer) <= 6:
            hole = math.isqrt(36 - layer * layer)
            box(x - hole, y, z - 10, x + hole, y, z + 10, "air")

# South: bamboo terraces around a walkable spiral observation tower.
disk(0, 2, 370, 76, "moss_block")
disk(0, 3, 370, 73, "grass_block")
for n in range(160):
    angle = n * 2.4
    radius = 25 + n % 44
    x, z = round(radius * math.cos(angle)), round(radius * math.sin(angle))
    if abs(x) > 6:
        box(x, 4, 370 + z, x, 9 + n % 13, 370 + z, "bamboo")
disk(0, 3, 370, 20, "bamboo_mosaic")
box(-4, 4, 366, 4, 55, 374, "bamboo_block")
for n in range(208):
    x, z = round(10 * math.sin(n / 10)), 370 - round(10 * math.cos(n / 10))
    y = 4 + n // 4
    box(x - 1, y, z - 1, x + 1, y, z + 1, "bamboo_planks")
disk(0, 56, 370, 15, "bamboo_mosaic")
box(6, 56, 368, 12, 56, 378, "air")

# North: layered sliced topography and a glass descent pool.
disk(0, 1, -370, 78, steel)
disk(0, 2, -370, 76, "tuff")
disk(0, 3, -370, 75, "red_sandstone")
for x, z, r, h in [
    (-38, -390, 29, 38),
    (36, -353, 24, 22),
    (17, -415, 19, 49),
    (-28, -332, 20, 16),
]:
    for y in range(h):
        disk(
            x,
            4 + y,
            z,
            max(3, round(r * (1 - y / h))),
            [
                "terracotta",
                "orange_terracotta",
                "yellow_terracotta",
                "white_terracotta",
            ][y // 3 % 4],
        )
disk(0, 3, -369, 10, "cyan_stained_glass")
disk(0, 2, -369, 8, "water")
disk(0, 3, -369, 8, "water")

# Keep the original 63 ordinals so existing saves only receive the expansion.
stages = list(tiles.items())
assert len(stages) == 63
tiles = {}
workshop.build(box, dot, disk)
stages.extend(tiles.items())
assert len(stages) == 131
tiles = {}
showroom.build(box, dot, disk)
stages.extend(tiles.items())
assert len(stages) == 165
tiles = {}
farm.build(box, dot, disk)
stages.extend(tiles.items())
assert len(stages)==179
tiles={}
farm.access(box,dot)
stages.extend(tiles.items())
# Resume the current tile after a restart. Release tickets after each build.
write(
    "load",
    [
        "execute unless data storage bambu:state tile run data modify storage bambu:state tile set value 0"
    ]
    + [
        f"execute if data storage bambu:state {{tile:{i}}} run schedule function bambu:start{i} 1t"
        for i in range(len(stages))
    ],
)
for i, ((a, b), commands) in enumerate(stages):
    x, z = a * 64, b * 64
    area = f"{x} {z} {x+63} {z+63}"
    write(f"start{i}", [f"forceload add {area}", f"schedule function bambu:wait{i} 5t"])
    checks = " ".join(
        f"if loaded {x+u} 223 {z+v}" for u in range(0, 64, 16) for v in range(0, 64, 16)
    )
    write(
        f"wait{i}",
        [
            f"schedule function bambu:wait{i} 5t",
            f"execute {checks} run function bambu:build{i}",
        ],
    )
    finish = [
        f"schedule clear bambu:wait{i}",
        f"forceload remove {area}",
        f"data modify storage bambu:state tile set value {i+1}",
    ]
    if i + 1 < len(stages):
        finish.append(f"schedule function bambu:start{i+1} 1t")
    else:
        finish += [
            "setworldspawn 0 224 -20",
            "scoreboard objectives add bambuBuilt dummy",
            "scoreboard players set #map bambuBuilt 5",
            "say BambuMC ready",
        ]
    write(f"build{i}", commands + finish)
print(
    f"Generated {len(stages)} tiles, {sum(len(commands) for _,commands in stages)} fills",
    flush=True,
)
if "--generate" not in sys.argv:
    install()
    runtime.install_plugin()
    options = ["-Xmx3G"]
    proxy = urlsplit(urllib.request.getproxies().get("https", ""))
    if proxy.scheme == "http" and proxy.hostname:
        options.extend(
            [
                f"-Dhttps.proxyHost={proxy.hostname}",
                f"-Dhttps.proxyPort={proxy.port or 80}",
            ]
        )
    os.execvp("java", ["java", *options, "-jar", "paper.jar", "--nogui"])
