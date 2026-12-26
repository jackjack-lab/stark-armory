#!/bin/sh
# Un server vero e un giocatore vero che ci entra via rete, piu' un secondo giocatore mosso dal server.
# In giocatore singolo gioco e server condividono la memoria: qui no, quindi esce quello che non viene mandato.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run-together run-visual build
rm -rf run-together/world run-visual/screenshots
echo "eula=true" > run-together/eula.txt
printf 'level-type=minecraft\\:flat\nview-distance=6\nsimulation-distance=6\nonline-mode=false\nenforce-secure-profile=false\nserver-ip=127.0.0.1\nserver-port=25599\nspawn-protection=0\ndifficulty=normal\nspawn-monsters=false\n' > run-together/server.properties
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
skipMultiplayerWarning:true
O
rm -f build/together_server.log build/together_client.log
./gradlew together --console=plain > build/together_gradle.log 2>&1
RC=$?
grep -h "TOGETHER" build/together_server.log build/together_client.log | sed 's/^\[\([0-9:]*\)\].*TOGETHER/\1/' | sort
grep -nE '/(ERROR|FATAL)\]|Exception|Caused by' build/together_server.log build/together_client.log | grep -vE 'Narrator|realms|Realms|yggdrasil' | cut -c1-260 | head -30
exit $RC
