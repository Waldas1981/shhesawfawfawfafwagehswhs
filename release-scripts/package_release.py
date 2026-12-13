#!/usr/bin/env python3
"""Build the self-contained release bundle and installable world datapack zip."""
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile
import shutil

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / "dist"
WORLD_PACK = ROOT / "world" / "datapacks" / "abyssal_relics"
PLUGIN_JAR = ROOT / "target" / "AbyssalRelics.jar"
DIST.mkdir(exist_ok=True)

if not PLUGIN_JAR.is_file():
    raise SystemExit("Plugin jar not found. Run `mvn clean package` first.")

shutil.copy2(PLUGIN_JAR, DIST / "AbyssalRelics.jar")

with ZipFile(DIST / "AbyssalRelics-World-Datapack.zip", "w", ZIP_DEFLATED) as archive:
    for path in sorted(WORLD_PACK.rglob("*")):
        if path.is_file():
            archive.write(path, Path("abyssal_relics") / path.relative_to(WORLD_PACK))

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
    ]
    for path in files:
        if path.is_file():
            archive.write(path, Path("AbyssalRelics") / path.relative_to(ROOT if ROOT in path.parents else DIST))
    for path in sorted(WORLD_PACK.rglob("*")):
        if path.is_file():
            archive.write(path, Path("AbyssalRelics/world/datapacks/abyssal_relics") / path.relative_to(WORLD_PACK))

print(f"Created {DIST / 'AbyssalRelics.jar'}")
print(f"Created {DIST / 'AbyssalRelics-World-Datapack.zip'}")
print(f"Created {bundle}")
