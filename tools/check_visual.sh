#!/bin/sh
# Apre il gioco vero (audio impercettibile, non a zero: a zero i suoni non partono e non si possono contare), monta le scene di VisualCheck e salva le schermate in run-visual/screenshots.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run-visual build
rm -rf run-visual/saves/visual run-visual/screenshots
cat > run-visual/options.txt <<'O'
version:3465
onboardAccessibility:false
soundCategory_master:0.001
pauseOnLostFocus:false
tutorialStep:none
renderDistance:6
simulationDistance:6
maxFps:60
guiScale:2
joinedFirstServer:true
O
# righe in piu' per options.txt, per esempio un tasto gia' scelto
[ -z "$STARK_OPTIONS" ] || echo "$STARK_OPTIONS" >> run-visual/options.txt
LOG=build/check_visual.log
timeout "${STARK_TIME:-240}" ./gradlew runVisualCheck --console=plain > "$LOG" 2>&1
grep -nE 'ERROR|Exception|FAILED|Crash' "$LOG" | grep -vE 'Narrator|realms|Realms|yggdrasil' | head -20
ls run-visual/screenshots 2>/dev/null | wc -l
