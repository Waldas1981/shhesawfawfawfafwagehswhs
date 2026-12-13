#!/usr/bin/env python3
"""Build the self-contained release bundle and installable world datapack zip."""
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile
import shutil

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / "dist"
WORLD_PACK = ROOT / "world" / "datapacks" / "abyssal_relics"
SERVER_KIT = ROOT / "server-kit"
PLUGIN_JAR = ROOT / "target" / "AbyssalRelics.jar"
FABRIC_BUILD = ROOT / "fabric-mod" / "build" / "libs"
FABRIC_WORLD = ROOT / "fabric-mod" / "world-generation" / "AbyssalRelics"
DIST.mkdir(exist_ok=True)

if not PLUGIN_JAR.is_file():
    raise SystemExit("Paper plugin jar not found. Run `mvn clean package` first.")
fabric_candidates = [path for path in FABRIC_BUILD.glob("abyssal-relics-fabric-*.jar")
                     if not path.name.endswith("-sources.jar")]
if len(fabric_candidates) != 1:
    raise SystemExit("Expected one Fabric mod JAR. Run `fabric-mod/gradlew build` first.")
FABRIC_JAR = fabric_candidates[0]
if not (FABRIC_WORLD / "level.dat").is_file() or not any(
        path.is_dir() for path in FABRIC_WORLD.rglob("region")):
    raise SystemExit("Generated Fabric world save is missing level.dat or region data.")

shutil.copy2(PLUGIN_JAR, DIST / "AbyssalRelics.jar")
shutil.copy2(FABRIC_JAR, DIST / "AbyssalRelics-Fabric-Mod.jar")

with ZipFile(DIST / "AbyssalRelics-World-Datapack.zip", "w", ZIP_DEFLATED) as archive:
    for path in sorted(WORLD_PACK.rglob("*")):
        if path.is_file():
            archive.write(path, Path("abyssal_relics") / path.relative_to(WORLD_PACK))

server_kit = DIST / "AbyssalRelics-Paper-26.3-Server-Kit.zip"
kit_files = [
    SERVER_KIT / "INSTALL-THIS-FIRST.txt",
    SERVER_KIT / "INSTALL-Windows.bat",
    SERVER_KIT / "install-windows.ps1",
    SERVER_KIT / "install-unix.sh",
]
if any(not path.is_file() for path in kit_files):
    raise SystemExit("Server kit installer files are missing.")
with ZipFile(server_kit, "w", ZIP_DEFLATED) as archive:
    for path in kit_files:
        archive.write(path, Path("AbyssalRelics-Paper-26.3") / path.name)
    archive.write(DIST / "AbyssalRelics.jar", Path("AbyssalRelics-Paper-26.3/payload/AbyssalRelics.jar"))
    for path in sorted(WORLD_PACK.rglob("*")):
        if path.is_file():
            archive.write(path, Path("AbyssalRelics-Paper-26.3/payload/abyssal_relics") / path.relative_to(WORLD_PACK))

fabric_bundle = DIST / "AbyssalRelics-Fabric-26.3.zip"
with ZipFile(fabric_bundle, "w", ZIP_DEFLATED) as archive:
    archive.write(DIST / "AbyssalRelics-Fabric-Mod.jar",
                  Path("AbyssalRelics-Fabric-26.3/AbyssalRelics-Fabric-Mod.jar"))
    archive.write(ROOT / "fabric-mod" / "INSTALL-Fabric-26.3.txt",
                  Path("AbyssalRelics-Fabric-26.3/INSTALL-THIS-FIRST.txt"))

fabric_world_bundle = DIST / "AbyssalRelics-Fabric-26.3-World.zip"
with ZipFile(fabric_world_bundle, "w", ZIP_DEFLATED) as archive:
    for path in sorted(FABRIC_WORLD.rglob("*")):
        if path.is_file() and path.name != "session.lock":
            archive.write(path, Path("AbyssalRelics-Fabric-26.3-World/saves/AbyssalRelics")
                          / path.relative_to(FABRIC_WORLD))
    archive.write(DIST / "AbyssalRelics-Fabric-Mod.jar",
                  Path("AbyssalRelics-Fabric-26.3-World/mods/AbyssalRelics-Fabric-Mod.jar"))
    archive.write(ROOT / "fabric-mod" / "INSTALL-Fabric-26.3-WORLD.txt",
                  Path("AbyssalRelics-Fabric-26.3-World/INSTALL-THIS-FIRST.txt"))

bundle = DIST / "AbyssalRelics-Complete-Bundle.zip"
with ZipFile(bundle, "w", ZIP_DEFLATED) as archive:
    files = [
        ROOT / "README.md",
        ROOT / "pom.xml",
        ROOT / "src" / "main" / "java" / "dev" / "abyssal" / "relics" / "AbyssalRelicsPlugin.java",
        ROOT / "src" / "main" / "resources" / "plugin.yml",
        ROOT / "src" / "main" / "resources" / "config.yml",
        ROOT / "world" / "README.md",
        DIST / "AbyssalRelics.jar",
        DIST / "AbyssalRelics-World-Datapack.zip",
        DIST / "AbyssalRelics-Paper-26.3-Server-Kit.zip",
        DIST / "AbyssalRelics-Fabric-Mod.jar",
        fabric_bundle,
        fabric_world_bundle,
        ROOT / "fabric-mod" / "README.md",
        ROOT / "fabric-mod" / "INSTALL-Fabric-26.3-WORLD.txt",
        ROOT / "fabric-mod" / "INSTALL-Fabric-26.3.txt",
        ROOT / "fabric-mod" / "build.gradle",
        ROOT / "fabric-mod" / "gradle.properties",
        ROOT / "fabric-mod" / "src" / "main" / "java" / "dev" / "abyssal" / "relics" / "fabric" / "AbyssalRelicsFabric.java",
    ]
    for path in files:
        if path.is_file():
            archive.write(path, Path("AbyssalRelics") / path.relative_to(ROOT if ROOT in path.parents else DIST))
    for path in sorted(WORLD_PACK.rglob("*")):
        if path.is_file():
            archive.write(path, Path("AbyssalRelics/world/datapacks/abyssal_relics") / path.relative_to(WORLD_PACK))

print(f"Created {DIST / 'AbyssalRelics.jar'}")
print(f"Created {DIST / 'AbyssalRelics-World-Datapack.zip'}")
print(f"Created {server_kit}")
print(f"Created {DIST / 'AbyssalRelics-Fabric-Mod.jar'}")
print(f"Created {fabric_bundle}")
print(f"Created {fabric_world_bundle}")
print(f"Created {bundle}")
