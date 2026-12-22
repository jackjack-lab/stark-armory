# Roadmap

## Aggiornamento gameplay
- [x] 4. Arrivo separato e armatura parziale
- [x] 3. Richiamo a pezzi in movimento
- [x] 1. Repulsori: mira, carica, sparo
- [x] 6. Slam in picchiata
- [x] 2. House Party: le armature imitano il giocatore
- [x] 5. Nanotecnologia: animazioni e suoni

## Abilità firma Mk1-Mk50
- [ ] Lista in docs/ABILITIES.md e confronto con le abilità presenti
- [ ] Implementazione a gruppi

## Rifacimento modelli e texture (un design per ogni armatura)
Regole: `art/specs/<id>.md` prima del modello, poi `tools/suits/<id>.py`, poi `python tools/render_preview.py <id>` e si guarda l'anteprima.
Il **casco** e' quello originale della tuta (`S.helmet(calotta, maschera)`, sorgenti in `art/original/`): cambia solo colore. Tutto il resto e' unico, con richiami alle armature di Iron Man (reattore ad arco al centro del petto, pettorali, addome a piastre, palmi repulsori).
Texture: 4 pixel per unita', la densita' del casco originale; file 256x256 (mech 512x512), prima erano tutti 512x512.
Le tute non ancora rifatte usano una copia del vecchio modello col proprio id.

- [x] Piloti: Mk3 Falco, Mk24 Menhir, Mk40 Freccia
- [x] Gruppo 1: Mk1, Mk2, Mk4, Mk5, Mk6
- [x] Gruppo 2: Mk7 - Mk11
- [x] Gruppo 3: Mk12 - Mk16
- Caschi: su richiesta la meta destra e specchiata a sinistra (`mirrored` in `tools/suitkit.py`), fianchi uguali, niente riflesso chiaro nell'angolo
- [x] Gruppo 4: Mk17 - Mk21
- Alla fine: foto unica con tutte le tute, numero e soprannome (richiesta dell'utente)
- [x] Gruppo 5: Mk22, Mk23, Mk25, Mk26, Mk27
- [x] Gruppo 6: Mk28 - Mk32
- [x] Gruppo 7: Mk33 - Mk38
- [x] Gruppo 8: Mk39, Mk41 - Mk44
- [x] Gruppo 9: Mk45 - Mk50
- [x] Gruppo 10: Mk85, War Machine Mk I e II, Iron Patriot, Iron Monger
- [x] Gruppo 11: Extremis, Bleeding Edge, Model Prime, Space Armor, Stealth Armor
- [x] Gruppo 12: Thorbuster, Superior Iron Man, Ironheart
