#!/bin/sh
# Esegue tutti i GameTest e mostra solo l'esito.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run-gametest build
rm -rf run-gametest/world run-gametest/gameteststructures-world
echo "eula=true" > run-gametest/eula.txt
printf 'level-type=minecraft\\:flat\n' > run-gametest/server.properties  # il terreno normale si genera troppo lentamente
timeout 420 ./gradlew runGameTestServer --console=plain > build/check_gametest.log 2>&1
RC=$?
grep -nE "tests? (completed|passed|failed)|required tests|failed!|error:|Caused by|Exception:|BUILD" build/check_gametest.log | head -40
exit $RC
