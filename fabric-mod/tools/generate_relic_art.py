#!/usr/bin/env python3
"""Generate transparent 32x32 pixel-art icons for relic weapons and cores."""
from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/abyssal_relics"
SIZE = 32

WEAPONS = {
    "stormcaller": ((18, 79, 140), (54, 202, 255), (225, 250, 255), (255, 219, 87), (12, 23, 48)),
    "frostbite": ((64, 113, 178), (135, 220, 255), (239, 255, 255), (179, 236, 255), (18, 42, 79)),
    "emberfall": ((145, 35, 20), (244, 94, 30), (255, 220, 95), (255, 144, 36), (54, 18, 23)),
    "tidebreaker": ((15, 81, 91), (33, 202, 190), (190, 255, 239), (63, 154, 202), (10, 37, 54)),
    "earthshatter": ((76, 73, 66), (142, 170, 100), (233, 221, 157), (190, 120, 48), (37, 38, 33)),
    "voidwalker": ((47, 24, 88), (136, 69, 224), (234, 190, 255), (65, 226, 219), (18, 11, 37)),
    "abyssal_archon": ((75, 31, 112), (185, 97, 255), (255, 243, 209), (255, 188, 87), (26, 14, 48)),
}

CORES = {
    "storm_core": ((14, 66, 123), (44, 176, 244), (218, 250, 255), (255, 230, 118)),
    "frost_core": ((44, 90, 151), (106, 189, 255), (239, 255, 255), (177, 232, 255)),
    "ember_core": ((121, 28, 19), (241, 81, 26), (255, 211, 88), (255, 139, 38)),
    "tide_core": ((11, 72, 86), (26, 174, 173), (191, 255, 240), (57, 139, 194)),
    "earth_core": ((61, 66, 46), (126, 151, 80), (225, 225, 156), (190, 125, 52)),
    "void_core": ((30, 16, 57), (112, 46, 184), (228, 185, 255), (61, 218, 218)),
}

class Canvas:
    def __init__(self) -> None:
        self.pixels = [[(0, 0, 0, 0) for _ in range(SIZE)] for _ in range(SIZE)]

    def put(self, x: int, y: int, color: tuple[int, int, int], alpha: int = 255) -> None:
        if 0 <= x < SIZE and 0 <= y < SIZE:
            self.pixels[y][x] = (*color, alpha)

    def disk(self, x: int, y: int, radius: int, color: tuple[int, int, int], alpha: int = 255) -> None:
        for yy in range(y - radius, y + radius + 1):
            for xx in range(x - radius, x + radius + 1):
                if (xx - x) ** 2 + (yy - y) ** 2 <= radius * radius + 1:
                    self.put(xx, yy, color, alpha)

    def line(self, start: tuple[int, int], end: tuple[int, int], color: tuple[int, int, int], width: int = 1) -> None:
        x0, y0 = start
        x1, y1 = end
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx - dy
        while True:
            self.disk(x0, y0, max(0, width - 1), color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x0 += sx
            if e2 < dx:
                err += dx
                y0 += sy

    def polygon(self, points: list[tuple[int, int]], color: tuple[int, int, int]) -> None:
        min_y = max(0, min(y for _, y in points))
        max_y = min(SIZE - 1, max(y for _, y in points))
        min_x = max(0, min(x for x, _ in points))
        max_x = min(SIZE - 1, max(x for x, _ in points))
        for y in range(min_y, max_y + 1):
            for x in range(min_x, max_x + 1):
                inside = False
                j = len(points) - 1
                for i, (xi, yi) in enumerate(points):
                    xj, yj = points[j]
                    if ((yi > y) != (yj > y)) and x < (xj - xi) * (y - yi) / ((yj - yi) or 1) + xi:
                        inside = not inside
                    j = i
                if inside:
                    self.put(x, y, color)

    def save(self, path: Path) -> None:
        raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in self.pixels)
        def chunk(name: bytes, data: bytes) -> bytes:
            body = name + data
            return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
        png = (b"\x89PNG\r\n\x1a\n"
               + chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0))
               + chunk(b"IDAT", zlib.compress(raw, 9))
               + chunk(b"IEND", b""))
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(png)


