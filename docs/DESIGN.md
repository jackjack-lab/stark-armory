# Stark Solution: note di progetto

Fino alla 1.8 si chiamava Stark Armory. Dalla 3.2 anche il codice usa il nome nuovo (`com.starksolution`, `StarkSolution`, `starksolution-N.jar`) e l'assistente sta in `assistant/`. `starkarmory` resta l'ID della mod, quindi anche il nome delle cartelle in `assets/` e `data/` e del file di config: Minecraft lo scrive nei mondi, e cambiarlo farebbe sparire tute e blocchi gia' costruiti.

> Il progetto è stato ricostruito il 22/12/2026 decompilando `starkarmory-0.1.0.jar` (Vineflower, nomi ufficiali).
> Il DESIGN.md originale non era nel jar: questo documento riparte dal codice.

## Regole generali
- Forge 1.20.1, GeckoLib 4. Il server decide, i client mostrano.
- Soglie, tempi e danni stanno in `CommonConfig`; le statistiche delle tute in `data/starkarmory/suit_stats`.

## Pezzi (`recall/SuitPiece`)
- Otto pezzi (`SuitPiece.BODY`): casco, torace, 2 braccia, 2 gambali, 2 stivali.
- I guanti non sono pezzi a sé: viaggiano con il braccio (`carries`) ed esistono da soli solo come armi lanciate.
- I pezzi montati sono una bitmask nell'NBT dell'oggetto (`SuitAssembly`, tag `Assembly`). Nessun tag = tutto montato.

## Funzioni (`suit/SuitCapabilities`)
- È l'unico punto che decide cosa si può fare con i pezzi montati. Volo, armi e HUD chiedono qui.
- Il volo si somma: stivali 35%, gambali +25%, torace +25%, tuta completa 100%.
- Pezzi di tute diverse non si sommano: comanda il torace, poi stivali, gambali, casco.
- Senza torace ogni pezzo usa la propria riserva (tag `Reserve`), che si ricarica dal reattore.
- Se in volo si perdono i pezzi necessari c'è 1 s di sbandamento (`flightGrace`), poi il volo si spegne.

## Aggancio in movimento (`entity/SuitPieceEntity.dock`)
- La sterzata avviene nel sistema di riferimento di chi indossa la tuta: velocità del pezzo = velocità del
  giocatore + un margine che cresce nel tempo. La velocità viene dalla differenza di posizione tra i tick.
- Il controllo è sul segmento percorso nel tick, quindi un pezzo veloce non può saltare il bersaglio.
- Entro circa 3 blocchi il pezzo segue il corpo e si chiude in 4-6 tick.
- Bloccato da un ostacolo per 10 tick lo attraversa; dopo 160 tick si aggancia comunque.

## Repulsori (`Ability.aimed`)
- Tenere R = mira e carica; clic = sparo (`RepulsorFirePacket`); rilasciare R = annulla senza costi.
- La carica la misura il server dall'inizio della mira: il client manda solo "ho cliccato".
- Potenza dal 30% al 100% in 16 tick (`repulsor` in config), per ogni mano. Spara la mano carica da più tempo; la sua carica riparte, le braccia restano tese.
- Con la mano in mira i clic non arrivano a Minecraft (`ClientAbilities.takeClicks` e `blockVanillaClicks`).
- Se è montato solo il braccio sinistro si usa quello.

