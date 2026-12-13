# Relic world files

`datapacks/abyssal_relics/` is the ready-to-install Java 26.3 world datapack (data-pack format 121.0). Copy that whole folder into the `datapacks/` directory of the Minecraft world you want to use:

```text
server/
├── plugins/AbyssalRelics.jar
└── world/datapacks/abyssal_relics/pack.mcmeta
```

If your server uses a different world name, use that world folder instead of `world`. Restart the server (or run `/reload`) and check `/datapack list` for `file/abyssal_relics`. This pack is deliberately version-pinned to 26.3; it is not backward-compatible with 1.21.x.

This is intentionally a **world add-on**, not a fake or empty saved world: Paper creates the terrain and `level.dat` when you generate your server world. The datapack adds a one-time cinematic welcome for each player and does not overwrite chunks or world generation. Keep a backup before adding any datapack to an established server.
