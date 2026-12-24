#!/bin/bash
# Uruchamia klienta NeoForge na wirtualnym ekranie: menu glowne, potem wejscie na lokalny serwer. Zrzuty i logi do smoke/.
set -u
V="$1"
T="$2"
ROOT="$PWD"
OUT="$ROOT/smoke"
NEO="$ROOT/nenko-client/nenko-client/neoforge"
MC=$(sed -n 's/^minecraft_version=//p' "$NEO/versions/$T.properties")
[ -n "$MC" ] || MC=$(sed -n 's/^minecraft_version=//p' "$ROOT/nenko-client/nenko-client/versions/$T.properties")
mkdir -p "$OUT" "$NEO/run" server
# 1.20.2 i 1.20.3 buduje NeoGradle w podkatalogu legacy/
GDIR="$NEO"; grep -q '^legacy=true' "$NEO/versions/$T.properties" && GDIR="$NEO/legacy"
export LIBGL_ALWAYS_SOFTWARE=1
# 26.3+ tworzy okno przez SDL: na Xvfb brakuje pasujacego visuala GLX, wiec bierzemy EGL
export SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1
Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 &
export DISPLAY=:99
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:4\nsoundCategory_master:0.0\n' > "$NEO/run/options.txt"

client() { # nazwa, sekundy, dodatkowe argumenty
  (cd "$GDIR" && timeout "$2" gradle runClient -Ptarget="$T" -Pneo_version="$V" $3 > "$OUT/$1.log" 2>&1) &
  PID=$!
  for i in $(seq 1 $(($2 / 20))); do
    sleep 20
    import -window root "$OUT/$1-$i.png" 2>/dev/null
    kill -0 $PID 2>/dev/null || break
  done
  wait $PID
  pkill -f 'net.neoforged.devlaunch' ; pkill -f 'DevLaunch'; pkill -f 'userdevlaunch'; pkill -f 'BootstrapLauncher'; sleep 3
}

# CI nie moze odpytywac prawdziwego backendu (to kosztuje limit Cloudflare): wylaczamy funkcje online tylko w tej kopii
sed -i 's/boolean onlineFeatures = true;/boolean onlineFeatures = false;/' "$ROOT/nenko-client/nenko-client/src/main/java/pl/nenko/client/ClientSettings.java"
grep -q 'onlineFeatures = false;' "$ROOT/nenko-client/nenko-client/src/main/java/pl/nenko/client/ClientSettings.java" || exit 1

client menu 200 ""

URL=$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | python3 -c "import json,sys; print([v['url'] for v in json.load(sys.stdin)['versions'] if v['id']=='$MC'][0])")
curl -s -o server/server.jar "$(curl -s "$URL" | python3 -c "import json,sys; print(json.load(sys.stdin)['downloads']['server']['url'])")"
echo 'eula=true' > server/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\nview-distance=4\nspawn-protection=0\ngamemode=creative\n' > server/server.properties
mkfifo server/in
(cd server && tail -f in | "${SERVER_JAVA:-java}" -Xmx1G -jar server.jar nogui > "$OUT/server.log" 2>&1) &
for i in $(seq 1 40); do grep -q 'Done (' "$OUT/server.log" 2>/dev/null && break; sleep 3; done

# do testu w swiecie wlaczamy wszystkie funkcje, zeby ich kod naprawde sie wykonal
mkdir -p "$NEO/run/config"
for m in armor chat combo containers cps crosshair effects freelook fullbright keystrokes nametag ping reconnect replay saturation tnt waypoints zoom; do echo "$m.enabled=true"; done > "$NEO/run/config/nenkoclient.properties"

client world 220 "-PquickPlay=localhost:25565"

echo '=== koniec logu serwera'
tail -15 "$OUT/server.log"
echo '=== laczenie klienta'
grep -v '^\s*at ' "$OUT/world.log" | grep -i 'connect\|quickplay\|quick play\|/WARN\]\|Stopping' | cut -c1-300 | tail -25

# gdy klient nie wszedl na serwer: wypisz tekst z ostatniego zrzutu ekranu
if ! grep -q 'joined the game' "$OUT/server.log"; then
  echo '=== tekst na ekranie klienta'
  SHOT=$(ls "$OUT"/world-*.png 2>/dev/null | sort -V | tail -1)
  [ -n "$SHOT" ] && convert "$SHOT" -resize 200% "$OUT/ocr.png" && tesseract "$OUT/ocr.png" - 2>/dev/null | grep -v '^\s*$' | head -30
fi

echo '=== problemy w logach klienta'
grep -n -i 'mixin.*\(fail\|error\)\|InvalidInjection\|InjectionError\|Exception\|/ERROR\]\|Crash report\|Nenko' "$OUT"/menu.log "$OUT"/world.log | head -150
echo '=== serwer'
grep -i 'joined\|lost connection' "$OUT/server.log"
