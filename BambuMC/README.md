# BambuMC

**Java 26.4 · Survival · 24 players**

Spawn on the build plate beneath a brass nozzle. Look up for the four filament tubes, then follow a colour or open **/print**. The eight destinations form a cross 1,377 blocks wide. The workshops are protected. Run **/survival** to find a dry spot on the ground and build a home.

## First Print

Collect four stamps in any order. The green check marks in the directory persist across logins. Completing the set earns a named compass.

| Route | Along the way | Printer challenge |
| --- | --- | --- |
| Orange · east | Four hollow AMS reels | P3C · Find the orange landing light among five loaded tools and two empty bays. |
| Cyan · west | Cascades and concentric cooling pools | H3C · Find the purple light on the nine-tool rack. |
| Lime · south | A bamboo grove with a spiral lookout | A2L · Jump between 56 coloured platforms over the water to reach the lit finish. |
| Magenta · north | Striped terracotta ridges | P2S · Follow the ice into the cooling chamber and approach the seven-blade fan. |

The A2L plate scales the 330 × 320 mm bed to 66 × 64 blocks. The P3C and H3C have different tool counts, colours and dock positions. Spawn includes workbenches, storage access, a status panel and a lit BambuMC marquee.

## Running the server

Use Java 25 and Python 3.10+ with at least 5 GiB available to the host. The compiled plugin and 64-pixel icon are in dist/. Start inside this folder, after accepting the [Minecraft EULA](https://aka.ms/MinecraftEULA).

```sh
python3 bambu.py --accept-eula
```

The launcher checks SHA-256 digests for Paper 26.4 build 65, the Mojang server, BambuMC 2.0, ViaVersion 5.13.0, ViaBackwards 5.13.0 and ViaRewind 4.2.1. The downloadable world starts at stage 131. A fresh GitHub checkout builds all 131 stages on first launch. The previous 63-stage world resumes with the workshop expansion. Players enter once the console prints **All workshops open**.

For a public host, direct the server hostname to the host and allow inbound TCP 25565. Use the host console for administration. Run **stop** to save, then restart with `python3 bambu.py`. Player limits, view distance and simulation distance live in server.properties. The launcher manages the MOTD, online authentication, packet rate limit, remote management settings and Paper Anti-Xray. The plugin handles workshop protection, leaving survival buildable outside the elevated routes.

## Players and staff

- **/print** opens travel and stamp progress. The grass block opens survival.
- **/spawn** returns to the print bed. **/survival** chooses a random surface landing. Travel has a five-second cooldown.
- **/rules** shows the community rules. **/report Player reason** records a report in the server log and alerts online staff with bambu.staff. Operators have this permission by default.
- In the console, use **whitelist on** for maintenance and **whitelist off** to reopen. Use **ban Player reason**, **pardon Player** and **kick Player reason** for moderation.
- Check generation with **data get storage bambu:state tile** and **scoreboard players get #map bambuBuilt**. Completion reads 131 and 2 respectively.

## Backups and upgrades

Stop Paper, run `python3 backup.py`, and copy the verified timestamped ZIP from backups/ to private storage. It contains the world, plugin data, configuration and player administration lists. Restore by extracting into a clean copy of the same release while stopped. For upgrades, keep the existing BambuMC/ world folder and replace only the tracked files in this directory. Each installation needs its own server.properties and EULA acceptance.

To rebuild the plugin from source with JDK 25, run `python3 bambu.py --install`, then `python3 -c "import runtime; runtime.compile_plugin()"`. Copy plugins/BambuMC.jar into dist/ and update its SHA-256 in runtime.py for a new release.

## References

[Bambu Lab P3C](https://blog.bambulab.com/bambu-lab-p3c-brings-home-its-h3c-technology-at-half-the-price/) · [H3C](https://bambulab.com/en/h3c/specs) · [A2L](https://bambulab.com/en/a2l) · [P2S](https://bambulab.com/en/p2s) · [Paper administration](https://docs.papermc.io/paper/next-steps/) · [Anti-Xray](https://docs.papermc.io/paper/anti-xray/) · [Server properties](https://docs.papermc.io/paper/reference/server-properties/)
