#!/bin/sh
# Esegue tutti i GameTest, in due meta contemporanee, e mostra solo l'esito.
cd "$(dirname "$0")/.." || exit 1
mkdir -p build
for dir in run-gametest run-gametest-b; do
    mkdir -p "$dir"
    rm -rf "$dir/world" "$dir/gameteststructures-world"
    rm -f "$dir/config/starkarmory-common.toml"  # un giro interrotto o precedente puo lasciarci valori di prova
    echo "eula=true" > "$dir/eula.txt"
    printf 'level-type=minecraft\\:flat\n' > "$dir/server.properties"  # il terreno normale si genera troppo lentamente
done
rm -f build/check_gametest_a.log build/check_gametest_b.log
timeout 460 ./gradlew gameTestHalves --console=plain > build/check_gametest_gradle.log 2>&1
RC=$?
cat build/check_gametest_gradle.log build/check_gametest_a.log build/check_gametest_b.log > build/check_gametest.log 2>/dev/null
grep -aE "required tests|failed!|error:|BUILD" build/check_gametest.log | sed 's/.*Reporter\]: //' | cut -c1-500 | sort -u | head -60
exit $RC
