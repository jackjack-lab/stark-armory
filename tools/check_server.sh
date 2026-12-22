#!/bin/sh
# Avvia il server di sviluppo, aspetta "Done", lo spegne e riporta gli errori della mod.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run build
LOG=build/check_server.log
: > "$LOG"
[ -f run/server.properties ] || printf 'level-type=minecraft\\:flat\nview-distance=4\nsimulation-distance=4\nonline-mode=false\nserver-ip=127.0.0.1\n' > run/server.properties
(
  i=0
  while [ $i -lt 100 ] && ! grep -qE 'Done \(|FAILED|Failed to start|You need to agree' "$LOG"; do sleep 1; i=$((i+1)); done
  echo stop
) | ./gradlew runServer --console=plain >> "$LOG" 2>&1
grep -E 'Done \(' "$LOG" && OK=0 || OK=1
grep -nE 'ERROR|Exception|You need to agree' "$LOG" | head -20
[ $OK = 0 ] && echo "SERVER OK" || { echo "SERVER KO"; tail -15 "$LOG"; }
exit $OK
