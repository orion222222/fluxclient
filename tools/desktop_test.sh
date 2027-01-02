#!/bin/bash
# Runs the client as a normal Java program on a virtual screen and lets it test itself. Needs Xvfb, Mesa and ImageMagick.
# This takes minutes instead of the best part of an hour, but it is not the page: browser_test.js checks that one.
cd "$(dirname "$0")/.."
out="$PWD/desktop-test"; log="$out/log.txt"
mkdir -p "$out" workspace/run
printf 'pauseOnLostFocus:false\nonboardAccessibility:false\nrenderDistance:4\nsimulationDistance:5\nmaxFps:60\nskipMultiplayerWarning:true\n' > workspace/run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null
Xvfb :99 -screen 0 1280x720x24 > /dev/null 2>&1 &
sleep 2
: > "$log"; : > "$out/small.txt"
run() {
  (cd workspace && timeout 1500 ./gradlew :target_lwjgl_desktop:eaglercraftDebugRuntime --console=plain --no-daemon) > "$log" 2>&1 &
  game=$!; begun=$SECONDS
}
run; retried=""
shot() {
  import -window root "$out/$1.png" && convert "$out/$1.png" -resize 426x -quality 50 "$out/$1.jpg" && echo "$1:$(base64 -w0 "$out/$1.jpg")" >> "$out/small.txt"
}
seen=0; early=0
while kill -0 $game 2> /dev/null; do
  sleep 2
  # creating the world sometimes stands still on the desktop, the page has not shown that
  if [ -z "$retried" ] && [ $((SECONDS - begun)) -gt 420 ] && ! grep -q 'FLUXUSTEST start' "$log"; then
    echo "no world after 7 minutes, second try"; retried=1
    pkill -f internal.lwjgl.MainClass; wait $game; cp "$log" "$out/first-try.txt"; run
  fi
  n=$(grep -c 'FLUXUSTEST picture' "$log")
  if [ "$n" -gt "$seen" ]; then seen=$n; shot "$(grep -o 'FLUXUSTEST picture .*' "$log" | tail -1 | cut -d' ' -f3 | tr -cd 'a-z')"; fi
  early=$((early+1)); if [ $((early % 90)) = 0 ] && [ $early -le 450 ]; then shot "at$early"; fi
  grep -q 'FLUXUSTEST done' "$log" && break
done
shot end
pkill -f internal.lwjgl.MainClass; pkill Xvfb
grep -o 'FLUXUSTEST .*' "$log" | grep -v ' \(pass\|picture\|screen\) ' | cut -c12-400 > "$out/result.txt"
echo "passed: $(grep -o 'FLUXUSTEST pass .*' "$log" | cut -c17- | sed 's/^run //' | paste -sd, | sed 's/,/, /g')" >> "$out/result.txt"
if ! grep -q 'FLUXUSTEST done' "$log"; then
  echo "THE TEST DID NOT FINISH; last screen: $(grep -o 'FLUXUSTEST screen .*' "$log" | tail -1)" >> "$out/result.txt"
  grep -vE '^(Download|> Task|$)' "$log" | tail -n 25 | cut -c1-220 >> "$out/result.txt"
fi
cat "$out/result.txt"
grep -q 'FLUXUSTEST done' "$log" && ! grep -q '^\(FAIL\|ERROR\)' "$out/result.txt"
