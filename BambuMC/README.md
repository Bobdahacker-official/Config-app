# BambuMC

![Printer icon](dist/server-icon.png)

[![Four simultaneous prints](gallery/21-print-farm.jpg)](gallery/README.md)

[Browse all 28 world-viewer screenshots](gallery/README.md)

**Java 26.4 · Survival · 100 configured slots**

Spawn on the build plate beneath a brass nozzle. Look up for the four filament tubes, then follow a colour or open **/print visit**. The 13 destinations span 1,377 blocks east to west and 1,715 north to south. The workshops are protected. Run **/survival** to find a dry spot on the ground and build a home.

## Shared printers and factory unlocks · 5.3

[Download the 5.3 upgrade](../BambuMC-5.3-Update.zip). Stop Paper, extract into `/minecraft/`, replace `plugins/BambuMC.jar` and restart. This includes all prior updates. Visit **/factory** to refresh an older plot. Keep your world and plugin data directory.

Start with **/print**. The original nine buttons are back in their old positions. Pick a model, explore, spin the wheel, check your wallet or visit the print farm. Everyone uses the eight shared printers by default, including factory owners. Shared prints never consume filament. Each gives 10 points and the first ten also pay five coins. There are no breakdowns or repair timers.

Right-click Benchy or use **/print models** for more models including the cactus, camera, panda, lighthouse and rainbow spool. Left-click Benchy for the original free print.

The single **Factory options** button unlocks at 100 points alongside Instant. Existing owners keep access. Choose **/factory** to claim or visit a plot. Use **/factory print** to pick a model for private production or **/factory print benchy** to start directly. Only private jobs use your stock and count toward the factory cycle and customer contracts.

Open **/challenges** for personal tasks. Three personal tasks rotate at midnight UTC. Each pays 250 coins. Completing the set automatically grants another 1,000 coins and three rainbow spools. The free **/daily** bundle remains separate.

At your factory's front console, right-click the loom for materials, the crafter for models or the smithing table for **/factory status**. H2C unlocks one automatic line. **/factory expand** adds another for 25,000 coins, up to three. With **/factory auto** on, each line consumes one selected spool per minute while online. Watch the side machines assemble spools when the plot is loaded. Lines remain installed through prestige and reactivate when you reach H2C and enable automation again.

A sale includes the plot, printer, production lines, nozzle, trim and robot. If you already own a starter plot, the seller gets that workshop and its equipment in exchange. Read the prompt before confirming.

Use **/explore parkour** to start from scratch. Land on the emerald pads at 6 and 12 to save your place until you disconnect, restart the course or the course changes. Missed jumps return you to that pad. At **/explore boss**, nearby players set the core's starting health. Its bar shows the attack window. The fight resets after 90 seconds without a hit.

Weekly entries must come from **/print custom** followed by **/print submit**. Enter with **/contest enter** before printing another model.

## Factory gameplay

For 100 configured slots, set the limit in the hosting panel. Start with view distance 6 and simulation distance 4.

### After unlocking Instant

Open **/print** and select Factory options or use **/maker** for clickable shortcuts. Use **/factory** to claim your A1 Mini and **/daily** for supplies. Every account gets eight PLA spools. Try **/factory print benchy**, then buy your A1 upgrade for 500 coins. Each completed print grants 10 points. A stocked printer consumes one spool to earn coins. Empty printers can still practice. Every third factory run yields scrap if it uses filament.

Daily bundles reset at midnight UTC. The featured material and bonus both change between consecutive claims. A bundle includes 2–7 featured spools, two extra spools, coins and a bonus. Every seventh consecutive claim also unlocks paint.

### Running a factory

| Command | What it does |
| --- | --- |
| /factory | Claim a free A1 Mini or return to your plot |
| /factory upgrade | Buy the next printer. The sequence is A1, P1S, P2S Combo, X1 Carbon, H2C, H3C and Sigma Edition |
| /factory nozzle | Buy one of five speed upgrades |
| /factory pet | Buy a companion robot for 300 coins or toggle it |
| /factory auto | Starting at H2C, process one selected spool per line per minute while online for coins |
| /factory paint | Cycle unlocked trims |
| /factory visit Alex | Visit an online maker |
| /factory sell 2000 | List an upgraded factory. Production pauses until purchase or /factory unlist |
| /factory buy 12 | Buy plot 12 at its listed price. If you already have a starter workshop, it goes to the seller |
| /prestige | Reach Sigma Edition and complete 25 prints this cycle. Use /prestige confirm to reset the printer and nozzle for permanent bonuses and paint |
| /contract | From prestige 3, accept or review a 15-minute customer order worth 20,000 coins. Print the named preset directly for each copy |
| /achievements 1 | Browse your rank, cycle progress and earned badges |

The district has 512 plots in addition to the original eight shared print beds. A player can run one print at a time. Building and print recovery warm up chunks in small batches. The print scheduler rotates between jobs with a 6,000-voxel placement budget per pass.

### Materials and trading

Use **/filament** for recipes and stock. Craft in batches of four with **/filament craft PLA**, select a material with **/filament use PLA**, or buy up to 64 at once with **/filament buy PLA 10**. The printer falls back to PLA if your selection runs out. Each new material printed adds a miniature to your collection. **/filament recycle** turns two scraps into a spool. Seasonal crafting opens on Thursdays UTC.

**/filament sell Silk 100** lists one spool. **/publish 100** or **/sellprint 100** sells repeat copies of your latest print. The designer receives the sale price. **/auction 100** opens an hour of bidding. Outbid players receive refunds. Offline earnings are credited on login.

Browse **/market**, **/market page 2** or **/trending**. Use **/market buy 7** or **/market bid 7 200** for listing 7. Use **/market remove 7** for your own listing without bids. Purchased designs have separate library IDs. Use **/market library**, **/market claim 3** and **/print gift**. Claiming keeps an existing gift intact.

### Exploring and competing

**/print visit** points you along the route on arrival. Follow gold dust, floor lights and white half steps to the four stamps and the bamboo lookout. **/explore parkour** generates a new course each UTC day with a 500-coin finish. The blue floor resets a missed jump.

**/explore mine** takes you to renewable copper and amethyst. Right-click to gather spools. **/explore lab** opens the pad puzzle. Count from west to east. Look for a hidden passage in the northwest. **/explore boss** takes you to the extruder. Tap its core while red and solve the pads for stronger hits.

**/event** shows the next activity or instructions for the current one. Ten-minute events rotate every 30–50 active minutes. **/contest enter** enters your latest print. Use **/contest view 1** and **/contest vote 1** to view and vote on other makers' designs. The Monday UTC winner receives 50,000 coins and a display at spawn.

## Σ OWNER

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

Open **/print** to choose a model. The printer assigns you a free bay and switches you into a restricted Creative session. A gold nozzle traces the print from the bottom up, with particles and a sound as each pass completes. You return to Survival when the printer finishes. Eight shared bays and personal factory beds run independently. A second request from the same player shows job status. A full farm declines new orders before payment.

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
- Run **printdemo** from the server console to see the four presets print at once on an idle farm. Demo jobs award no points. Player jobs are saved per player in plugins/BambuMC/makers/ and rebuild from the first layer after restart.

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

The launcher checks SHA-256 digests for Paper 26.4 build 65, the Mojang server, BambuMC 5.3, ViaVersion 5.13.0, ViaBackwards 5.13.0 and ViaRewind 4.2.1. A fresh checkout builds all 183 stages on first launch. Earlier saves resume from stage 63, 131 or 165. The launcher replaces the previous bundled spool icon and preserves custom icons. Players enter once the console prints **All workshops open**.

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
