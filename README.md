# ✦ Abyssal Relics

A survival-first collection of six boss-forged weapons, flashy abilities, and the all-six **Abyssal Archon** fusion weapon. This release includes both a **ready-to-open Fabric Creative-mode world** and the Fabric mod that adds the relics. The confirmed target is Minecraft Java 26.3.

## Quick install — prebuilt world, no commands

Download **[AbyssalRelics-Fabric-26.3-World.zip](https://github.com/Waldas1981/shhesawfawfawfafwagehswhs/releases/download/v1.4.0/AbyssalRelics-Fabric-26.3-World.zip)** and extract it. Follow the included `INSTALL-THIS-FIRST.txt`: copy the `saves/AbyssalRelics` folder into your Fabric profile's `saves` folder, and copy the included mod JAR into that profile's `mods` folder. Install **Fabric API 0.169.0+26.3** in the same profile, then launch Minecraft 26.3 with Fabric Loader 0.20.1+ and choose **Singleplayer → AbyssalRelics**. It opens in Creative mode and gives you the full relic set plus an in-game field guide on your first join. No chat commands are needed.

- Windows default game folder: `%appdata%\\.minecraft`
- macOS: `~/Library/Application Support/minecraft`
- Linux: `~/.minecraft`
- Modpack launchers have a separate game folder for each profile; use that profile's own `saves` and `mods` folders.

If you want the mod for an existing save instead, download the [Fabric mod ZIP](https://github.com/Waldas1981/shhesawfawfawfafwagehswhs/releases/download/v1.4.0/AbyssalRelics-Fabric-26.3.zip). Every player joining a shared Fabric world needs the mod and Fabric API.

### Paper server alternative

A separate Paper plugin build and [Paper 26.3 server kit](https://github.com/Waldas1981/shhesawfawfawfafwagehswhs/releases/download/v1.2.0/AbyssalRelics-Paper-26.3-Server-Kit.zip) are available for plugin servers only. **Do not install the Paper JAR in Fabric.**

## The six relics

| Relic | Ancient core | How to find it | Right-click ability |
|---|---|---|---|
| **Stormcaller** | Heart of the Tempest | Ender Dragon | **Tempest Break:** chain lightning arcs through nearby foes |
| **Frostbite** | Glacier's Soul | Wither | **Glacial Prison:** a freezing nova encases nearby foes in frost |
| **Emberfall** | Sunforged Ember | Blaze · 2.5% drop chance | **Solar Volley:** sear a distant target with star-flame |
| **Tidebreaker** | Abyssal Pearl | Elder Guardian | **Riptide Rupture:** send a forward wave that damages and launches foes |
| **Earthshatter** | Warden's Echo | Warden | **Seismic Verdict:** slam foes back and summon rising Graveborn warriors |
| **Voidwalker** | Riftbound Eye | Enderman · 1.5% drop chance | **Umbral Step:** blink forward in a rift burst |

Each core is a registered Fabric item, so ordinary vanilla items cannot substitute for it. Custom item icons, names, and ability hints are included. Relics have bonus attack damage and cooldowns; abilities run server-side for shared-world multiplayer.

### Relic forge recipes

Each grid is a 3×3 crafting-table pattern. `C` is the matching custom boss core listed above; a dot is an empty slot. `A`–`I` are defined in the legend.

```text
Stormcaller       Frostbite          Emberfall
· A ·              · P ·              B M B
S C S              A C A              A C A
· B ·              · I ·              · S ·
A amethyst shard   P packed ice       B blaze rod
S diamond sword    A netherite axe    M magma cream
B blaze rod        I iron ingot       A bow, S stick

Tidebreaker       Earthshatter       Voidwalker
P P P              E D E              E E E
T C T              D C D              N S N
· N ·              · M ·              · E ·
P prismarine shard E echo shard       E ender eye
T trident          D diamond          N netherite sword
N nautilus shell   M mace             S ender pearl
```

Use the patterns above at a crafting table. The recipe JSON files are included in the Fabric mod and load automatically.

## Ascension: the Abyssal Archon

Place the ingredients in this exact 3×3 pattern (all nine slots are required):

```text
Stormcaller  Frostbite    Emberfall
Tidebreaker  Earthshatter Voidwalker
Nether Star  Beacon       Dragon Egg
```

The result is the **Abyssal Archon**, a custom sword with +14 bonus attack damage. **Shift + right-click** to cast *Eclipse of Creation*: a huge void nova that scorches and withers nearby enemies, knocks them back, grants you resistance, and restores health. Its cooldown is 24 seconds.

## Build from source

The Fabric mod project is in `fabric-mod/` and uses Fabric Loom. The older Paper plugin project is in the root Maven build.

```sh
cd fabric-mod
./gradlew build
```

The Fabric JAR is produced in `fabric-mod/build/libs/`. Tagged releases include the Fabric mod ZIP/JAR, the optional Paper server kit, and source bundle.

## Compatibility and notes

- Main version: Fabric Loader 0.20.1+, Fabric API 0.169.0+26.3+, Minecraft Java 26.3, Java 25+.
- The Fabric mod must be installed on the host and every joining player because it registers custom items.
- All players need matching Minecraft and Fabric mod versions. The mod works in single-player and with Fabric-based world-sharing mods.
- Boss cores drop when the mob dies; player kill credit is not required.
- Ability attacks can hit other nearby players as well as mobs. Set server PvP rules as appropriate.
- Back up worlds before changing Minecraft versions.
