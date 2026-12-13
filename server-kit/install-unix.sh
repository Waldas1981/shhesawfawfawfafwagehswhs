#!/bin/sh
set -eu

API='https://fill.papermc.io/v3/projects/paper/versions/26.3/builds'
USER_AGENT='AbyssalRelics/1.2.0 (https://github.com/Waldas1981/shhesawfawfawfafwagehswhs)'
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
SERVER="$ROOT/server"
PAYLOAD="$ROOT/payload"

printf '\n=== Abyssal Relics | Paper 26.3 installer ===\n'
if ! command -v java >/dev/null 2>&1; then
  echo 'Java was not found. Install a 64-bit Java 25 runtime, then run this installer again.' >&2
  exit 1
fi
JAVA_VERSION=$(java -version 2>&1 | head -n 1)
printf '%s\n' "$JAVA_VERSION"
printf '%s' "$JAVA_VERSION" | grep -Eq 'version "25([.]|"|[+])' || {
  echo 'This server needs Java 25. Install Java 25, then run this installer again.' >&2
  exit 1
}
command -v curl >/dev/null 2>&1 || { echo 'curl is required. Install curl and try again.' >&2; exit 1; }
command -v python3 >/dev/null 2>&1 || { echo 'Python 3 is required to read PaperMC build metadata. Install Python 3 and try again.' >&2; exit 1; }
[ ! -e "$SERVER" ] || {
  echo "A folder already exists at '$SERVER'. To protect your files, this installer will not overwrite it. Rename or move that folder first, then try again." >&2
  exit 1
}
[ -f "$PAYLOAD/AbyssalRelics.jar" ] && [ -f "$PAYLOAD/abyssal_relics/pack.mcmeta" ] || {
  echo 'The installer payload is incomplete. Re-extract the entire server-kit ZIP before running this installer.' >&2
  exit 1
}

printf 'Finding latest stable Paper 26.3 build...\n'
BUILD_DATA=$(python3 - "$API" "$USER_AGENT" <<'PY'
import json, sys, urllib.request
request = urllib.request.Request(sys.argv[1], headers={"User-Agent": sys.argv[2], "Accept": "application/json"})
with urllib.request.urlopen(request, timeout=30) as response:
    builds = json.load(response)
stable = [build for build in builds if build.get("channel") == "STABLE"]
if not stable:
    raise SystemExit("PaperMC has no stable 26.3 build available.")
build = max(stable, key=lambda item: item["id"])
download = build["downloads"]["server:default"]
print(f'{build["id"]}\t{download["url"]}\t{download["checksums"]["sha256"]}')
PY
)
BUILD_ID=$(printf '%s' "$BUILD_DATA" | cut -f1)
DOWNLOAD_URL=$(printf '%s' "$BUILD_DATA" | cut -f2)
EXPECTED_SHA=$(printf '%s' "$BUILD_DATA" | cut -f3)
[ -n "$BUILD_ID" ] && [ -n "$DOWNLOAD_URL" ] && [ -n "$EXPECTED_SHA" ] || {
  echo 'PaperMC did not return a usable download and SHA-256 checksum.' >&2
  exit 1
}

TMP_JAR=$(mktemp "${TMPDIR:-/tmp}/abyssal-paper.XXXXXX")
trap 'rm -f "$TMP_JAR"' EXIT HUP INT TERM
printf 'Downloading Paper 26.3 build %s...\n' "$BUILD_ID"
curl --fail --location --retry 3 --user-agent "$USER_AGENT" "$DOWNLOAD_URL" --output "$TMP_JAR"
if command -v sha256sum >/dev/null 2>&1; then
  ACTUAL_SHA=$(sha256sum "$TMP_JAR" | cut -d ' ' -f1)
else
  ACTUAL_SHA=$(shasum -a 256 "$TMP_JAR" | cut -d ' ' -f1)
fi
if [ "$(printf '%s' "$ACTUAL_SHA" | tr '[:upper:]' '[:lower:]')" != "$(printf '%s' "$EXPECTED_SHA" | tr '[:upper:]' '[:lower:]')" ]; then
  echo 'The Paper download checksum did not match. The server folder has not been changed.' >&2
  exit 1
fi
mkdir -p "$SERVER/plugins" "$SERVER/world/datapacks/abyssal_relics"
mv "$TMP_JAR" "$SERVER/paper.jar"
cp "$PAYLOAD/AbyssalRelics.jar" "$SERVER/plugins/AbyssalRelics.jar"
cp -R "$PAYLOAD/abyssal_relics/." "$SERVER/world/datapacks/abyssal_relics/"

cat > "$SERVER/eula.txt" <<'EOF'
# Minecraft EULA: set to true only after reading and accepting https://aka.ms/MinecraftEULA
# The installer asks for your consent before changing this setting.
eula=false
EOF
cat > "$SERVER/server.properties" <<'EOF'
# Abyssal Relics — Paper 26.3 starter settings
level-name=world
gamemode=survival
difficulty=normal
hardcore=false
pvp=true
online-mode=true
server-port=25565
max-players=10
view-distance=8
simulation-distance=6
spawn-protection=16
motd=\u00A75Abyssal Relics \u00A78| \u00A7dPaper 26.3
EOF
cat > "$SERVER/start-unix.sh" <<'EOF'
#!/bin/sh
set -eu
cd "$(dirname "$0")"
if ! grep -Eiq '^eula=true' eula.txt; then
  echo 'EULA not accepted. Read https://aka.ms/MinecraftEULA and set eula=true in eula.txt only if you agree.'
  exit 1
fi
exec java -Xms1G -Xmx2G -jar paper.jar --nogui
EOF
chmod +x "$SERVER/start-unix.sh"

printf '\nPaper 26.3 build %s downloaded and verified. Plugin and world datapack installed.\n' "$BUILD_ID"
printf 'Installed server: %s\n' "$SERVER"
printf 'Have you read and do you agree to the Minecraft EULA at https://aka.ms/MinecraftEULA? Type Y to accept, or press Enter to leave the server stopped: '
read -r ANSWER || ANSWER=''
case "$ANSWER" in
  y|Y|yes|YES|Yes)
    printf '\neula=true\n' > "$SERVER/eula.txt"
    printf '\nEULA acceptance saved. Start your server with: cd "%s" && ./start-unix.sh\n' "$SERVER"
    ;;
  *)
    printf '\nServer is safely stopped. If you later accept the EULA, edit server/eula.txt and change eula=false to eula=true.\n'
    ;;
esac