## Controlli di volo (`flight/FlightControl`, `FlightModel`, `client/flight/FreeFlight`)
- Il client muove la tuta con `FlightModel.step`; il server usa le stesse velocità in `SpeedGuard` e riporta indietro chi va oltre (mai il proprietario di un mondo singolo).
- `FlightRegime` separa HOVER (sotto 7 blocchi/s, sempre dritto) e VOLO (sopra 10 in avanti). Client e server ne hanno uno a testa con le stesse regole; salire, arretrare o scivolare di lato resta HOVER.
- Spinta: c'e' una sola funzione, `FlightModel.thrust`, per volo normale, turbo, mega propulsore e scatto della Mk40. Cambiano solo i tre numeri di `Drive` (velocita' massima, spinta, perdita laterale), scelti da `FlightModel.drive`. Nessun altro punto deve toccare la velocita' in volo.
- `thrust` divide la velocita' in parte lungo lo sguardo e parte laterale. La prima cresce verso la massima, con controspinta `boostCounter` (3 volte) finche' e' opposta; la seconda cala a ogni tick: `flightSlip*` 8-12% in volo normale, `boostSlip*` 12-20% in turbo, `megaThrusterSlip` 9% col mega propulsore. Senza tasti la parte laterale diventa velocita' in avanti (planata) e quella opposta si spegne. Picchiata e salita danno e tolgono velocita'; il limite accorcia la velocita' senza cambiarne la direzione.
- Tempi di inversione: `boostTurnAgile`-`boostTurnHeavy` in turbo, `megaThrusterTurn` (60 tick) col mega propulsore; in volo normale vengono dall'accelerazione della tuta. `agility` viene da accelerazione, `HEAVY`/`LIGHTWEIGHT` e stabilizzatori.
- Invertire passa da fermi: `FlightRegime` resta in VOLO per 15 tick dopo che la velocita' e' stata opposta allo sguardo, sul server e sul client.
- Spinte che non passano da `thrust`, e perche': HOVER (`FlightModel.step`, insegue un punto), quota massima, abilita' che danno un colpo solo (scatti, salti, schivate), pilotaggio remoto e Legione, che muovono un'armatura e non il giocatore.
- Freno: S a velocita' normale e' l'aerofreno; in turbo, col mega propulsore (che si ritira) o sopra `FlightControl.EMERGENCY` volte la normale e' la frenata d'emergenza (stato BRAKE, `FlightModel.brake`), decisa dal server con `BrakeInputPacket`. Spinta costante: `brakeTicksAgile`-`brakeTicksHeavy` tick dalla massima, piu' `brakeMissing` per ogni propulsore che manca. S vince su CTRL. Effetti in `BrakeEffects`, solo sul client.
- Volo libero e schivate solo in VOLO: il server azzera il rollio 15 tick (+5 di margine) dopo il ritorno in HOVER.
- `Attitude` = imbardata, beccheggio, rollio. Nel volo libero l'orientamento vero è un quaternione, i tre angoli si leggono da lì: `getLookAngle` resta giusto e mira, slam e abilità non sanno nulla del volo libero.
- Inclinazione in virata (`BodyLean.targetRoll`): cresce con velocita' per strettezza della curva, 25 gradi circa in quelle dolci, tetto 65. Corpo e camera usano lo stesso numero; la camera lo moltiplica per `cameraBank` (0-150%, schermata `OptionsScreen`). In HOVER e' zero.
- `BodyLean.world` è l'unica formula per l'assetto del corpo: la usano modello, propulsori e `ArmAim`.
- Boost: `BoostPhase` OFF, CHARGING, ON, decisa dal server. Velocità in `boost_speed` di ogni tuta, tetto in config.
- Stabilizzatori: `suit/Stabilizers`, 13 tute con il bonus nel boost. Alette visibili solo su quelle di nanotecnologia, disegnate da `StabilizerLayer`.
- `Thrusters.of` dice quali ugelli ci sono (mani, piedi, schiena), letto da `SuitCapabilities`: fiamme, particelle e suoni chiedono solo a lui. `Stance` decide la posa: BALANCE (solo stivali), STEADY (stivali e gambali), FULL (torace e braccia). Le armature da sole hanno sempre tutto.
- Fiamme: `Jet.of` elenca gli ugelli sul corpo (stivali, schiena, mani, con braccia e gambe in avanti nella frenata), `BodyFrame` li porta nel mondo. `ThrusterFlame` resta legata al suo ugello e ricalcola il posto a ogni fotogramma da `FlightVisuals.frame`: niente velocita' propria, quindi niente fuoco davanti quando la tuta cambia velocita'.
- Prima persona (`BodyFrame.inside`): la camera resta all'altezza degli occhi di chi sta in piedi, ma il corpo in volo e' disteso. La testa del corpo va portata alla camera, e l'inclinazione segue lo sguardo di questo istante (`BodyLean.aimed`), non quello di qualche tick fa. Nessuna fiamma viene nascosta: davanti non ce ne sono.
- In VOLO il corpo non si raddrizza mai sotto meta' inclinazione (`LEAST_TILT`), nemmeno andando all'indietro in una virata: la spinta e' comunque in avanti.
- Scia (`ThrusterWake`): resta ferma nell'aria. L'unica cosa che non si disegna e' la propria scia di prima di una virata, davanti ai propri occhi, mentre si spinge in avanti; in HOVER, all'indietro e in frenata si vede tutto.

## Vestizione (`dressing/`, `suit/PlatformSuits`)
- `PlatformSuits.needs`: le sei tute che si montano solo a macchina. Lo slot le rifiuta (`canEquip`), clic destro e distributori pure; per toglierle a mano il gioco le vede come vincolate (`getEnchantmentLevel`), senza incantesimo vero.
- `DressingPlan`: stesso piano su server e client da pochi numeri (modo, pezzi, imbardata). Il server sposta il pezzo quando il braccio tocca, il client disegna. `ArmMotion` calcola gomito e polso in cinematica inversa con segmenti telescopici.
- `Fitter`: sposta un pezzo tra rastrelliera e corpo. Quello che resta addosso a metà segue le regole delle tute parziali.
- Fila (`PlatformRow`, proprieta' `row` del blocco): fino a 5 piattaforme in linea. Chi sta con chi e' scritto nei blocchi, quindi server e client leggono lo stesso; una piattaforma si aggiunge quando la posi o, nei mondi vecchi, al primo caricamento. Lavora la prima della fila (`leader`); energia, nome e armature sono di tutte, ogni piattaforma tiene un'armatura.
- Bracci: `carriage()` e' il punto tra i sei bracci, all'altezza del pilota lungo la fila, mai oltre i binari. Se il pilota si gira i passi non ancora iniziati cambiano braccio (`DressingPlan.assign`). La piattaforma non muove mai il pilota e non chiede di stare fermi: parte anche su chi cammina (`platformRowWalk`), dopo un tempo piu' lungo di un attraversamento. Se corre `platformRunRate`; se esce si fermano e un `Goal` ricorda cosa stavano facendo.
- Cambio al volo (`Mode.SWAP`): per ogni parte prima via il vecchio, poi su il nuovo. Senza posti liberi il vecchio aspetta in `outgoing`.
- `Platforms` = quelle caricate, `PlatformBook` (file `starkarmory_platforms`) = tutte, per scegliere dove mandare. `Order.PLATFORM` passa da `PlatformDelivery`: volo se qualcuno puo' vederlo, altrimenti l'armatura e' gia' li'. Stato `ArmoryState.PLATFORM`; i pezzi si riprendono solo dalla rastrelliera, mai dalla copia.
- Una tuta che ha bisogno della piattaforma, se chiamata, vola a quella libera più vicina.

## Recupero dei pezzi (`armory/LostPieces`, `PieceBook`)
- Ogni pezzo non nanotech ha `PieceId` e `PieceVersion`, messi la prima volta che un giocatore lo porta, lo lascia cadere o lo mette in una teca. `PieceBook` (file `starkarmory_pieces`) tiene proprietario, posto, copia e versione.
- La tuta conta per l'`ArmoryRecord`; di una tuta mai registrata è padrone chi ha avuto il pezzo per primo, e i pezzi vanno insieme per modello.
- Posti: HELD, GROUND, FLYING, CHEST, SAFE. Partono da soli solo GROUND dopo `lostPiecesSeconds`, e FLYING senza più un volo (server caduto).
- Pezzo raggiungibile: si prende l'oggetto vero. Altrimenti si usa la copia con versione +1, senza caricare chunk; quella vecchia si cancella appena ricompare a terra, in mano, in una cassa aperta o in una teca.
- `GatherDelivery` fa vedere il ritorno (raduno, chiusura, partenza) o aggancia i pezzi a chi indossa il resto. `LostPieces.home` è l'unico arrivo: riunisce anche i pezzi già nel deposito. Le tute che non volano vanno sempre nel deposito.
- Un pezzo tolto dal mondo da qualcosa che non è un giocatore (tramoggia, altra mod) conta come perso e torna.

## Giostra (`carousel/`, `block/Carousel*Block`, `CarouselBlockEntity`)
- Moduli (`carousel_module`) in un rettangolo da 1x3 a 9x9 e una colonna di montanti (`carousel_post`) su ogni angolo, altezza 3-9. `CarouselAssembly` cerca il rettangolo più grande e lo trasforma in una macchina sola; `ReactorShapes.split` (quello dei reattori, con lato massimo 9) dice cosa resta quando si toglie un modulo.
- Il blocco nell'angolo più basso (`carousel_core`) tiene misura, posizione e rotazione. I posti sono `HallOfArmorBlockEntity` come le teche: nei moduli al piano terra, nei blocchi invisibili (`carousel_space_seat`) ai piani sopra. Richiamo, ricarica, registrazione e ritorno funzionano senza codice in più.
- `CarouselPlan`: percorso e posti per ogni misura. Il numero dei posti non è scritto da nessuna parte: è il più grande con cui nessuna tuta ne tocca un'altra in nessun momento. `SUITS` sono i due ingombri veri (larga e sottile, stretta e profonda); la scena `carousel` li confronta con i modelli e scrive "CAROUSEL too large" se uno nuovo non ci sta.
- Quadrata: cerchio. Rettangolare: binario ad angoli tondi. Profonda 1-2: fila, l'ultima scende nel pavimento. Più piani su un binario: un posto dietro resta libero e fa da pozzo; ogni passo tutte scendono di un piano, chi è in fondo rientra dall'alto. Più piani in fila: chi scende riappare al piano sotto.
- `ClippedBuffers` taglia le tute all'altezza di pavimento e soffitto, così quella che scende non si vede nella stanza sotto.
- A ogni cambio di forma le tute escono e rientrano per numero di posto (`CarouselAssembly.rebuild`); quelle senza posto vanno nel deposito del proprietario, la casa di quelle fuori si sposta con il posto.
- `CarouselBlock` (`carousel_large`, 7x7x4) e `OldCarouselBlock` (`carousel`, 3x3) sono le versioni vecchie: si convertono appena caricate. L'oggetto `starkarmory:carousel` ne piazza una 7x7 già pronta.
- `carouselSpeed` nel config. `SquareBlock`: base comune delle macchine 3x3.

## Forme dei naniti (`ability/impl/Nano*`, `client/render/NanoShapesLayer`, `client/ability/NanoFields`)
- `ModAbilities.nanoForms(suit)`: tutte le secondarie `nano_*` delle tute nanotech. Costi e danni in `data/starkarmory/suit_abilities/<tuta>.json`, il resto in config `nanotech`.
- Lo scudo segna i danni presi sul pezzo del petto (`NanoShield`), cosi' le crepe si vedono da tutti. Assorbire tutto annulla l'attacco; se il colpo e' piu' grande del campo, il resto passa in `LivingHurtEvent`.
- Cio' che sta addosso e' un layer coi colori della tuta e la maschera `nano/plate_front`; cio' che sta intorno (campo, lame, raggi) si disegna nel mondo e si vede anche in prima persona.

## Slam in picchiata (`flight/DiveSlam`)
- Scatta con tuta completa, in volo, sguardo oltre 50° in basso e discesa sopra la soglia (`diveSlam` in config).
- Conta la velocità dell'ultimo tick intero in aria (`MotionTracker.airVelocity`): quello dell'impatto è tronco.
- Un raggio lungo la velocità avvia la posa 5 tick prima. Se il pilota risale, tutto si annulla.
- Lo stato resta valido 3 tick: il client può spegnere il volo un attimo prima che il server veda il suolo.
- Danno, raggio e spinta crescono con la velocità fino a un tetto. I blocchi restano intatti se `breaksBlocks` è falso.
- Lo slam da caduta libera resta in `SuperheroLanding`; `landingTicks` impedisce la doppia attivazione.

## Legione (`flight/SuitMotion`, `entity/ai/LegionMimic`)
- Il server calcola per il giocatore un `SuitMotionState` (movimento) e un'azione (AIM, UNIBEAM); spari e raggi sono contatori.
- Ogni armatura nota il cambiamento e lo ripete dopo 2-8 tick. Il suo stato è un dato sincronizzato: viaggia solo quando cambia.
- Pose identiche per costruzione: `SuitShellRenderer` fa passare uno scheletro umanoide invisibile dallo stesso
  `HumanoidModelMixin` del giocatore e copia le rotazioni sulle ossa della tuta. Anche inclinazione, rollio e propulsori sono comuni.
- In volo: V da otto, le altre formano una seconda V più alta. Ogni armatura insegue la velocità del proprio posto, virate comprese.
- A terra: semicerchi alle spalle. Senza pavimento restano in volo; oltre 14 blocchi decollano per raggiungere il giocatore.
- Bersaglio: quello sotto il mirino, altrimenti l'ostile più vicino a ciascuna, altrimenti il punto mirato.
- Dopo 40 tick senza attacchi del giocatore scelgono da sole i nemici, restando in formazione (artigli e martelli possono staccarsi).
- Con 16 armature il server di prova sta a circa 12 ms per tick.

## Reattori nanotech (`suit/NanoReactors`)
- Vale per ogni tuta con `DeployType.NANO`. L'oggetto è `NanoReactorItem` (`nano_reactor_<tuta>`); i quattro pezzi restano registrati ma compaiono solo sul corpo, nella teca o sulla sentinella.
- I pezzi stanno sempre in un posto solo: `ChestReactor.pieces` (compressa), gli slot (formata), un `SuitShellEntity` (sentinella), una teca. `ChestReactor.out()` = tuta fuori: il reattore non si toglie e non si cambia.
- Quando il reattore non è nel petto di nessuno, la sua energia e i potenziamenti viaggiano sul pezzo del torace (tag `NanoReactor`): chi sposta i quattro pezzi sposta anche il reattore. `pack`/`unpack` passano da oggetto a pezzi.
- Ogni ritorno passa da `Homecoming`, che chiede prima a `NanoReactors.absorb`. Proprietario assente: la copia resta nel registro come STOWED e rientra al suo ritorno. Un pezzo perso si ricostruisce da `ChestReactor.seen`.
- Slot bloccati: maledizione del legame finta (`SuitArmorItem.getEnchantmentLevel`), più `SlotMixin` e `ServerGamePacketMixin` per la creativa.
- `NanoMigration`: pezzo con tag `NanoMade` fuori posto = si cancella; senza tag = di prima dei reattori, diventa un reattore. Le casse si convertono quando qualcuno le apre. I pezzi mancanti nascono distrutti e un ritardatario prende il loro posto.
- Livello del reattore: `passive.reactor_level` in `suit_abilities/<tuta>.json` (3 se manca). `nanotech.nanoRebuiltAt`: quota di integrità a cui un pezzo distrutto torna a proteggere.
- `ChestReactorLayer`: da solo parte 0,25 px dentro la pelle (o la giacca) e sporge 0,9; le pareti seguono il contorno della texture. Durante la formazione va al posto del bone `reactor` della tuta, che resta nascosto finché il torace non è finito.

## Nanotecnologia (`recall/NanoTiming`, `client/render/NanoFront`)
- Casco nanotech: `NanoFormation.helmet` tiene un solo numero (0 chiuso, 1 nel colletto) che insegue lo stato dell'oggetto, quindi si inverte dove si trova. Usa l'ultimo tratto delle maschere di vestizione (`NanoFront.Way.HELMET`); l'HUD si scopre con lo stesso numero (`HudState.cover`).
- `tools/gen_nano_masks.py` scrive per ogni texel della tuta QUANDO arrivano i naniti (rosso = vestizione, verde = svestizione,
  blu = tono della cella). Il percorso è reattore, petto, braccia e gambe, mani e piedi, elmo; le celle sono irregolari.
- `NanoFront` ne ricava 24 maschere di vestizione e 16 di svestizione: bordo luminoso, strato grezzo scuro, placche finali.
  Sono texture normali (32 riciclate), nessuno shader: compatibile con Oculus.
- La svestizione non è la formazione al contrario: le placche si sciolgono e tornano al reattore in rivoli di velocità diversa.
- Il server aggancia ogni pezzo quando il fronte lo raggiunge, quindi le funzioni arrivano insieme all'immagine.
- Durate in config: `nanotech.formTicks` 32, `meltTicks` 20, `weaponTicks` 7. I numeri di `NanoTiming` e dello script vanno cambiati insieme.
- Prima persona: `FirstPersonArm` disegna la tuta sul braccio (tutte le tute); durante la formazione le braccia si alzano.
- Lama, scudo e cannone (`NanoWeaponLayer`) crescono dalla mano con lo stesso effetto.
- `tools/gen_sounds.py` sintetizza i suoni a strati, 3 varianti ciascuno, picco 0,8.

## Tute chiamate (`entity/SuitShellEntity`, `client/render/NanoBack`)

- La tuta atterra dando la schiena al giocatore, resta ferma e si apre solo dietro; entrandoci si chiude e si indossa.
- `entity/ai/Spacing` tiene separate le tute della Legione, a terra e in volo.

## Pilotaggio senza limiti (Mk47, `protocol/RemotePilot`)

- `ChunkMapMixin` e `TrackedEntityMixin` mandano al pilota il mondo attorno alla tuta; `LevelRendererMixin` lo disegna lì.
- `RemoteView.holdBody` tiene fermo il corpo finché il suo terreno non è caricato, altrimenti cadrebbe nel vuoto.

## Mech e naniti

- Mk44: ogni braccio ha una sua resistenza (`arm_health`); rotto o lanciato non si usa e non si disegna.
- Mk50 (`suit/NaniteReserve`): le forme attive prendono in prestito i naniti, martello, cannone e riparazioni li consumano.

## Sparo dal palmo (`ability/ArmAim`, `flight/BodyLean`)

- La posa del braccio si calcola nello spazio del corpo, con inclinazione e rollio: vale da fermi, in corsa e in volo.
- `ArmAim.palm` e' l'unico punto da cui partono luce e colpo; se un muro copre il palmo si spara dagli occhi.

## Suoni di volo (`flight/FlightMix`, `client/flight/FlightSoundController`)

- Un solo controllore per tuta. I tre strati (spinta, turbina, vento) partono una volta e poi cambiano solo volume e tono.
- `FlightMix` lavora su velocita' e spinta smorzate; una virata piega il tono al massimo del 2%.
- Al massimo 4 tute vicine oltre alla propria. File da `tools/gen_sounds.py`, controllati da `tools/check_loops.py`.

## Caduta libera (`flight/FreeFall`)

- Il server decide lo stato `FALL` e lo manda a tutti; il client del giocatore tiene la velocita' (`FlightModel.fall`), l'inclinazione viene da `BodyLean`.
- `AssemblyDelivery.untilImpact` misura quanto manca a terra: se chi chiama sta cadendo, vetro, partenze e inseguimento si regolano su quel tempo.

## Ritorno delle tute (`armory/Homecoming`, `DeathReturn`, `SuitDeposit`)

- Unica strada per una tuta senza nessuno dentro: teca di casa, altra teca libera del proprietario, deposito. Mai a terra.
- `ArmorySavedData` conosce tutte le teche, anche nei chunk scarichi: la tuta viene prenotata e compare quando il chunk si carica.
- Decide sempre il registro: una tuta schierata rimasta indietro si toglie da sola quando il suo chunk si carica.
- Il server controlla proprietario e tablet a ogni richiesta (`protocol/DepositTerminal`).

## Teche (`client/render/block/SuitFit`, `block/MechCaseBlock`)

- `SuitFit` misura i vertici del modello, centra, riduce a 0,85 (uguale per tutte, cosi' le teste combaciano) e accosta le braccia al corpo.
- Mani del mech: gli occhi del pilota stanno dentro l'ingombro della macchina, quindi per il solo pilota il mech non e' puntabile (`MechEntity.isPickable`), e il server rifiuta comunque i danni che vengono da lui. Il tasto sinistro scava come un attrezzo di ferro (`dig_speed` passivo in `suit_abilities`, 8 se manca; 40 FE a blocco) e sui mob e' `mech_punch`, con la sua energia e la sua pausa. Fame, veleno e wither restano al pilota.
- Terreno (`MechRubble`): gli attacchi speciali dei mech rompono blocchi solo con un giocatore ai comandi, mai blocchi con contenuto, piu' duri di `mechs.terrainHardness` o in zone protette (passa da `BlockEvent.BreakEvent`). Si spegne con `mechs.breakTerrain`. Pugno normale e atterraggi non rompono niente.
- Vetro: sta in `HallOfArmorBlockEntity` (`openGlass`, `doorOpen`), si disegna in `CaseGlass`, non e' nel modello del blocco. Chi passa lo tiene aperto a ogni tick; si chiude da solo 8 tick dopo. Le giostre non ne hanno (`hasGlass`).
- `recall/CaseDoor` e' l'unica via di entrata e uscita: tute intere (`SuitShellEntity.leaveCase`, `enterStep`), pezzi (`AssemblyDelivery.through`, `ReturnDelivery.throughTheFront`), pezzi persi (`GatherDelivery.enter`). Dentro la teca tuta e pezzi si disegnano alla misura della teca.
- La teca per mech e' di 27 blocchi: la tuta sta nel blocco centrale del pavimento, l'energia entra da qualunque lato.

## Energia (`energy/ChestReactor`, `SuitPowerHandler`, `ReactorGroup`, `WirelessGrid`)
- Da dove viene l'energia (`SuitEnergy.source`, scritta nell'HUD come REATTORE o BATTERIA):
  - tuta indossata con reattore nel petto: solo il reattore, anche quando e' vuoto; la batteria non viene mai toccata;
  - tuta indossata senza reattore: la batteria nel petto della tuta; senza pezzo del petto, le piccole riserve degli altri pezzi;
  - tuta da sola (Sentry, Legione, richiamo, pilotaggio remoto): la sua batteria, attraverso `ShellPower`;
  - nanotech: reattore e tuta sono la stessa riserva. Da sola consuma il reattore nel petto del proprietario, e la batteria non viene riempita;
  - mech: il reattore del mech.
- Autoricarica (`ChestReactor.regenerate`): livelli 1-3 fino a `selfChargeLimit`; il livello 4 fino al pieno, in circa 3 minuti qualunque sia la capacita'. In uso ne resta `selfChargeBusy`; in turbo, o per 12 secondi dopo un colpo da `selfChargeHeavy` FE, produce al massimo meta' di quanto spende. Un reattore nanotech segue il suo livello, che il Prisma alza a 4 (`NanoReactors.upgrade`) e che viaggia nel tag `NanoReactor`.
- La batteria si ricarica nella Hall e nella giostra, o addosso a `batteryTopUp` FE al secondo presi dal reattore.
- Chi consuma o riceve energia da un giocatore usa `SuitEnergy.xxx(LivingEntity)`: sceglie da solo tra mech guidato, reattore nel petto e batteria della tuta.
- `SuitCapabilities.of` risponde "niente" a tuta spenta. Per sapere cosa c'e' addosso si usano `mounted` e `wornSuit`.
- Un gruppo di reattori vive solo in memoria: ogni blocco salva la sua parte uguale, quindi chunk scaricati e blocchi rotti non perdono e non duplicano.
- `ReactorShapes` taglia il mucchio guardando solo le posizioni: prima il volume piu' grande, poi il piu' compatto, poi l'angolo piu' basso. Uno strato spesso un blocco che non copre ancora tutto il lato su cui poggia resta a blocchi singoli.
- Solo il primo blocco (`Lead`) disegna la forma e manda misure, capacita', ricarica e carica; gli altri mandano solo chi e'. `StarkBlockEntity.onDataPacket` legge anche i pacchetti vuoti: il gioco li consegna come null, e saltarli lasciava accese le forme vecchie.
- `ArcReactorBlockEntity.accepts` dice quali oggetti fanno qualcosa al reattore: tutto il resto, blocchi compresi, si comporta come sempre.
- Per ricevere energia senza fili basta implementare `WirelessReceiver` e iscriversi a `WirelessGrid`.

## JARVIS (`assistant/AssistantOrders`, `assistant/AssistantChat`, `recall/SuitOffers`, `recall/Lending`)
- Tablet e tavolo mandano solo `AssistantOrderPacket`. `AssistantOrders.give` e' l'unico punto che decide: ricontrolla dispositivo, proprietario e stato di ogni tuta.
- `protocol/Deploy.near` porta fuori una tuta sulle sue gambe, da teca, copia o altra dimensione; lo usa anche la House Party.
- `ArmoryRecord.lentTo` dice a chi e' prestata: la tuta segue lui (`leaderId`), ma resta alleata del proprietario. Tornare a casa, finire in deposito o distruggersi chiude il prestito.
- `Lending` impedisce di tenersi una tuta prestata: pezzo tolto, buttato, morte e uscita la rimandano a casa. Chi esce la lascia prima del salvataggio, quindi nessuna tuta resta con un giocatore assente.
- Autodistruzione: ARM alla pressione, DESTRUCT dopo 2 s; il tempo lo misura il server. Il registro si chiude subito, l'esplosione non passa da `Level.explode`.
- Il nome mostrato e' JARVIS (`Assistant.DEFAULT_NAME`). Chi aveva il nome predefinito "VESPER" passa a JARVIS al caricamento.
- Chat (`AssistantChat`): un messaggio che comincia con il nome scelto dal giocatore, "jarvis" o "vesper" viene annullato per gli altri e letto come ordine. Passa dagli stessi servizi del tablet; mentre risponde (`speaking`), `RecallFx`, `NanoReactors.say` e `Assistant.say` scrivono nella chat di chi ha parlato invece che nell'HUD. Il tablet non serve.
- `SuitNames` riconosce le tute per numero, numero romano, nome e soprannome nelle due lingue, letti dai file lingua del jar.
- Autodistruzione e Clean Slate dalla chat chiedono conferma entro 15 s; ogni altro ordine chiude la domanda.
- Le battute stanno solo nei file lingua (`assistant.starkarmory.*`); `Assistant.Line` dice quante ce ne sono.
- ID, NBT e ricetta del nucleo restano `jarvis_core` / `Jarvis`: servono ai mondi esistenti.
- Tavolo: le tute proiettate sono quelle di chi guarda (`ClientArmory`), i reattori glieli racconta `WirelessReceiver.reactorNear`, la mappa la legge il client (`ZoneMap`).

### Il nome dell'assistente
- `Assistant.defaultName()` e' l'unico punto che decide il nome iniziale: config `assistant.defaultName`, se vuota la chiave `assistant.starkarmory.default_name`. Nel codice e nei testi il nome non si scrive mai: `%s` nelle lingue, `{assistant}` nel manuale. Lo controlla `AssistantTests.noTextSpellsTheName`.
- Si salva solo un nome scelto (`AssistantName`); chi non ha scelto segue il server.
- `Assistant.shownName()` serve a oggetti e blocchi: sul client e' l'assistente di chi gioca. In chat risponde solo al nome attuale. Comando fisso `/assistant` (`/assistente`), piu' quello col nome iniziale.

## Occhiali (`gadget/Glasses`, `client/glasses/GlassesConsole`, `client/hud/GlassesHud`)
- L'oggetto resta `scan_glasses`: quelli dei mondi vecchi sono gia' i nuovi, e `Glasses.convert` toglie dalla testa quelli ancora indossati come casco. Slot Curios `glasses`, definito nei dati.
- Accesi valgono come un tablet (`Assistant.linked`): il client manda lo stesso `AssistantOrderPacket` e decide sempre il server.
- CTRL e' anche il tasto del boost: `BoostKey` lo annulla appena si muove la rotella, finche' non viene rilasciato.
- X e' condiviso con la ruota dei naniti: tocco = occhiali, tenuto = ruota. Se i due tasti sono diversi funzionano separati.
- `ArmoryEntry.integrity` porta lo stato dei quattro pezzi in un solo numero (`Integrity`).

## Consorzio Acheron (`acheron`)
- `AcheronMob` e' la base di tutti: un posto da difendere (`guard`), nessun danno tra di loro, colpi lenti. Chi vola ridefinisce `flies()` e usa `steer`, senza percorsi.
- `AcheronKind` ha misure e forza di ognuno; modelli, texture e bagliori li scrive `tools/gen_acheron.py` (anche `AcheronLayers.java`: non si modifica a mano).
- `AcheronBoss`: tre fasi a terzi di vita, 2 s intoccabile a ogni passaggio, arena di 30 blocchi, torna a dormire se resta solo. Ogni attacco si annuncia prima.
- Revisore: `AbilityManager` gli passa ogni abilita' usata (`witness`), `CopyStyle` decide in che attacco la trasforma. Una nuova classe di abilita' va aggiunta li', altrimenti diventa una guardia.
- Basi: disegnate in codice (`AcheronBases`), una sola struttura con tre `BaseKind`. L'avamposto ha un secondo disegno (`OutpostPlan`); `BasePlan` salva nel pezzo versione, seme e aspetto, e un pezzo senza versione si completa col vecchio disegno. Ogni fetta ripete tutto il disegno: il caso viene solo dal seme (`BaseBuilder.pick`), mai dal `random` del chunk. Muri in `WallPattern` (sei motivi scritti a lettere, una riga per altezza: parete, rilievo, secondo rilievo); `BaseBuilder.dress` mescola blocchi simili (`BasePalette.mixes`) in ogni punto della base; tetti in `RoofPattern`, arredi in `Rooms`, blocchi per bioma in `BasePalette`. Lo stesso `BaseBuilder` serve alla generazione (a fette di chunk) e al comando `/starkarmory base`. Solo chunk nuovi.
- Porte (`AcheronDoorBlock.blast`), laser e lampade (`AcheronConsoleBlockEntity.tick`, una volta al secondo, solo quando cambia l'allarme). Nessun punto al coperto e' al buio completo: lo controlla `AcheronBaseTests`.
- Nessuna comparsa naturale: i mob nascono solo con le basi o dalle console.
- `Feat`: le quattro vittorie possibili, pagate una volta sola a tutti quelli entro `coopRange`. Non ci sono incarichi: le missioni di JARVIS sono state tolte nella 1.2 e i vecchi capitoli chiusi diventano vittorie.
- `tools/check_world.sh` genera un mondo normale e controlla che le tre basi si trovino e abbiano i difensori.

## Gadget (`gadget/Gadget`, `GadgetTrials`)
- I collaudi contano per giocatore e per progetto, non per oggetto. `attempt` decide se l'uso riesce; i guasti non fanno mai danno.
- La granata a impulso spegne tutto cio' che implementa `Disruptable`.

## Verifiche
- `sh tools/check_visual.sh`: apre il gioco muto, recita le scene di `gametest/VisualCheck` e salva le schermate in `run-visual/screenshots`.
- `sh tools/check_gametest.sh`: GameTest. `sh tools/check_server.sh`: avvio del server fino a "Done".

## Aspetto delle armi di naniti e del fuoco (2.0)

- Vestizione: invariata (bordo luminoso, strato grezzo, piastre). Il committente vuole i cubetti solo sulle armi.
- Armi: `NanoFront` mette una reticella di cubi chiari al posto del bordo, `NanoCubes` fa fluttuare quelli sciolti, `NanoBlade` e' la lama ad arco delle tute nanotech; le altre lame restano d'acciaio.
- Fuoco: `ThrusterFlame` disegna l'intera fiamma di un ugello (getto blu con cono bianco), dura un tick e la successiva la sostituisce. Niente resta nell'aria, quindi chi si gira non rientra nella propria scia.
- Prove: `STARK_GALLERY=nanolook` (aspetto), `STARK_GALLERY=flames` (quanto fuoco si vede in prima persona).

## Getti con le shader (`client/plume`, 3.4)
- Solo con uno shaderpack attivo (`Fx.shaders()`, chiesto a IrisApi a ogni frame) e con `thrusterDetails`: allora `ThrusterEffects` non crea piu' le `ThrusterFlame`. Senza shader resta il fuoco di prima.
- Niente shader propri (`ShaderInstance`): solo RenderType con shader di Minecraft (`PlumeRenderTypes`): nucleo, dischi e ugello con `RENDERTYPE_EYES_SHADER` additivo, pennacchio trasparente emissivo (o additivo con `jetPlumeAdded`). Mai nel passaggio delle ombre.
- Due strade (`PlumeRenderer.Target`): con il corpo (`RenderPlayerEvent.Post` e `SuitShellRenderer`, dopo aver tolto la posa inclinata) oppure come una particella per pilota (`PlumeParticle`). Le particelle servono in prima persona e con i pack che disegnano gli "occhi" senza fondere (Photon: `blend.gbuffers_spidereyes = off`); `Fx.glowDrawnSolid()` lo legge dal pack per riflessione e lo ricorda per pack e dimensione. Con le particelle: entrambe le facce, ogni strato un pelo piu' vicino, luce fissa 14 e colore corretto contro la luce calda del pack (`againstWarmLight`).
- Stato per pilota in `PlumeFlow` (hover, flight, charge, turbo, mega, brake), sfumato in 0,15 s; accensione 4 tick, spegnimento 8 (i dischi spariscono dalla coda), ugello caldo 1 s, lampo di 3 tick entrando in turbo.
- Valori in `assets/starkarmory/plumes/<stato>.json` (`PlumeParams`, si ricaricano con F3+T). In sviluppo `/starkarmory plume [stato]` apre `PlumeScreen` con i cursori, la telecamera che gira e "Salva nel JSON" (scrive in `-Dstarkarmory.plumeSource`, altrimenti `config/starkarmory/plumes`).
- Distanza: oltre 48 blocchi solo pennacchio e ugello, oltre 96 un solo bagliore allungato. Opzioni client `jetIntensity`, `jetQuality`, `jetPlumeAdded`.
- Prova: `STARK_GALLERY=plume` (tutti gli stati, giorno e notte, prima persona, shader spente e riaccese).

## Boom sonico (`flight/SonicBoom`, `client/flight/VapourCone`, 3.4)
- Lo decide il server con la velocita' misurata da `MotionTracker` (posizioni, non quella dichiarata dal client): oltre `sonicBoomSpeed` blocchi al secondo, un boom per passaggio (`Barrier`): si riarma sotto l'80% e mai entro 40 tick dal precedente. 0 lo spegne.
- Suono `sonic_boom` (onda a N, la stessa riflessa dal suolo, rombo; `tools/gen_sounds.py`, volume 6 = sentito a ~96 blocchi) e `AbilityFx.SONIC_BOOM` ai vicini: anello e cono di vapore (`Vapor.shock`), scossa della telecamera. Traguardo `sound_barrier`.
- Teche: con le shader il vetro (`CaseGlass.sheet`) passa a `GlassPass`, che lo disegna con le particelle (Photon rendeva opaco il trasparente dei block entity).
- Riflesso nel vetro davanti (`GlassPass`, geometria in `block/GlassMirror`, opzione `caseReflection`): a inizio frame, se una teca vicina lo chiedeva nel frame prima, il giocatore e' disegnato in buffer che catturano i vertici (anche la tuta GeckoLib, con `SuitArmorRenderer.redirect`). Ogni quad e' specchiato, proiettato sul vetro dall'occhio, tagliato ai bordi e portato verso l'occhio lungo lo stesso raggio di quanto e' vicino: prima passata solo profondita', poi colore, cosi' resta solo la superficie davanti. Catturare a meta' del mondo sbagliava lo stato di Iris; con le shader l'alpha resta sopra 0,1, sotto le particelle lo scartano. Tute con Photon: `ShaderLook` usa l'id del blocco di diamante (materiale "gemma": colore + riflesso) prima di quello del ferro.
