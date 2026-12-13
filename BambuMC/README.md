# BambuMC

![Printer icon](dist/server-icon.png)

[![Four simultaneous prints](gallery/21-print-farm.jpg)](gallery/README.md)

[Browse all 28 world-viewer screenshots](gallery/README.md)

**Java 26.4 · Survival · 24 players**

Spawn on the build plate beneath a brass nozzle. Look up for the four filament tubes, then follow a colour or open **/print visit**. The 13 destinations span 1,377 blocks east to west and 1,715 north to south. The workshops are protected. Run **/survival** to find a dry spot on the ground and build a home.

## Σ OWNER · 4.2

[Download the existing-server upgrade](../BambuMC-4.2-Routes.zip). Stop Paper, extract into /minecraft/, replace plugins/BambuMC.jar, and start Paper. Look for BambuMC v4.2 and All workshops open.

ItzRedirecttt gets the owner menu by authenticated UUID. Use **/admin** for the controls and live printer row. Left-click a bay to visit, right-click to finish a submitted job, or shift-right-click to cancel and clear that bed. Resetting discards its print. Keep online authentication enabled.

| Command | Owner action |
| --- | --- |
| /spin, /spin jackpot | Spin again after the animation or force a 10,000-coin payout |
| /instantprint 3 | Finish the submitted job in bay 3 |
| /megaprint benchy, /megaprint again | Render a preset or your last design at 3× scale over the farm, up to 51 × 45 × 51 |
| /rainbowprint vase | Animate a multicolour preset |
| /printall | Start showcase models on all idle beds |
| /cancelprint 3, /repairprinter 3 | Clear a bed and cancel its job |
| /givepoints Player 50 | Add print points |
| /raincoins 100 | Award every online player 100 coins |
| /sigma, /disco, /flex | Toggle aura with lightning, toggle spawn lights or announce stats |
| /freeze Player | Toggle movement lock until released or either player leaves |
| /fly, /speed, /vanish, /god, /nick, /broadcast | Existing EssentialsX operator commands |

The owner can build inside protected areas, gets the first TAB group and wears a particle crown. TAB displays ∞. The wallet tops up to 10 million once per second and owner coin gifts are issued directly. Mega prints replace the previous mega model. The owner can scale custom designs through /megaprint again after completing one.

## Route repairs

On startup 4.2 opens the bamboo lookout landing, connects the A2L spiral, adds intermediate steps to the orange and purple docks and lights the fan finish. The repair runs once per world.

## Print a model

Open **/print** to choose a model. The printer assigns you a free bay and switches you into a restricted Creative session. A gold nozzle traces the print from the bottom up, with particles and a sound as each pass completes. You return to Survival when the printer finishes. Eight bays run independently. A second request from the same player shows job status. A full farm declines new orders before payment.

| Print | Price | Blocks |
| --- | ---: | ---: |
| Benchy | Free | 733 |
| Gear | 5 coins | 516 |
| Fluted vase | 5 coins | 629 |
| Duck | 5 coins | 720 |
| Custom | Free | 12–4,335 |

- **/print custom** opens a 17 × 17 bed with a 15-layer height limit. Right-click to add a voxel and left-click to erase. Select a colour with **/ink cyan**. The palette also includes lime, orange, magenta, yellow, white, black, red and blue.
- **/print submit** scans your model, clears the bed and rebuilds it. **/print cancel** exits editing. Unsubmitted designs expire after five idle minutes or on disconnect.
- **/print status** shows progress. **/print farm** visits the printers. Completed builds stay on their beds until the next user takes that bay.
- **/print again** reprints your last completed model. **/giftprint Player** shares a copy with an online player. Their one-slot inbox accepts **/print gift** or **/print decline**.
- All paid and free player prints award **10 points** on completion. 0 points starts at 10 blocks per second at 20 TPS. Each 10 points adds another 10 blocks per second. At 100 points printing is instant. Ranks progress through Apprentice, Maker (20), Engineer (60) and Master (100).
- **/wheel** gives a free spin every hour for 5–25 coins. **/coins** checks the EssentialsX wallet and print points. **/giftcoins Player 5** sends five coins through EssentialsX. TAB shows balance, rank, points and speed. Toggle its sidebar with **/sb**.
- ItzRedirecttt has operator level 4, the Owner rank and free printing. **/instantprint** finishes the current job, submits an open design or starts a Benchy when idle. **/instantprint duck** starts a specific model. Access uses the Mojang UUID.
- Run **printdemo** from the server console to see the four presets print at once on an idle farm. Demo jobs award no points. Player jobs are saved in plugins/BambuMC/prints.yml and rebuild from the first layer after restart.

## Server list

**BambuMC ┃ 3D Printing + Survival  26.4**  
🟩 🟦 🟪 🟨  Benchy or custom?  /print  /wheel

## P-series promenade

Use **/print visit** to jump to the north showroom or follow the four coloured lines through the P2S fan chamber. Walk into the enclosures to inspect the different prints.

