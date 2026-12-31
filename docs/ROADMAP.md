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
- [x] Gruppo 12: Thorbuster, Superior Iron Man

### Seconda versione: fedele agli originali (22/12/2026)
La prima versione usava motivi inventati ed e' nel tag git `modelli-prima-versione`. I soprannomi sono rimasti quelli della specifica.
- [x] Tutte le 63 tute ridisegnate partendo da film, fumetti e concept art
- [x] Un solo casco per tutte, quello con la V sulla fronte e alla stessa misura (lista `NOT_V` in `tools/suitkit.py`): tolte la maschera a fessura e quella con la griglia
- [x] Niente piedi che sporgono: `render_preview.py` segnala "foot sticks out"
- [x] Confronto, build, GameTest, server, prova nel client con Legione da 16
- [x] Poster `art/preview/_tutte_le_tute.png` (`tools/poster.py`, poi `tools/poster_labels.ps1`)
- Contatti accettati: inguine e coscia destra in corsa (35-37%), canne da spalla e braccio destro nello slam (circa 39%)

## Aggiornamento: volo, energia, vestizione, assistente, nemici
Sessioni: A = 3, 11, 4, Hall. B = 6, 7, 8. C = 1, 2, 5, giostra. D = 10, 12. E = 13. A fine sessione: checklist e versione nuova.

