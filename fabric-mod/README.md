# Abyssal Relics — Fabric 26.3

A client-and-server Fabric mod for Minecraft Java 26.3. This release also provides a generated Creative-mode world save in the **AbyssalRelics-Fabric-26.3-World.zip** asset. It works in single-player (including a world opened to friends by your multiplayer-sharing mod) and on dedicated Fabric servers. Every player who joins needs Fabric Loader, Fabric API, and this mod installed. No commands are needed.

## Easy install

1. Make sure the Minecraft Launcher profile says **Fabric Loader**, game version **26.3**.
2. Download the matching **Fabric API 26.3** file if your modpack does not already include Fabric API.
3. Download `AbyssalRelics-Fabric-Mod.jar` (included in the Fabric ZIP) and drop it into that profile's `mods` folder. Do not unzip the JAR.
4. Restart the game. Repeat steps 2–3 for every friend who joins your shared world.
5. Find relic recipes in the recipe book as you collect their ingredients. Bosses drop the ancient cores. No cheats or commands are required.

On Windows, the standard game mods folder is `%appdata%\.minecraft\mods`. If your launcher uses a separate modpack instance, use that instance's `mods` folder instead. On macOS, use `~/Library/Application Support/minecraft/mods`; on Linux, use `~/.minecraft/mods`.

## Survival progression

- **Stormcaller** — the Ender Dragon drops its Heart of the Tempest. Diamond sword + amethyst + blaze rod recipe. Right-click: thunder dash strike.
- **Frostbite** — the Wither drops Glacier's Soul. Right-click: a damaging freeze nova.
- **Emberfall** — Blazes have a 2.5% Sunforged Ember drop chance. Right-click: a long-range burning strike.
- **Tidebreaker** — Elder Guardians drop the Abyssal Pearl. Right-click: a forward wave that knocks enemies back.
- **Earthshatter** — the Warden drops Warden's Echo. Right-click: a damaging seismic slam.
- **Voidwalker** — Endermen have a 1.5% Riftbound Eye drop chance. Right-click: a short safe teleport.
- **Abyssal Archon** — put all six relics, a Nether Star, Beacon, and Dragon Egg into the 3×3 crafting table. Sneak + right-click: Eclipse of Creation, a large void nova with wither, knockback, resistance, and healing.

Every weapon has a custom icon, glowing name, bonus attack damage, and its own cooldown. All abilities are applied by the authoritative game server, so they work in shared-world multiplayer too.

## Compatibility

- Minecraft Java 26.3 only; Java 25 or newer.
- Fabric Loader 0.20.1 or newer.
- Fabric API 0.169.0+26.3 or newer for Minecraft 26.3.
- All players need the mod because relics are registered custom items. Install on the single-player host as well as each joining player.
- Back up a world before changing Minecraft versions.
