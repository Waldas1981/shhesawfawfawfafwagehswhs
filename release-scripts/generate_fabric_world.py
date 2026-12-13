#!/usr/bin/env python3
"""Generate and gracefully stop a Fabric 26.3 server to produce a real save."""
from __future__ import annotations

import base64
import os
import select
import signal
import subprocess
import sys
import time
from collections import deque
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PROJECT = ROOT / "fabric-mod"
WORLD = PROJECT / "world-generation" / "AbyssalRelics"

process = subprocess.Popen(
    ["./gradlew", "--no-daemon", "runServer"],
    cwd=PROJECT,
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.STDOUT,
    text=True,
    bufsize=1,
    start_new_session=True,
)
started_at = time.monotonic()
ready = False
stop_sent = False
recent_lines: deque[str] = deque(maxlen=60)
while process.poll() is None:
    readable = select.select([process.stdout], [], [], 1)[0] if process.stdout else []
    if readable:
        line = process.stdout.readline()
        if line:
            recent_lines.append(line)
            print(line, end="", flush=True)
            if "Done (" in line and not stop_sent:
                ready = True
                # Let the server finish its first tick/save setup, then stop cleanly.
                time.sleep(2)
                try:
                    process.stdin.write("stop\n")
                    process.stdin.flush()
                    stop_sent = True
                except (BrokenPipeError, AttributeError):
                    pass
    if time.monotonic() - started_at > 300:
        print("Timed out waiting for Fabric server startup.", file=sys.stderr)
        break

if process.poll() is None:
    try:
        os.killpg(process.pid, signal.SIGINT)
        process.wait(timeout=45)
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.wait()

if process.stdout:
    remaining = process.stdout.read()
    if remaining:
        recent_lines.extend(remaining.splitlines(keepends=True))
        print(remaining, end="", flush=True)

if not ready or process.returncode != 0:
    encoded = base64.b64encode("".join(recent_lines).encode()).decode()
    for offset in range(0, len(encoded), 2400):
        print(f"::error title=Fabric world-generation log (base64)::LOG64:{encoded[offset:offset + 2400]}")
    if not ready:
        raise SystemExit("Fabric server never reached its ready state; no world was generated.")
    raise SystemExit(f"Fabric server shutdown/build failed with exit code {process.returncode}.")
if not (WORLD / "level.dat").is_file():
    candidates = [str(path) for path in PROJECT.rglob("level.dat")
                  if ".gradle" not in path.parts and "build" not in path.parts]
    raise SystemExit(f"No level.dat in {WORLD}; discovered saves: {candidates}")
if not any(path.is_dir() for path in WORLD.rglob("region")):
    children = [str(path.relative_to(WORLD)) for path in WORLD.rglob("*") if path.is_dir()]
    raise SystemExit(f"No region data in {WORLD}; directories: {children}")
if not (WORLD / "datapacks" / "abyssal_relics" / "pack.mcmeta").is_file():
    raise SystemExit("The Abyssal Relics welcome datapack is missing from the generated save.")

print(f"Generated Fabric world save at {WORLD}")
