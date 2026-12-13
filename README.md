# ✦ Abyssal Relics

A polished, survival-first **Paper 1.21.4** weapons expansion: hunt ancient bosses for six uniquely forged relics, master their active abilities, then fuse **all six** into the outrageously powerful **Abyssal Archon**. Includes a small world datapack for a cinematic first-join welcome and world flavor.

## Quick start — easiest Paper server setup

Download **`AbyssalRelics-Paper-26.3-Server-Kit.zip`** from the [Releases page](https://github.com/Waldas1981/shhesawfawfawfafwagehswhs/releases/latest). This installer creates a clean Paper 26.3 server folder with the plugin, world datapack, starter survival settings, and launch script in the right places. It downloads the latest stable Paper 26.3 build from PaperMC and verifies its SHA-256 checksum for you.

1. Install 64-bit **Java 25**.
2. Extract the ZIP to a normal folder.
3. Windows: double-click `INSTALL-Windows.bat`. Mac/Linux: run `./install-unix.sh` in a terminal from the extracted folder (Python 3 and `curl` are needed).
4. Read the Minecraft EULA. Type `Y` only if you accept it.
5. Start the newly created server using `server/START-Windows.bat` on Windows or `server/start-unix.sh` on Mac/Linux.
6. Wait for Paper to finish its first startup: that creates your playable world. Stop the server safely by typing `stop` in its console.

You do **not** need to create plugin or datapack folders yourself. The server kit creates a separate `server/` beside the installer; it will not overwrite an existing server. To connect from the same computer, use `localhost`.

**Already have a Paper 26.3 server?** Install `AbyssalRelics.jar` into its `plugins/` folder and copy `world/datapacks/abyssal_relics/` into `<your-world>/datapacks/abyssal_relics/`, then restart. Use `/relics` in game for the field guide. Operators can test with `/relics give <player> all`.

The release includes a world datapack, not pre-generated terrain: Paper generates the actual world on first startup. The datapack targets Minecraft 26.3 only. Back up an existing world before upgrading: opening a world in 26.3 converts it, and it cannot safely be reopened in an older release. See [`world/README.md`](world/README.md).

## The six relics

| Relic | Ancient core | How to find it | Right-click ability |
|---|---|---|---|
| **Stormcaller** · diamond sword | Heart of the Tempest | Ender Dragon | **Tempest Break:** lightning-mark a target and blast forward in a thunder dash |
| **Frostbite** · netherite axe | Glacier's Soul | Wither | **Glacial Prison:** damage and heavily slow nearby enemies |
| **Emberfall** · bow | Sunforged Ember | Blaze · 2.5% drop chance | **Solar Volley:** fire a fast, critical, burning arrow |
| **Tidebreaker** · trident | Abyssal Pearl | Elder Guardian | **Riptide Rupture:** send a forward-rushing wave that damages and launches foes |
| **Earthshatter** · mace | Warden's Echo | Warden | **Seismic Verdict:** leap, crash down, and blast nearby foes with knockback |
| **Voidwalker** · netherite sword | Riftbound Eye | Enderman · 1.5% drop chance | **Umbral Step:** phase to the nearest safe landing spot in your line of sight |

Boss cores are custom-marked items: an ordinary vanilla item of the same material will **not** work in the relic recipes. The recipes are unlocked in each player's recipe book on join. Each weapon also has a distinct melee bonus and passive effect. All relics are unbreakable, carry a glowing custom name, and have configurable ability cooldowns.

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

The recipes are unlocked in each player's recipe book on join, where the exact patterns are visible.

## Ascension: the Abyssal Archon

Place the ingredients in this exact 3×3 pattern (all nine slots are required):

```text
Stormcaller  Frostbite    Emberfall
Tidebreaker  Earthshatter Voidwalker
Nether Star  Beacon       Dragon Egg
```

The result is the **Abyssal Archon**, a netherite sword with +14 bonus melee damage, withering strikes, lifesteal, and a powerful defensive shield. **Shift + right-click** to cast *Eclipse of Creation*: a huge void nova that scorches and withers nearby enemies, knocks them back, and restores health. Its default cooldown is 24 seconds.

## Admin and tuning

- `/relics` — field guide and progression tips.
- `/relics give <player> <weapon|all>` — operator-only testing command. Weapon names: `stormcaller`, `frostbite`, `emberfall`, `tidebreaker`, `earthshatter`, `voidwalker`, `abyssal_archon`.
- Edit `plugins/AbyssalRelics/config.yml` to tune `cooldowns.*`, the rare blaze/enderman core drop chances, or ability-ready hints. Restart after editing.

## Build from source

```sh
mvn clean package
```

The output is `target/AbyssalRelics.jar`. The release workflow compiles the plugin and publishes a one-click Paper server kit, the standalone plugin, the datapack, and the complete source bundle for each version tag.

## Compatibility and notes

- Paper 26.3 / Java 25. The plugin uses the Paper 26.3 API and declares `api-version: '26.3'`; it will not load on older server versions.
- The included datapack declares Minecraft 26.3 data-pack format 121.0.
- No extra plugin dependencies or resource pack required.
- Boss cores are awarded on death; a player kill is not required.
- Abilities affect nearby living entities, including other players—use suitable PvP and mob-griefing settings for your server.
- The datapack runs a tiny welcome check once per player; it does not alter terrain, loot tables, or vanilla progression.
