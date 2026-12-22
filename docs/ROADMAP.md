# Roadmap

## Aggiornamento gameplay
- [x] 4. Arrivo separato e armatura parziale
- [x] 3. Richiamo a pezzi in movimento
- [x] 1. Repulsori: mira, carica, sparo
- [x] 6. Slam in picchiata
- [x] 2. House Party: le armature imitano il giocatore
- [x] 5. Nanotecnologia: animazioni e suoni

## Abilità firma Mk1-Mk50
- [x] Lista in docs/ABILITIES.md: tutte le Mk1-Mk50 fatte, nessuna tuta senza abilità (test everyListedSuitHasAbilities)
- [x] House Party senza sovrapposizioni, tuta chiamata che si apre solo dalla schiena e si indossa entrandoci
- [ ] Da provare a mano: multiplayer con due giocatori, volume dei suoni, shader Oculus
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

### Seconda versione: fedele agli originali (22/12/2026)
La prima versione usava motivi inventati ed e' nel tag git `modelli-prima-versione`. I soprannomi sono rimasti quelli della specifica.
- [x] Tutte le 63 tute ridisegnate partendo da film, fumetti e concept art
- [x] Un solo casco per tutte, quello con la V sulla fronte e alla stessa misura (lista `NOT_V` in `tools/suitkit.py`): tolte la maschera a fessura e quella con la griglia
- [x] Niente piedi che sporgono: `render_preview.py` segnala "foot sticks out"
- [x] Confronto, build, GameTest, server, prova nel client con Legione da 16
- [x] Poster `art/preview/_tutte_le_tute.png` (`tools/poster.py`, poi `tools/poster_labels.ps1`)
- Contatti accettati: inguine e coscia destra in corsa (35-37%), canne da spalla e braccio destro nello slam (circa 39%)
