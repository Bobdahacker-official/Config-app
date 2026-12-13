# BambuMC · Sky Foundry

A Java 26.4 survival server set on a giant 3D printer. Spawn on the print bed at (0, 224, -20), under a CoreXY gantry. Follow the four filament tracks to explore the floating workshop. The terrain below is a normal survival world.

| Track | Destination | What to look for |
| --- | --- | --- |
| Orange · east | AMS Yard | Four walk-through reels with hollow hubs |
| Cyan · west | Cooling Basin | Concentric pools, waterfall arches and a white causeway |
| Lime · south | Bamboo Lookout | A spiral climb through a bamboo grove |
| Magenta · north | Slice Canyon | Striped mesas with exposed print layers |

The custom build spans 877 × 895 blocks. Crafting tables and ender chests mark two stops on each route.

## Start a fresh server

Use Java 25 and Python 3.10 or newer. Run these commands inside the BambuMC folder. The first launch downloads the pinned jars, verifies their SHA-256 hashes and records acceptance of the [Minecraft EULA](https://aka.ms/MinecraftEULA) when you supply the flag.

```sh
python3 bambu.py --accept-eula
```

Wait for **BambuMC Sky Foundry ready** before joining on port 25565. The first build continues after Paper reports Done. Check progress with `data get storage bambu:state tile` in the console. The final value is 63. Use `stop` to save and shut down. Restart with `python3 bambu.py`. The generator resumes unfinished sections and skips completed ones.

The launcher sets a 3 GiB Java heap, 24 player slots and online authentication. Allow extra memory for Java and the OS. The server saves its world in BambuMC/ beside the script. Keep that directory when updating. Use `--generate` to write just the data pack and configuration or `--install` to download just the jars.

## Versions and design sources

- [Paper 26.4 build 65](https://fill.papermc.io/v3/projects/paper/versions/26.4/builds/65)
- [ViaVersion 5.13.0](https://github.com/ViaVersion/ViaVersion/releases/tag/5.13.0), [ViaBackwards 5.13.0](https://github.com/ViaVersion/ViaBackwards/releases/tag/5.13.0) and [ViaRewind 4.2.1](https://github.com/ViaVersion/ViaRewind/releases/tag/4.2.1) translate client protocols. Older clients see substitute blocks for newer materials.
- [Bambu Lab on the X1 series, CoreXY and AMS](https://blog.bambulab.com/the-x1-series-is-eol-the-standard-it-set-will-remain-forever/)