| Destination | Coordinates X, Z | Details |
| --- | --- | --- |
| P1S Combo | −116, −782 | Original AMS, compact button panel, orange fluted vase |
| P2S | 0, −789 | External cyan reel, colour screen, gear on the build plate |
| P2S Combo | 116, −782 | AMS 2 Pro, rear buffer and four feed paths, stepped lime tower |
| AMS gallery | 0, −931 | Side-by-side feeders with four spools each and illuminated inlets |
| Confetti cannon | 0, −758 | Two-colour particle show with a chime |

At the confetti cannon, press two floor buttons or run **/ams lime cyan**. Choose lime, cyan, magenta or yellow for each strand. Try cyan with magenta, or use the same colour twice for a single-colour spiral. The show has a four-second cooldown.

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

Use a full JDK 25 (java and javac) and Python 3.10+ with at least 5 GiB available to the host. The compiled plugin and 64-pixel icon are in dist/. Start inside this folder, after accepting the [Minecraft EULA](https://aka.ms/MinecraftEULA).

```sh
python3 bambu.py --accept-eula
```

The launcher checks SHA-256 digests for Paper 26.4 build 65, the Mojang server, BambuMC 4.1, ViaVersion 5.13.0, ViaBackwards 5.13.0 and ViaRewind 4.2.1. A fresh checkout builds all 183 stages on first launch. Earlier saves resume from stage 63, 131 or 165. The launcher replaces the previous bundled spool icon and preserves custom icons. Players enter once the console prints **All workshops open**.

For a public host, direct the server hostname to the host and allow inbound TCP 25565. Use the host console for administration. Run **stop** to save, then restart with `python3 bambu.py`. Player limits, view distance and simulation distance live in server.properties. The launcher manages the MOTD, online authentication, packet rate limit, remote management settings and Paper Anti-Xray. The plugin handles workshop protection, leaving survival buildable outside the elevated routes.

## Players and staff

- **/print visit** opens travel and stamp progress. The grass block opens survival.
- **/spawn** returns to the print bed. **/survival** chooses a random surface landing. Travel has a five-second cooldown.
- **/rules** shows the community rules. **/report Player reason** records a report in the server log and alerts online staff with bambu.staff. Operators have this permission by default.
- In the console, use **whitelist on** for maintenance and **whitelist off** to reopen. Use **ban Player reason**, **pardon Player** and **kick Player reason** for moderation.
- Check generation with **data get storage bambu:state tile** and **scoreboard players get #map bambuBuilt**. Completion reads 183 and 5 respectively.

## Backups and upgrades

Stop Paper, run `python3 backup.py`, and copy the verified timestamped ZIP from backups/ to private storage. It contains the world, plugin data, configuration and player administration lists. Restore by extracting into a clean copy of the same release while stopped. For upgrades, keep the existing BambuMC/ world folder and replace only the tracked files in this directory. Each installation needs its own server.properties and EULA acceptance.

To rebuild the plugin from source with JDK 25, run `python3 bambu.py --install`, then `python3 -c "import runtime; runtime.compile_plugin()"`. Copy plugins/BambuMC.jar into dist/ and update its SHA-256 in runtime.py for a new release.

## Integrations and research

The launcher downloads Vault 1.7.3 and the EssentialsX 2.22.1 development build for 26.4. It compiles the two upstream TAB 26.4 compatibility classes into the TAB 6.2.1 release on initial setup. It installs the BambuMC TAB layout on a fresh TAB installation and provisions the owner in ops.json. Retain the JDK and the cache directory. The custom print engine supports model editing, concurrent printers, rewards and gifting in one workflow.

[BuildPrint](https://voxelsprout.com/buildprint) · [IgnitePaste](https://ignitedstudios.dev/plugins/ignitepaste) · [TAB 26.4 update](https://github.com/NEZNAMY/TAB/commit/ef2e14495e0131d688fdc36e45dc35bab4771428) · [TAB placeholders](https://github.com/NEZNAMY/TAB/wiki/Placeholders) · [EssentialsX 26.4 update](https://github.com/EssentialsX/Essentials/pull/6657) · [Vault API](https://github.com/MilkBowl/VaultAPI)

## References

[P1S Combo](https://us.store.bambulab.com/products/p1s) · [P2S Combo](https://us.store.bambulab.com/products/p2s) · [Bambu Lab P3C](https://blog.bambulab.com/bambu-lab-p3c-brings-home-its-h3c-technology-at-half-the-price/) · [H3C](https://bambulab.com/en/h3c/specs) · [A2L](https://bambulab.com/en/a2l) · [P2S](https://bambulab.com/en/p2s) · [Paper administration](https://docs.papermc.io/paper/next-steps/) · [Anti-Xray](https://docs.papermc.io/paper/anti-xray/) · [Server properties](https://docs.papermc.io/paper/reference/server-properties/)