def draw_sword(name: str, palette: tuple[tuple[int, int, int], ...]) -> Canvas:
    dark, body, shine, accent, outline = palette
    c = Canvas()
    # Faint, angular arcane aura behind the silhouette.
    for x, y in ((4, 8), (7, 5), (26, 23), (23, 27), (3, 17), (28, 13)):
        c.put(x, y, accent, 105)
    # Distinct silhouettes: heavy stone hammer, crescent void blade, and ornate Archon.
    if name == "earthshatter":
        c.line((11, 26), (21, 7), outline, 3)
        c.line((11, 26), (21, 7), accent, 1)
        c.polygon([(15, 4), (27, 5), (29, 14), (24, 19), (13, 16)], outline)
        c.polygon([(17, 6), (25, 7), (26, 13), (22, 16), (15, 14)], body)
        c.line((17, 8), (24, 9), shine, 1)
        c.line((21, 11), (23, 14), accent, 1)
        c.line((8, 25), (14, 29), outline, 2)
        c.line((9, 25), (13, 28), (156, 102, 48), 1)
        c.put(20, 11, shine)
    elif name == "voidwalker":
        # Curved crescent blade and an obsidian haft.
        c.line((10, 25), (20, 14), outline, 3)
        c.line((10, 25), (20, 14), accent, 1)
        c.polygon([(18, 16), (20, 8), (28, 3), (26, 11), (23, 17), (19, 20)], outline)
        c.polygon([(20, 15), (22, 9), (26, 6), (25, 11), (22, 16)], body)
        c.line((22, 13), (26, 8), shine, 1)
        c.line((8, 22), (15, 28), outline, 2)
        c.line((9, 22), (14, 27), accent, 1)
        c.put(21, 16, shine)
    else:
        # Blade, guard, wrapped grip, pommel. Archon is wider and doubled with gold edging.
        c.line((7, 25), (24, 6), outline, 5 if name == "abyssal_archon" else 4)
        c.line((7, 25), (24, 6), dark, 3)
        c.line((8, 23), (23, 7), body, 2)
        c.line((9, 22), (22, 8), shine, 1)
        c.line((19, 8), (25, 3), outline, 2)
        c.line((20, 8), (24, 4), accent, 1)
        c.line((10, 17), (17, 24), outline, 3)
        c.line((11, 17), (16, 23), accent, 1)
        c.line((8, 22), (4, 27), outline, 3)
        c.line((8, 22), (5, 26), dark, 1)
        c.put(6, 28, accent)
        c.put(12, 18, shine)
        # Inlaid rune down the blade.
        for x, y in ((14, 17), (16, 15), (18, 13), (20, 11)):
            c.put(x, y, accent)
        if name == "stormcaller":
            c.line((17, 14), (20, 12), (255, 255, 225), 1)
            c.put(18, 13, (255, 255, 255))
        elif name == "frostbite":
            c.line((17, 14), (14, 12), shine, 1)
            c.line((17, 14), (19, 17), shine, 1)
            c.put(17, 14, (255, 255, 255))
        elif name == "emberfall":
            c.put(15, 16, (255, 237, 131))
            c.put(18, 13, (255, 237, 131))
            c.put(20, 10, (255, 237, 131))
        elif name == "tidebreaker":
            c.line((12, 19), (16, 15), (129, 245, 228), 1)
            c.put(14, 17, (221, 255, 250))
        elif name == "abyssal_archon":
            c.line((9, 23), (24, 8), accent, 1)
            c.put(17, 15, (255, 255, 240))
            c.put(16, 14, (255, 255, 240))
            c.put(18, 16, (255, 255, 240))
            c.put(12, 19, (255, 230, 165))
    # Four pixel glints frame the weapon without muddying the transparent silhouette.
    c.put(25, 18, shine)
    c.put(5, 10, accent)
    c.put(28, 20, shine)
    return c


def draw_core(name: str, palette: tuple[tuple[int, int, int], ...]) -> Canvas:
    deep, body, shine, accent = palette
    c = Canvas()
    # Soft scattered glints around a faceted, outlined crystal.
    for x, y in ((6, 7), (25, 6), (27, 23), (5, 24), (16, 3), (28, 15)):
        c.put(x, y, accent, 130)
    silhouette = [(16, 3), (24, 7), (28, 14), (24, 23), (16, 28), (8, 23), (4, 14), (8, 7)]
    c.polygon(silhouette, (13, 14, 27))
    c.polygon([(16, 5), (22, 8), (26, 14), (22, 21), (16, 26), (10, 21), (6, 14), (10, 8)], deep)
    c.polygon([(16, 7), (21, 9), (23, 14), (16, 22), (9, 14), (11, 9)], body)
    c.polygon([(16, 7), (21, 9), (16, 14), (11, 9)], shine)
    c.line((8, 14), (16, 23), accent, 1)
    c.line((24, 14), (16, 23), deep, 1)
    c.put(15, 12, (255, 255, 255))
    c.put(16, 11, shine)
    c.put(19, 14, accent)
    if name == "storm_core":
        c.line((17, 12), (14, 16), (255, 255, 255), 1)
        c.line((14, 16), (18, 16), (255, 255, 255), 1)
        c.line((18, 16), (15, 20), (255, 255, 255), 1)
    elif name == "frost_core":
        c.line((16, 11), (16, 20), (255, 255, 255), 1)
        c.line((12, 13), (20, 18), (255, 255, 255), 1)
        c.line((20, 13), (12, 18), (255, 255, 255), 1)
    elif name == "ember_core":
        c.line((16, 20), (13, 15), (255, 181, 49), 1)
        c.line((13, 15), (17, 12), (255, 243, 166), 1)
        c.line((17, 12), (19, 16), (255, 181, 49), 1)
    elif name == "tide_core":
        c.line((11, 16), (15, 14), shine, 1)
        c.line((15, 14), (19, 16), shine, 1)
        c.line((19, 16), (22, 14), shine, 1)
        c.put(13, 19, (235, 255, 250))
    elif name == "earth_core":
        c.polygon([(11, 16), (15, 12), (19, 14), (20, 19), (14, 20)], accent)
        c.line((12, 17), (18, 14), shine, 1)
    else:
        c.disk(16, 16, 3, (21, 11, 43))
        c.put(15, 15, shine)
        c.put(17, 17, accent)
    return c


def write_model(path: str, handheld: bool) -> None:
    model = {
        "parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated",
        "textures": {"layer0": f"abyssal_relics:item/{path}"},
    }
    model_path = ROOT / "models" / "item" / f"{path}.json"
    model_path.parent.mkdir(parents=True, exist_ok=True)
    import json
    model_path.write_text(json.dumps(model, indent=2) + "\n")
    item_path = ROOT / "items" / f"{path}.json"
    item_path.parent.mkdir(parents=True, exist_ok=True)
    item_path.write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"abyssal_relics:item/{path}"}}, indent=2) + "\n")


def main() -> None:
    for name, palette in WEAPONS.items():
        draw_sword(name, palette).save(ROOT / "textures/item" / f"{name}.png")
        write_model(name, handheld=True)
    for name, palette in CORES.items():
        draw_core(name, palette).save(ROOT / "textures/item" / f"{name}.png")
        write_model(name, handheld=False)


if __name__ == "__main__":
    main()
