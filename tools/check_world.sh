#!/bin/sh
# Un mondo normale, nuovo ogni volta: le quattro basi Acheron si trovano, si generano e hanno i loro difensori.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run-world build
echo "eula=true" > run-world/eula.txt
printf 'level-name=world-%s\nlevel-type=minecraft\\:normal\nlevel-seed=%s\nview-distance=4\nsimulation-distance=4\nonline-mode=false\nserver-ip=127.0.0.1\nserver-port=25599\nmax-tick-time=-1\n' "$(date +%s)" "${SEED:-starkarmory}" > run-world/server.properties
LOG=build/check_world.log
: > "$LOG"
wait_for() { i=0; while [ $i -lt "$2" ] && [ "$(grep -cE "$1" "$LOG")" -lt "${3:-1}" ]; do sleep 1; i=$((i+1)); done; }
(
  wait_for "Done \\(|FAILED" 90
  n=0
  for base in outpost factory platform station; do
    n=$((n+1))
    echo "locate structure starkarmory:acheron_$base"
    wait_for 'nearest starkarmory|Could not find' 40 $n
    at=$(grep -E "nearest starkarmory:acheron_$base" "$LOG" | sed -E 's/.*\[(-?[0-9]+), [^,]*, (-?[0-9]+)\].*/\1 \2/')
    x=${at% *}; z=${at#* }
    [ -n "$x" ] && echo "forceload add $((x-64)) $((z-48)) $((x+79)) $((z+63))"
  done
  sleep 30
  for kind in soldier technician scout turret sniper hound captain jammer; do echo "execute if entity @e[type=starkarmory:acheron_$kind]"; done
  sleep 2
  echo stop
) | ./gradlew runWorldServer --console=plain >> "$LOG" 2>&1
grep -E 'nearest starkarmory|Could not find|Test (passed|failed)|Marked' "$LOG" | cut -c1-170
grep -nE 'ERROR|Exception|far chunk' "$LOG" | head -10
