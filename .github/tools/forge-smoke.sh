#!/bin/bash
# Gotowy jar Forge w prawdziwej instalacji gry (portablemc): menu, potem wejscie na lokalny serwer.
set -u
FORGE="$1"   # np. 1.21.4-54.1.22
MC="${FORGE%%-*}"
JAVA_BIN="$2"
ROOT="$PWD"
OUT="$ROOT/smoke/$MC"
RUN="$ROOT/run-$MC"
rm -rf server; pkill Xvfb; pkill -f server.jar; sleep 3
mkdir -p "$OUT" "$RUN/mods" "$RUN/config" server
# bez wczesnego okna Forge (zawiesza sie w Xvfb)
echo 'earlyWindowControl=false' > "$RUN/config/fml.toml"
cp "$ROOT"/nenko-client/nenko-client/forge/build/libs/*.jar "$RUN/mods/"
export LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1
Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 &
export DISPLAY=:99
pip install --quiet --break-system-packages portablemc==4.4.1
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:4\nsoundCategory_master:0.0\n' > "$RUN/options.txt"
: > "$RUN/config/nenkoclient.properties"
for m in armor chat combo containers cps crosshair effects freelook fullbright keystrokes nametag ping reconnect replay saturation tnt waypoints zoom; do echo "$m.enabled=true"; done >> "$RUN/config/nenkoclient.properties"

URL=$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | python3 -c "import json,sys; print([v['url'] for v in json.load(sys.stdin)['versions'] if v['id']=='$MC'][0])")
curl -s -o server/server.jar "$(curl -s "$URL" | python3 -c "import json,sys; print(json.load(sys.stdin)['downloads']['server']['url'])")"
echo 'eula=true' > server/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\nview-distance=4\nspawn-protection=0\ngamemode=creative\nwhite-list=false\nenforce-whitelist=false\n' > server/server.properties
mkfifo server/in
(cd server && tail -f in | "$JAVA_BIN" -Xmx1G -jar server.jar nogui > "$OUT/server.log" 2>&1) &
for i in $(seq 1 40); do grep -q 'Done (' "$OUT/server.log" 2>/dev/null && break; sleep 3; done

portablemc --main-dir "$ROOT/mc" --work-dir "$RUN" start -u Dev --jvm "$JAVA_BIN" -s localhost -p 25565 "forge:$FORGE" > "$OUT/client.log" 2>&1 &
PID=$!
for i in $(seq 1 24); do
  kill -0 $PID 2>/dev/null || echo "klient zakonczyl sie po $((i*20-20)) s"
  sleep 20
  import -window root "$OUT/shot-$i.png" 2>/dev/null
  grep -q 'joined the game' "$OUT/server.log" && { sleep 60; grep -q 'CIREPLAY tick' "$RUN/logs/latest.log" || { echo '=== brak tickow w swiecie: watki klienta'; for J in $(pgrep -x java); do ps -o args= -p $J | grep -q 'forge' || continue; ps -o args= -p $J | grep -q 'server.jar' && continue; "$(dirname "$JAVA_BIN")/jstack" $J 2>&1 | awk '/^"(main|Render thread)/{p=1} /^$/{p=0} p' | head -50; done; }; for w in $(seq 1 48); do grep -q 'CIREPLAY saved' "$RUN/logs/latest.log" && break; sleep 5; done; echo 'kick Dev' > server/in; for w in $(seq 1 30); do grep -q 'CIREPLAY playing=true' "$RUN/logs/latest.log" && break; sleep 5; done; sleep 5; import -window root "$OUT/replay.png" 2>/dev/null; break; }
  kill -0 $PID 2>/dev/null || break
done
if ! grep -q 'joined the game' "$OUT/server.log"; then
  if ! kill -0 $PID 2>/dev/null; then
    wait $PID; echo "klient sam sie zakonczyl, kod wyjscia $?"
    echo '=== wyjatki przy starcie Z modem'
    JAVA_TOOL_OPTIONS="-Xlog:exceptions=info:file=$OUT/exceptions.log -Dmixin.debug.verbose=true" timeout 90 portablemc --main-dir "$ROOT/mc" --work-dir "$RUN" start -u Dev --jvm "$JAVA_BIN" "forge:$FORGE" > "$OUT/verbose.log" 2>&1
    grep '^\[[0-9]' "$OUT/verbose.log" | tail -15 | cut -c1-250
    grep "\[exceptions\] Exception <a" "$OUT/exceptions.log" | grep -v 'ClassNotFound\|NoSuchMethod\|NoSuchField\|LinkageError' | tail -15 | cut -c1-300
    echo '=== proba kontrolna: ten sam Forge BEZ moda'
    mv "$RUN/mods" "$RUN/mods.off"; mkdir "$RUN/mods"
    timeout 90 portablemc --main-dir "$ROOT/mc" --work-dir "$RUN" start -u Dev --jvm "$JAVA_BIN" "forge:$FORGE" > "$OUT/control.log" 2>&1
    echo "kontrola: kod wyjscia $? (124 = dzialal az do limitu czasu)"
    grep '^\[[0-9]' "$OUT/control.log" | tail -8 | cut -c1-200
    rmdir "$RUN/mods" 2>/dev/null; mv "$RUN/mods.off" "$RUN/mods"
  fi
  echo '=== watki zawieszonego klienta'
  for J in $(pgrep -x java); do
    ps -o args= -p $J | grep -q 'GradleDaemon\|GradleWorker\|GradleWrapper\|-jar server.jar' && continue
    ps -o args= -p $J | cut -c1-600
    "$(dirname "$JAVA_BIN")/jstack" $J 2>&1 | awk '/^"(main|Render thread|modloading)/{p=1} /^$/{p=0} p' | head -80
  done
fi
kill $PID 2>/dev/null; pkill -f 'fmlclient|ForgeBootstrap|bootstraplauncher|cpw.mods'

echo '=== log klienta'
grep -v '^\s*at ' "$OUT/client.log" | grep -i 'nenko\|/ERROR\]\|/FATAL\]\|Exception\|Caused by\|Mixin apply\|InvalidInjection\|Loading errors\|error:' | grep -vi 'narrator\|flite\|openal\|soundsystem' | cut -c1-300 | head -60
if ! grep -q 'joined the game' "$OUT/server.log"; then
  echo '=== koniec logu klienta'; tail -40 "$OUT/client.log" | cut -c1-300
  echo '=== latest.log'; tail -60 "$RUN/logs/latest.log" | cut -c1-250
  ls -la "$RUN" "$RUN/logs" "$RUN/crash-reports" 2>/dev/null
  head -60 "$RUN"/crash-reports/* "$RUN"/hs_err* 2>/dev/null | cut -c1-250
  cp "$RUN"/logs/*.log "$OUT/" 2>/dev/null
  echo '=== tekst na ekranie klienta'
  SHOT=$(ls "$OUT"/shot-*.png 2>/dev/null | sort -V | tail -1)
  [ -n "$SHOT" ] && convert "$SHOT" -resize 200% "$OUT/ocr.png" && tesseract "$OUT/ocr.png" - 2>/dev/null | grep -v '^\s*$' | head -30
  exit 1
fi
echo 'DOLACZYL do serwera'
echo '=== replay'
grep -h 'CIREPLAY\|Replay: nie\|neither a singleplayer' "$RUN/logs/latest.log" | sed 's/^.*]: //' | sort | uniq -c | cut -c1-200
if ! grep -q 'CIREPLAY playing=true' "$RUN/logs/latest.log"; then
  echo '=== log od zapisu replaya'
  grep 'CIREPLAY' "$RUN/logs/latest.log" | tail -8 | cut -c1-200
  echo '--- koniec latest.log'; grep -v '^\s*at ' "$RUN/logs/latest.log" | tail -25 | cut -c1-250
  sed -n '/CIREPLAY saved/,$p' "$RUN/logs/latest.log" | grep -v 'CIREPLAY playing' | cut -c1-300 | head -90
fi
echo "BLEDY_PAKIETOW=$(grep -c 'blad odtwarzania pakietu' "$RUN/logs/latest.log")"
grep -A2 'blad odtwarzania\|Replay: ' "$RUN/logs/latest.log" | grep -v '^\s*at ' | head -30
rc=0
for need in 'CIREPLAY hud rysuje' 'CIREPLAY swiat rysuje' 'CIREPLAY playing=true'; do
  grep -q "$need" "$RUN/logs/latest.log" || { echo "BRAK: $need"; rc=1; }
done
# po wejsciu na serwer klient nie moze sie wysypac
! grep -q 'Crash report\|---- Minecraft Crash' "$OUT/client.log" && exit $rc