### Sessione A
- [x] 3. Sparo dal palmo. Causa: tremolio voluto in `RecallHand`, angoli uguali all'arco in `ActionPoses.reach`, inclinazione del corpo ignorata, palmo calcolato dagli occhi. Il braccio si calcola nello spazio del corpo; luce e colpo partono dallo stesso punto.
- [x] 11. Suoni di volo. Causa: tono legato alla velocita' grezza di ogni tick, volume che salta con lo stato, loop dal volume irregolare. Un controllore per tuta con tre strati smorzati.
- [x] 4. Morte. Teca di casa, poi altra teca libera, poi deposito (`DEPOSIT` in fondo all'enum). Indice delle teche in SavedData. Vale anche con keepInventory.
- [x] 9b. Hall. Causa: pavimento 2 + tuta 30,9 pixel su 32. Ingombro reale, posa propria, scala minima 0,85, teca 3x3 per i mech, galleria di controllo.

### Sessione B
Piano: il reattore vive nei dati del giocatore e ogni consumo passa da `SuitEnergy.xxx(LivingEntity)`; `SuitCapabilities.of` risponde "niente" a tuta spenta, `mounted` dice cosa c'e' addosso. I blocchi reattore si raggruppano con un principale; l'energia arriva a tutto per raggio.
- [x] 6. Reattore nel petto, 4 livelli, 3 potenziamenti, spegnimento al 3% e riavvio al 10%.
- [x] 7. Reattori multiblocco: 4 livelli, forme fino a 5x5x5 (`ReactorShapes` decide, `ReactorGroup` lavora, ogni blocco salva la sua parte).
- [x] 8. Energia senza fili, ripetitore, banco prototipi e gadget.

### Sessione C
Piano: il client vola, il server decide (`FlightControl`: barrel roll, volo libero, boost) e controlla la velocita' (`SpeedGuard`). L'orientamento libero e' un quaternione da cui si leggono i due angoli vanilla piu' il rollio (`Attitude`), cosi' mira, slam e abilita' lo seguono senza altro. Piattaforma nuova al posto del gantry con bracci in cinematica inversa. Giostra con le stesse funzioni delle teche.
- [x] 1. Volo: inerzia ad arco, camera che si inclina, barrel roll, volo libero.
- [x] 2. Boost e stabilizzatori. In piu' (richiesta): getto di fuoco ai propulsori, scia bianca dietro.
- [x] 5. Piattaforma di vestizione 3x3, telaio per la Mk1, niente vestizione a mano per le prime sei tute. Il vecchio gantry resta nei mondi dove c'era, senza ricetta. Alette solo sulle tute nanotech (richiesta).
- [x] 9c. Giostra: sei posti che sono teche vere, 3x3 alta due blocchi.

### Sessione D
Piano: 10 = nuove abilita' `nano_*` sul sistema che c'e' (costi in `suit_abilities`), ruota propria sul tasto X, forme disegnate con `Boxes` e la stessa maschera di formazione delle armi. 12 = VESPER prende il posto dei vecchi assistenti: un solo servizio lato server per i comandi, usato da tablet e tavolo olografico; inviti fra giocatori e autodistruzione passano da li'.
- [x] 10. Nanotecnologia: mega propulsore, scudo blu, pannelli dorsali, assorbi fulmini, arieti, morsa, droni-lama, ruota con i costi.
- [x] 12. VESPER: nome a scelta, battute, tablet con modello girevole e selezione multipla, tavolo olografico 2x2, prestito a un amico, autodistruzione.

### Note per le sessioni dopo
- E: la mod non ha mob ne' boss, vanno creati da zero.

### Sessione E
Piano: 13 = pacchetto `acheron` creato da zero (nella mod non c'erano mob). Mob e boss disegnati a scatole, una fazione sola per `Allegiance`. Tre basi generate solo nei chunk nuovi, i boss si svegliano da una console: niente attacchi alla base. Progressi della storia nei dati del giocatore, merito a chi e' vicino e sullo stesso capitolo.
- [x] 13. Consorzio Acheron: 4 truppe, 3 boss, 3 basi, storia in 6 capitoli con VESPER.

### Ritocchi (0.9)
Piano, nell'ordine 1, 2, 3, 5, 4: 1 = due regimi di volo con modello da aereo. 2 = casco nanotech con le stesse maschere della tuta. 3 = tute nanotech solo come reattore nel petto, pezzi a uso interno, migrazione. 5 = registro dei pezzi con versione, ritorno automatico. 4 = giostra 7x7 a grandezza naturale.
- [x] 1. Volo da caccia: HOVER e VOLO separati, inerzia, planata, aerofreno.
- [x] 2. Casco nanotech: si ritira e ricresce a celle, reversibile, HUD insieme al casco.
- [x] 3. Tute nanotech solo come reattore; reattore aderente al petto (3-bis).
- [x] 5. Recupero dei pezzi: registro con versioni, ritorno da soli, richiamo dal tablet.
- [x] 4. Giostra 7x7 a grandezza naturale, conversione delle vecchie.

### Ordini in chat (1.0)
- [x] L'assistente si chiama JARVIS e ascolta la chat, in italiano e in inglese, con tutti gli ordini del tablet. Ogni giocatore ha il suo.

## Aggiornamento 1.1: turbo, freno, reattori, occhiali, piattaforma, giostra

### Sessione A
- [x] 1. Blocco reattore. Cause: il blocco che smetteva di guidare una forma mandava dati vuoti, ignorati dal client, e continuava a disegnarla; il clic veniva sempre preso dalle informazioni. Ora si piazza senza Shift, gli strati incompleti restano singoli, impulso e messaggio alla fusione, dati vicino al mirino.
- [x] 2. Fonte di energia: la regola c'era gia' per la tuta indossata, mancava per le nanotech lasciate sole (usavano una batteria a parte, riempita dal reattore). HUD con REATTORE o BATTERIA e percentuale.
- [x] 3. Propulsori. Causa: le fiamme delle mani nascevano sempre, senza guardare i pezzi. Ora ogni ugello, suono e posa dipende dai pezzi montati.
- [x] 4. Turbo. Causa: la traiettoria poteva solo ruotare verso lo sguardo, tanto piu' piano quanto piu' si andava veloci; invertire richiedeva da 5 a 18 secondi. Ora da 1,2 a 2,5.
- [x] 5. Camera in virata: fino a 65 gradi, come il corpo. Prima si vedeva solo il 35% di 50 gradi, e contava solo la rotazione. Nuova schermata opzioni con cursore da 0 a 150%.

### Sessione B
- [x] 6. Freno d'emergenza: S in turbo, da 0,8 a 1,5 secondi, piu' lungo con i soli stivali.
- [x] 7. Reattore da petto: il livello 4 si ricarica da solo, gli altri fino al 25%; simbolo nell'HUD; le nanotech si potenziano al livello 4 con il Prisma.
- [x] Missioni di JARVIS tolte su richiesta: restano basi, truppe e boss, che pagano la prima vittoria (`Feat`).
- [x] 8. Occhiali dell'assistente (Curios): slot dedicato, elenco con ologramma, CTRL+rotella, clic centrale per chiamare o dare ordini. Gli occhiali di analisi gia' costruiti diventano questi.
- [x] 8-bis. Nome dell'assistente: predefinito in un solo punto (config `assistant.defaultName`, altrimenti la lingua), scelto da ogni giocatore, dentro nomi di oggetti, manuale, schermate e comandi.

### Sessione C
- [x] 9. Piattaforma modulare: file fino a 3x15, bracci su binari, cambio al volo, "vai alla piattaforma", nomi.
- [x] 10. Giostra modulare: da 1x3 a 9x9, alta 3-9, un piano ogni tre blocchi con elevatore, posti calcolati dall'ingombro delle tute, conversione delle 7x7.

## Correzioni 1.8: spinta, fiamme, tasto unibeam, nomi, mech
- [x] 3. Mega propulsore. Causa: non aveva una spinta sua, ma volava con la formula del volo normale, che ruotava la traiettoria di pochi gradi a tick e con lui era ridotta al 35%: 6 secondi per invertire, scivolando di lato a 46 blocchi al secondo. S era solo l'aerofreno. Ora c'e' una sola funzione di spinta: 1,5 s per 90 gradi, 3 s per 180. Provato su tutte le nanotech (Mk50, Mk85, Bleeding Edge).
- [x] 1. Fuoco davanti agli occhi. Cause: i punti di emissione giravano attorno al bacino mentre la camera resta all'altezza di chi sta in piedi, quindi guardando un po' in basso il corpo era davanti; in una virata il corpo si raddrizzava e le fiamme gia' nate tenevano la vecchia velocita'; la scia di prima della virata finiva davanti. Il ritardo di un tick era gia' compensato. Misurato nel gioco (`STARK_GALLERY=flames`): da un massimo di 226 particelle in vista a zero in ogni manovra in avanti.
- [x] 2. Unibeam da G (tasto di Curios) a C. Chi ha ancora G salvato in `options.txt` viene spostato una volta sola, al primo avvio; il segno e' `keys.unibeamMoved` in `starkarmory-client.toml`. Va fatto a caricamento finito: prima Forge non ha ancora letto i tasti delle mod. Provato con tre avvii veri (`STARK_OPTIONS=... STARK_GALLERY=keys`): G al primo avvio diventa C, G rimesso dal giocatore resta, un altro tasto resta.
- [x] 4. Nomi: tute e reattori nanotech mostrano solo il nome del design ("Mosaico", "Reattore Linfa" / "Sap Reactor"). ID invariati. La guida cita le tute per nome, con il collegamento alla pagina; in chat "mark 42" e "bleeding edge" si capiscono ancora.
- [x] 5. Mech: ogni clic del pilota finiva sul suo mech (gli occhi sono dentro il suo ingombro e Minecraft esclude la cavalcatura solo da fuori). Ora punta quello che ha davanti: scava, usa casse e blocchi, colpisce. Corretti anche: scavo 5 volte piu' lento perche' chi cavalca "non tocca terra", clic sinistro da 0,2 danni, fame e veleno del pilota che consumavano la macchina, bolle che finivano sott'acqua. Provato col mouse vero su tutti e quattro (`STARK_GALLERY=mech`).
- [x] 6. Gli attacchi speciali dei mech spaccano il terreno: colpo a terra, raffica di pugni, braccio-razzo, micromissili, nova.

## 1.9 e 2.0: nome, armi di naniti, fuoco

- [x] Nome mostrato "Stark Solution", logo proprio (`tools/logo/`), ID interno invariato.
- [x] Lama nanotech ad arco e cubetti solo sulle armi; vestizione come prima, su richiesta.
- [x] Fuoco dei propulsori come getto unico; misurato in prima persona con `STARK_GALLERY=flames`.

## 2.1: teche e caduta

- [x] Vetro che si alza e si abbassa per ogni tuta che esce o entra; entrata lenta, un pezzo alla volta per quelle a pezzi.
- [x] Pezzi fermi davanti alla teca. Causa: urtavano il vetro e sotto 1,5 blocchi il controllo dei blocchi non scattava mai, quindi aspettavano i 140 tick del tempo massimo.
- [x] Caduta a pancia in giu' con la velocita' conservata; tuta a pezzi che raggiunge chi cade.
- [x] `gametest/Showreel` e `VisualCheck`: scene filmate a 30 fotogrammi con la telecamera libera (solo sviluppo, fuori dal jar).
- [x] Camminata dei mech (`entity/MechGait`, `client/render/MechWalk`): ciclo legato ai blocchi percorsi. La vecchia animazione "walk" non partiva mai con un pilota a bordo.

## 2.2
- Fatto: vetro delle teche, capsula che manda fuori un pezzo alla volta, passo dei mech, suono che segue il volo, ingresso nella tuta camminando.
- Timbro dei propulsori: rifatto nella 2.3.

## 2.3
- Fatto: repulsori a due mani con cariche separate (`AbilityState.handStart`, `RepulsorShotPacket`), rombo sintetizzato su un profilo misurato (`tools/check_loops.py`: basso forte, fiamma ferma e brillante fino a 10 kHz; medi sopra il basso = aspirapolvere, acuti assenti e folate lente = vento); braccia impegnate senza fiamma (`ActionPose.takes`, `Thrusters.freeing`) e volo al 70% in mira; `tools/check_loops.py` ne controlla il timbro.

## 2.4 - 2.8: Consorzio Acheron, 50 miglioramenti
Regole: niente attacchi a casa del giocatore, niente comparse fuori dalle basi, niente missioni. Le basi gia' generate restano com'erano; una a meta' fra zone vecchie e nuove si completa col vecchio progetto (`Piece` senza versione = progetto vecchio).
- [x] 2.4 Nemici svegli: allarme, vista, pattuglie, ricerca, riparo, aggiramento, scarto, mira anticipata, contraerea, tecnico, luce dei ricognitori, torrette a scomparsa (`AcheronAlertTests`, scena `guards`).
- [x] 2.5 Truppe nuove (scudiero, tiratore, incursore, mortaista, segugio, disturbatore, caposquadra), gradi, difficolta', boss, Castellano.
  Progetto 2.5: `AcheronSoldier` diventa la base della fanteria (`burst`, `reach`, `fire`, `flanks`). SHIELD para il 85% dei colpi frontali finche' non attacca, l'unibeam passa. SNIPER linea laser sincronizzata per 30 tick, poi colpo istantaneo da 10. RAIDER vola e insegue. MORTAR colpi ad arco con cerchio (3 blocchi). HOUND macchina veloce che salta. JAMMER macchina fissa: in allarme toglie energia alle tute entro 14 blocchi. CAPTAIN: chi gli sta entro 12 blocchi fa +25% e subisce -20%. Gradi 0-2 con texture proprie. Difficolta' al primo allarme: vita x (1 + 0,15 per boss battuto + 0,25 per ogni altro giocatore). CASTELLAN: boss dell'avamposto, la console lo sveglia e da' `Feat.OUTPOST`. Fonditrice: un quarto della sala si allaga di metallo. Stormo: due piloni (JAMMER con padrone). Revisore: ombre con un colpo di vita. Ingresso e morte propri per ogni boss. Il tesserino arriva con le porte, nella 2.6.
- [x] 2.6 (richiesta) Getto dei propulsori sull'acqua: in hover anelli che si allargano, in volo veloce una scia alta di spruzzi come un jet radente.
- [x] 2.6 Pattern per muri (zoccolo, pilastri, fasce, finestre, cornice) e tetti (parapetto, falde, gradoni, lucernari), blocchi nuovi, porte, stanze a caso, arredi, biomi, luci d'allarme, laser, condotti; avamposto nuovo.
- [x] 2.7 Fabbrica nuova (`FactoryPlan`): sala del boss con vasche, valvole e console dov'erano, tutto il resto intorno. Progetto 3 in `BasePlan`.
- [x] 2.8 Le 24 voci della nota di idee: voce e scansione dell'assistente, mech in orbita, deposito, banco, tasto B, colpi pesanti dei boss.
- [x] 2.9 Piattaforma nuova, stazione sottomarina, premi, trofei, occhiali.
- [x] 3.0 Controllo di tutta la mod, e una spiegazione per ogni cosa.
- [x] 3.1 Unibeam da terra, visore nelle basi, voci rifatte. Mech sospeso: `SuitShellEntity.aroundPilot` (dalla 2.2) lo disegnava alla posizione del pilota, 1,1 blocchi sopra i piedi; la 2.8 aveva corretto solo i propulsori rimasti accesi.
- [x] 3.2 Nomi vecchi tolti da cartelle, classi, testi e file della mod; ID `starkarmory` invariato. Provata su copie di due mondi veri con `tools/scan_world.py`: niente perso.
- [x] 3.3 Mondo di prova vero (`tools/run_real.mjs`), effetti con le shader.
- [x] 3.4 Le 52 idee per le shader: luci che si muovono, acqua, colpi, meteo, visore, materiali, opzioni "Effetti...". Getti come un jet in postbruciatore (guida passo passo dell'utente): stati hover, volo, carica, turbo, mega, freno; valori in `plumes/*.json`; prove con Photon e Complementary. Numeri delle Mark in cifre, brina fuori dalla tuta.
- [x] 3.4 Boom sonico, tute lucide con Photon, vetro delle teche trasparente con il riflesso di chi sta davanti. Pubblicata il 28/12/2026.
- [x] 3.5 Con le shader il casco è dello stesso metallo della tuta; un teletrasporto breve in volo non lascia velocità né boom sonico. Pubblicata il 28/12/2026.
- [x] 3.7 Lista delle tute dentro la tuta con X; in Altrove "Chiamale tutte qui" e "Rimandale tutte a casa"; House Party senza nucleo; fuoco delle basi con Photon. Pubblicata il 28/12/2026.
- [x] 3.8 Niente più armature duplicate dopo House Party; la tuta indossata resta addosso con "tutte a casa"; da lontano le tute tornano fuori dalla vista; stazione di riparazione con 4 slot; armature più resistenti. Pubblicata il 28/12/2026.
- [x] 3.9 Niente quadrati neri attorno al reattore, al drone e agli stabilizzatori con Photon. Pubblicata il 28/12/2026.
- [x] 4.0 Le tute in volo dicono chi è il padrone (OwnableEntity); niente righe di altri colori ai bordi tra le piastre. Pubblicata il 28/12/2026.
- [x] 4.1 Cambiando mondo restano vivi reattore, impianti e volo (`Provider.invalidate` rinnova il suo LazyOptional: Forge richiama `reviveCaps` sullo stesso giocatore); `TravelTests`.
- [x] 3.6 Con Photon niente più dischi neri davanti ai palmi carichi; unibeam e laser si vedono come raggio. Pubblicata il 28/12/2026.
- [x] 3.4 Villa sulla scogliera (originale), foto e video con le shader.
