# Versioni

## 4.1 (31/12/2026)

**Correzioni**
- Dopo un viaggio in un altro mondo (un portale, un comando, il Bifrost di Odinson) il reattore e gli impianti non entravano più sotto la pelle e nessuna tuta volava, finché non si usciva dal mondo e si rientrava. Ora si cambia mondo quanto si vuole e tutto continua a funzionare. Quello che era già sotto la pelle non era perso: basta aggiornare.
- Morendo dopo uno di questi viaggi si perdevano il reattore e gli impianti: adesso restano.

## 4.0 (28/12/2026)

**Novità**
- Le tute in volo dicono a chi appartengono: le altre mod (per esempio quelle degli altri eroi) le riconoscono come cose di un giocatore e non le colpiscono come mostri.

**Correzioni**
- Sulle tute potevano comparire sottili righe di altri colori dove un pezzo copre solo in parte quello sotto: la texture riusava pixel che in realtà si vedevano per metà. Ora un pixel è considerato coperto solo se lo è tutto, e le texture di tutte le tute sono state rigenerate.

## 3.9 (28/12/2026)

**Correzioni**
- Con le shader che disegnano la luce senza fonderla (Photon) attorno al reattore sul petto comparivano dei quadrati neri. Lo stesso succedeva con il drone aiutante e con le alette degli stabilizzatori. Le immagini della luce ora non hanno più fondo nero, e con queste shader il bagliore si disegna trasparente.

## 3.8 (28/12/2026)

**Novità**
- La stazione di riparazione ha 4 slot per i pezzi: metti dentro un'armatura intera e i pezzi si riparano tutti insieme. Sotto ogni pezzo c'è la sua barra, e a destra il materiale che serve per tutti.
- Le armature si consumano meno: un colpo toglie due terzi della corazza di prima, e anche gli schianti.
- Con **Rimandale tutte a casa** (occhiali o chat) la tuta che indossi resta addosso.
- Una tuta mandata a casa da lontano (oltre 128 blocchi, regolabile con `homeOutOfSight`) o verso una teca in un posto non caricato sale fuori dalla vista e poi si ritrova nella sua teca.

**Correzioni**
- Dopo House Party e "mandale tutte a casa" le armature potevano duplicarsi: una copia restava nel carosello o nella teca e quella che tornava finiva nel deposito. Ora ogni tuta esiste una volta sola: tornando a casa toglie la copia che trova al suo posto, una tuta rimasta in giro quando è già a casa sparisce, e il deposito non tiene due volte la stessa tuta. I doppioni già nel deposito spariscono all'apertura del mondo: resta la copia meno danneggiata.
- "Mandale tutte a casa" con una tuta senza casa dava un errore e non mandava a casa le altre.

## 3.7 (28/12/2026)

**Novità**
- Con un'armatura intera addosso il tasto degli occhiali (X) apre dentro il visore la stessa lista di tute degli occhiali. Con le nanotech: tocca per la lista, tieni premuto per la ruota dei naniti.
- In fondo ad **Altrove** ci sono due voci nuove: **Chiamale tutte qui** e **Rimandale tutte a casa**, nella loro giostra o Hall. La tuta che indossi resta fuori.
- Il protocollo House Party funziona anche senza il nucleo JARVIS.

**Correzioni**
- Con le shader come Photon il fuoco sotto le basi volanti era un cono pieno: ora è una fiamma.

## 3.6 (28/12/2026)

**Correzioni**
- Con le shader come Photon, il bagliore dei palmi carichi in prima persona diventava due grandi dischi neri: ora non c'è più.
- Con le stesse shader l'unibeam e il laser non si vedevano come raggio, e il bagliore dei palmi delle altre tute non si vedeva: ora si vedono.

## 3.5 (28/12/2026)

**Correzioni**
- Con le shader il casco era più chiaro del resto dell'armatura: per le shader era plastica e non metallo. Ora in 61 tute è dello stesso metallo del corpo.
- Un teletrasporto breve mentre si vola (per esempio con /tp) non fa più partire il boom sonico, e la tuta non riparte più in volo con la velocità del salto.

## 3.4 (28/12/2026)

**Luci**
- Le tute portano con sé la luce, visibile a tutti con o senza shader: i propulsori illuminano il terreno in volo (di più in turbo), un palmo che carica illumina davanti, al buio il reattore illumina davanti al petto e lampeggia quando è quasi scarico.
- Colpi dei repulsori, missili e unibeam illuminano dove passano; le esplosioni fanno un lampo.
- La luce si spegne da sola, non sostituisce mai un blocco e non entra mai nell'acqua. Si regola nella sezione `lights` di `starkarmory-common.toml`.

**Propulsori**
- Getti come quelli di un jet: alone morbido all'ugello e una fila di anelli luminosi, deboli in volo e forti in turbo.
- Con le shader i getti sono come quelli di un jet in postbruciatore: ugello arancio, nucleo bianco, pennacchio azzurro trasparente e una fila di dischi rosati fermi nel getto.
- Cambiano con il volo: corti in hover, più lunghi in volo, si allungano caricando il turbo, lunghissimi in turbo e nel mega propulsore, in avanti e più larghi frenando. Spenti si accorciano dalla coda e l'ugello resta caldo un secondo.
- Si vedono bene anche con gli shaderpack che disegnano la luce piena (come Photon), e spegnendo o riaccendendo le shader cambiano subito.
- Lampo e scintille al decollo, vapore dagli stivali dopo l'atterraggio.
- Vicino al suolo sollevano polvere del colore del terreno, sciolgono la neve e lasciano segni di bruciato che spariscono (i blocchi non cambiano).

**Boom sonico**
- Oltre i 50 blocchi al secondo (di solito in turbo) la tuta rompe il muro del suono: un doppio colpo che si sente lontano, un anello e poi un cono di vapore attorno alla tuta, una scossa per chi è vicino. Uno solo per passaggio: il prossimo dopo aver rallentato.
- Si regola con `sonicBoomSpeed` in `starkarmory-common.toml` (0 = mai).

**Acqua**
- Scia più lunga e fitta a bassa quota, cerchi più grandi in hover, vapore dove il getto tocca l'acqua, spruzzi alti in turbo.
- Splash entrando veloce, gocce dalla tuta uscendo.
- Foschia dell'acqua più morbida.

**Colpi**
- Lampo a ogni colpo dei repulsori, scie luminose e di fumo dei missili, esplosioni con un lampo e una nuvola di fumo denso.

**Meteo e visore**
- In volo la pioggia evapora sulla tuta; i propulsori sciolgono la neve.
- Sul visore un riflesso del vetro ai bordi.
- Ad alta quota la brina copre piano piano la corazza; scendendo si scioglie.
- Testo dell'HUD con un contorno scuro, più leggibile.
- In prima persona la luce del palmo che carica illumina la mano e il braccio.

**Shader (labPBR)**
- Metallo nudo più lucido, vernice più brillante, parti scure opache, tute nanotech lucide come un liquido.
- Le crepe di una tuta danneggiata mostrano metallo che riflette, e i punti caldi brillano.
- Le placche bagnate (acqua, pioggia) restano lucide per qualche secondo.
- Al buio le luci della tuta brillano più forte.
- Con Oculus le tute contano come metallo lucido: con le impostazioni di serie di Complementary brillano tenendo i loro colori; con Photon sono lucide come vernice, con il loro colore e un riflesso sopra. Per il metallo che riflette davvero, in Photon accendi Materiali > Specular mapping.

**Teche**
- Il vetro delle teche ti riflette quando ci stai davanti: un riflesso leggero di te, con la tuta che indossi, che sbiadisce allontanandoti. Si spegne in Effetti, alla voce "Riflesso nelle teche".

**Nomi**
- Le Mark hanno di nuovo il numero, in cifre: Mark 42 "Mosaico". JARVIS capisce il numero, il nome intero o solo il soprannome.

**Correzioni**
- Con le braccia o le gambe aperte (hover) la pelle del giocatore non spunta più dall'armatura.
- Il lampo di un proprio colpo in prima persona non copre più mezzo schermo.
- Con alcuni shaderpack (Photon) il vetro delle teche diventava opaco e l'armatura dentro spariva: ora resta trasparente.

**Impostazioni**
- Nelle opzioni della mod c'è il nuovo pulsante "Effetti...": un interruttore per ogni gruppo di effetti (anche in `starkarmory-client.toml`: `thrusterDetails`, `scorchMarks`, `waterDetails`, `weatherDetails`, `shotDetails`, `visorDetails`, `suitShine`, `caseReflection`).
- Sempre lì: intensità dei getti (0-200%), dettaglio (basso, medio, alto) e pennacchio sommato alla luce, se con il tuo shaderpack si vede male (`jetIntensity`, `jetQuality`, `jetPlumeAdded`).
- Nuova opzione `reduceInMultiplayer` (spenta di serie): meno particelle sui server con altri giocatori.

## 3.3 (27/12/2026)

**Bug corretti**
- Con le shader (Oculus) il braccio della tuta in prima persona era bianco e fuori posto: ora ha i suoi colori.
- Con le shader la luce nel palmo, mentre si carica il repulsore, non si vedeva.
- Con le shader, sott'acqua, i colpi dei repulsori e la luce del palmo aprivano un riquadro in cui l'acqua spariva.
- I droni saldatori ricostruivano anche i blocchi che l'esplosione aveva già fatto cadere come oggetti, duplicandoli. Fuori dalla creativa ora ogni blocco consuma il suo oggetto, raccolto da terra o preso dall'inventario.
- In multiplayer il braccio idraulico, i droni saldatori e lo sfiato termico ora rispettano le zone protette da altre mod e la protezione dello spawn.

## 3.2 (26/12/2026)

**Nomi**
- Cartelle e classi del codice usano il nome Stark Solution, e il file della mod si chiama `starksolution-3.2.jar`.
- L'ID interno `starkarmory` resta uguale: mondi, impostazioni e comandi funzionano come prima.
- Chi aggiorna a mano deve togliere il vecchio file `starkarmory-….jar` dalla cartella `mods`.

## 3.1 (26/12/2026)

**Unibeam**
- Parte anche da terra, dove il raggio è spesso il doppio. In aria parte da fermo; in corsa e in caduta no. Lo spessore si regola nelle impostazioni.

**Visore delle armature e dei mech**
- Vicino a una base mostra quello che mostrano gli occhiali: truppe attraverso i muri, allarme, difensori rimasti e punto debole. Il tasto del radar nasconde sagome e punto debole.

**Assistente**
- Voce maschile e femminile rifatte: più calde, con volume uniforme e un leggero effetto sala.
- Se il computer ha una voce sola per la lingua scelta, l'altra viene ricavata cambiando timbro e non solo altezza.
- Spegnere la voce la interrompe subito.

**Bug corretti**
- Il mech con il pilota a bordo era disegnato un blocco sopra il terreno, e la telecamera finiva dentro il corpo.
- Guardando in basso dal mech si vedevano parti nere delle braccia.
- In inglese, senza una voce maschile installata, le due voci erano quasi uguali.
- La spiegazione degli occhiali ricominciava se si usciva prima della fine: ora si sente una volta sola.

## 3.0 (26/12/2026)

**Una spiegazione per ogni cosa**
- Ogni oggetto e blocco dice in una riga a cosa serve, sotto il nome.
- Capitolo nuovo nella guida, "A cosa serve ogni cosa": una pagina per ogni oggetto con spiegazione, come si ottiene e ricetta. I nomi degli oggetti nelle altre pagine portano lì.
- Pagina nuova sugli effetti che si hanno addosso, tutti spiegati.
- Ogni pulsante e ogni opzione dice cosa fa quando ci passi sopra col mouse.
- I messaggi di errore dicono anche come rimediare.
- Le descrizioni lunghe vanno a capo invece di uscire dallo schermo.

**Bug corretti**
- L'acqua portava via le griglie laser.
- Una porta delle basi a cui veniva rotto un pezzo mentre era aperta non si chiudeva più.
- Chi era morto poteva prendere una tuta dalla giostra, e chi era in modalità spettatore poteva comandare le armature: in quel modo le tute si potevano perdere.
- Nelle pagine delle armature nanotech compariva una scritta tecnica al posto del testo.
- Il nome della giostra diceva di comparire nella "ruota delle armature", che non c'è più: compare nel menù degli occhiali.

## 2.9 (26/12/2026)

**Basi Acheron** (quelle ancora da scoprire: le basi già generate restano com'erano)
- Piattaforma nuova: tre isole in cielo unite da ponti, con motori accesi e getti che bruciano chi ci passa sotto. Torre di controllo in cui si sale, sala comando, laboratorio col pavimento di vetro, molo dei droni con hangar.
- Quarta base: la stazione sottomarina, sul fondo degli oceani profondi. Cupola di vetro, ingresso con membrane che fermano l'acqua, un'ala allagata, quattro stanze asciutte.
- Ogni stanza ha una cassa con cose sue.
- Il caveau ha le casse migliori e si apre quando cade il boss della base. Porta e pareti sigillate non si rompono.

**Trofei e blocchi**
- Ogni boss lascia un trofeo da esporre.
- Tutti i blocchi delle basi si possono costruire, tranne la console. Nuovi: motore, membrana, corazza e porta da caveau.

**Occhiali**
- Vicino a una base mostrano le truppe attraverso i muri, se c'è l'allarme e quanti difensori restano.
- Di ogni nemico dicono il punto debole.

**Truppe**
- Quasi tutte subiscono metà danni in più se colpite alle spalle. Si regola nelle impostazioni.

**Guida e progressi**
- Quattro pagine nuove: le tre isole, la stazione, casse e caveau, trofei e blocchi.
- Due progressi nuovi: "Scassinatori" e "Sotto pressione".

## 2.8 (26/12/2026)

**Assistente**
- Ha una voce, maschile o femminile. Si accende e si spegne accanto al nome nel Tablet, dalle opzioni o in chat ("parla", "zitto"). Usa le voci di Windows, senza internet; su altri sistemi parla il narratore del gioco.
- "Scansiona la zona": un'onda di luce parte dall'armatura e per 12 secondi mostra attraverso i muri nemici, giocatori e animali entro 48 blocchi.
- Soprannomi per le armature: "soprannomina la mark 42 Fulmine", poi "chiama Fulmine". I nomi vengono capiti anche con una lettera sbagliata.
- Nuovi ordini: "diagnosi" e "che ore sono".

**Mech**
- Niente più teca: finiti i quattro pezzi salgono in orbita, e chiamati scendono con un razzo a cielo aperto. La teca per mech non si costruisce più, quelle già piazzate restano.
- Scavano 3x3 blocchi alla volta.
- HUD proprio con la sagoma dei danni, allarme quando si perde un braccio. Il braccio di ricambio ripara un quarto del mech.

**Armature e tasti**
- B chiama l'ultima armatura usata, o fa uscire quella nanotech dal reattore. Tenuto premuto avvia House Party.
- Le armature che si montano solo con la piattaforma si tolgono solo con la piattaforma.
- Piattaforma: scegli se montare la prima messa o l'ultima lasciata, e manda le armature a casa dal pannello.
- L'unibeam funziona solo in hovering.
- Lo scudo di energia è uguale su tutte le armature.
- Impulso combinato rifatto: una sfera cresce fra le mani, poi parte e scoppia.

**Deposito, banco e riparazioni**
- Un'armatura nel deposito può uscire dopo 5-10 minuti, di più se è rotta. Con i minerali si ripara da lì, come i mech in orbita.
- Banco Stark: un clic porta i materiali dall'inventario, il secondo costruisce. Se manca qualcosa dice cosa e quanto.
- Stazione di riparazione: mostra quali materiali servono e quanti.
- Tablet e tavolo olografico: clic, CTRL + clic e SHIFT + clic per scegliere le armature.

**Boss**
- Un colpo pesante a testa dalla seconda fase: massi di scoria, salto col martello, bombe, timbri. Un cerchio segna dove cade e i blocchi deboli si rompono. Si può spegnere nelle impostazioni.

**Corretto**
- Il suono dell'unibeam segue il raggio.
- Una mano in volo, o che tiene lama o scudo, non spara più.
- Le armature che si pilotano da sole non entrano più nei blocchi: aggirano gli ostacoli e usano le porte.
- L'HUD dei mech segnava sempre 0% di energia.
- I mech non restano sospesi in aria e la visuale non finisce dentro il modello.
- Le armature distrutte o autodistrutte spariscono da tutti i menu.
- Le porte blindate sfondate non lasciano più strisce.

**Guida**
- Nuova pagina "Il deposito". Aggiornate le pagine su tasti, mech, piattaforma, banco, riparazioni, assistente, ordini in chat, boss e problemi comuni.

## 2.7 (26/12/2026)

**Fabbrica nuova**
- In superficie: piazzale recintato, tre ciminiere che fumano e si vedono da lontano, serbatoi e un edificio sopra l'ingresso.
- Rampa larga a spirale fino in fondo, al posto della scala a pioli.
- Catena di montaggio: due nastri con armature a cui manca ogni volta un pezzo in meno.
- Magazzino, laboratorio, alloggi, sala controllo con vetrata sulla sala del boss e caveau dietro una griglia laser.
- Due giri di passerelle ad altezze diverse e due ponti sopra i canali di metallo fuso.
- Muri con i motivi dell'avamposto, colori secondo il bioma e pianta che può essere specchiata.
- Solo nelle fabbriche ancora da generare.

**Guida**
- Nuova pagina "Dentro la fabbrica". Aggiornata la pagina sulle basi.

## 2.6 (25/12/2026)

**Occhiali e visore**
- Occhiali: la voce scelta si apre anche con CTRL + rotella premuta, oltre che con CTRL + Invio.
- Nuovo tasto, I: con gli occhiali nasconde o mostra le informazioni sul blocco che guardi, con l'armatura il radar dei mob (riquadri, nome, vita e contorno). I missili agganciano anche a radar nascosto.
- Il tasto è scritto nell'HUD e si cambia dai controlli. La scelta resta salvata.

**Volo sull'acqua**
- In hover vicino all'acqua si allargano anelli di schiuma, con spruzzi soffiati verso l'esterno.
- In velocità l'armatura si lascia dietro una scia alta di spruzzi.

**Avamposto nuovo**
- Mura con camminamento, quattro torri con scala interna, mastio a due piani, sotterraneo con celle e deposito, hangar, piazzola con navetta, due casermette e strada che segue il terreno.
- Sei motivi per i muri, con blocchi simili mescolati, pilastri, archi, persiane, davanzali e cornici fatti di scale e slab.
- Quattro tipi di tetto. Muri e tetti si combinano in modo diverso in ogni avamposto.
- Stanze scelte a caso: dormitorio, armeria e sala radio ci sono sempre; magazzino, ufficio, officina, mensa e laboratorio variano.
- Colori secondo il bioma: deserto, neve, giungla e palude, resto del mondo.
- Porte blindate: si aprono con il tesserino del caposquadra o si sfondano con un colpo potente. Le guardie le aprono da sole.
- Griglie laser che bruciano e danno l'allarme, con pannello per spegnerle.
- Le lampade diventano rosse durante l'allarme.
- Un condotto fuori dalle mura porta al deposito.
- 17 blocchi nuovi del Consorzio Acheron.
- Solo negli avamposti ancora da generare.

**Guida**
- Nuova pagina "Dentro l'avamposto". Aggiornate le pagine su occhiali, visore, volo e basi.

## 2.5 (25/12/2026)

**Nuove truppe del Consorzio Acheron**
- Scudiero: para l'85% dei colpi frontali, tranne l'unibeam. È scoperto alle spalle e mentre spara.
- Tiratore: una linea laser rossa mostra la mira, poi parte un colpo forte.
- Incursore: vola con i razzi e insegue chi vola.
- Mortaista: colpi ad arco oltre i muri, con un cerchio di fumo dove cadranno.
- Segugio: macchina a quattro zampe, veloce e fragile. La granata a impulsi la ferma.
- Disturbatore: antenna che in allarme toglie energia alle tute entro 14 blocchi.
- Caposquadra: chi gli sta vicino fa il 25% di danni in più e ne subisce il 20% in meno.
- Tre gradi (recluta, veterano, scelto) con piastre, vita e danni diversi.
- Le guardie hanno più vita contro chi ha già battuto dei boss (15% l'uno) e contro i gruppi (25% per ogni altro giocatore vicino).

**Boss**
- Nuovo boss dell'avamposto: il Castellano, con martello, scudo, carica e rinforzi. Le ricompense dell'avamposto arrivano quando lo batti.
- La Fonditrice rovescia le vasche e allaga un quarto della sala alla volta.
- Stormo: dalla seconda fase due piloni riparano e richiamano i droni.
- Il Revisore: nella terza fase appare con due ombre, che spariscono con un colpo.
- Ogni boss ha la sua scena di ingresso e di sconfitta.

**Altro**
- Nuove guarnigioni nelle tre basi, solo in quelle ancora da generare.
- Nuovi valori in `acheron`: `challenge`, `jammerDrain`.
- Guida: nuove pagine "Gli specialisti" e "Gradi e difficoltà", pagine "Le basi" e "I boss" aggiornate.

## 2.4 (25/12/2026)

**Nemici del Consorzio Acheron**
- Allarme comune: quando una guardia vede un giocatore o viene colpita lo sa tutta la base, anche dietro i muri.
- Le guardie tranquille vedono solo davanti a sé. Chi è accovacciato si nota da più vicino, chi vola si vede fino a 48 blocchi.
- Pattuglie: due guardie per base seguono un giro.
- Se un giocatore sparisce lo cercano dove l'hanno visto l'ultima volta, poi tornano al loro posto.
- Corazzati: due colpi, poi ricaricano al riparo. Sparano a turno, uno su due aggira il bersaglio, e possono scartare di lato quando un'arma carica è puntata su di loro. I feriti arretrano verso il tecnico.
- Tecnico: corre alla console a dare l'allarme e ricostruisce fino a due torrette distrutte. Una torretta ricostruita ha metà della vita e non lascia oggetti.
- Ricognitore: un cono di luce mostra quello che vede, viola da tranquillo e rosso in allarme.
- Torretta: resta chiusa nella base finché non scatta l'allarme, e da chiusa subisce metà dei danni.
- Tutti mirano dove il bersaglio sta andando.
- Nuovi valori in `acheron`: `alertSeconds`, `stealth`, `sight`, `flyerSight`, `rebuildTurrets`.
- Guida: nuova pagina "L'allarme".

**Bug corretti**
- Una guardia colpita avvisava solo quelle del suo stesso tipo.
- In fabbrica e sulla piattaforma la console non contava una delle guardie.

## 2.3 (25/12/2026)

**Repulsori**
- Si puntano entrambi i palmi e si spara a turno: prima la mano destra, poi la sinistra, mai insieme.
- Ogni mano ha la sua carica: quando una spara, l'altra tiene la sua. Sotto il mirino ci sono due barre, e una linea indica la mano che spara dopo.
- La carica piena arriva in 16 tick invece di 24 (`repulsor.handChargeTicks`, al posto di `chargeTicks`).
- Servono entrambe le mani vuote. Con un oggetto in mano la mira non parte, e se si raccoglie qualcosa si interrompe.
- Il braccio sinistro si muove come il destro: mira, rinculo e luce nel palmo, in prima e in terza persona.
- Con lo scudo alzato, o con un solo braccio corazzato, spara solo la mano libera.
- Anche le tute della Legione e quelle di guardia alternano le mani.
- In volo, mentre si mira, le mani non spingono: la velocità scende al 70%, turbo compreso (`repulsor.flightSpeed`).

**Suoni**
- Propulsori rifatti da zero: un basso pesante che vibra con sopra una fiamma densa e brillante, piena anche da dentro il casco. Il vento in volo è molto più basso. Nuovi anche accensione, spegnimento e partenza del turbo.

**Bug corretti**
- Sparando in volo le fiamme delle mani restavano accese dove le mani non erano più. Vale anche per le altre armi che muovono un braccio e per lo scudo.

## 2.2 (25/12/2026)

**Novità**
- La capsula di lancio manda fuori la tuta un pezzo alla volta: i pezzi si montano davanti allo sportello, i golem compresi.
- Con un giocatore ai comandi i golem camminano a 3,2 blocchi al secondo invece di 9, con passi più lunghi e pesanti. La velocità si cambia in `mechs.walkSpeed`.
- Il suono dei propulsori segue il volo: sale quando si accelera, cala quando si lascia andare, scende insieme alla velocità in frenata.

**Bug corretti**
- Attraverso il vetro delle teche, normali e grandi, spariva la parete di fondo e si vedeva quello che c'è dietro.
- In caduta libera si sentiva ancora un rumore simile ai repulsori accesi: ora non si sente niente.
- Entrando in una tuta aperta senza smettere di camminare la si attraversava prima che si chiudesse: ora la tuta si chiude addosso al pilota e si muove con lui.
- Per un attimo, appena chiusa, la tuta spariva prima di comparire addosso.
- In prima persona non si vede più l'interno del casco mentre la tuta si chiude.

## 2.1 (25/12/2026)

**Teche della Hall of Armor**
- Il vetro si alza prima che un'armatura chiamata esca, e si riabbassa dopo. L'armatura esce dal davanti, non più attraverso il vetro.
- Al ritorno il vetro si alza di nuovo e l'armatura entra piano, di schiena, poi resta esposta. Vale anche per House Party, mech e pezzi persi.
- Le armature che viaggiano a pezzi entrano un pezzo alla volta e si ricompongono dentro la teca.
- Un mech chiamato da vicino esce dalla sua teca, sale in cielo e scende con la capsula.
- Nuova sezione "cases" nella configurazione: durata del vetro e velocità di uscita e di entrata.

**Mech**
- Camminano davvero: un passo alla volta, con ginocchia che si piegano, corpo che oscilla sul piede d'appoggio e braccia in controtempo. I piedi non scivolano, e ogni passo fa un tonfo e alza polvere.

**Caduta libera**
- Con i propulsori spenti in quota il corpo si mette a pancia in giù, come un paracadutista, e tiene la velocità che aveva. Vale anche senza armatura, con impianti o bracciali.
- Un'armatura a pezzi chiamata mentre cadi si sbriga: vetro più rapido, pezzi tutti insieme, addosso prima di terra se c'è abbastanza quota.

**Bug corretti**
- I pezzi di ritorno restavano fermi davanti alla teca per alcuni secondi: sbattevano contro il vetro e aspettavano il tempo massimo.
- L'armatura che partiva dalla teca si faceva male contro le pareti.

## 2.0 (25/12/2026)

**Armi nanotech**
- Nuova lama (Mercurio, Aurora e Linfa): un arco nei colori dell'armatura davanti al pugno, con il filo di energia azzurra.
- Lama, scudo, cannone e martello si formano cubetto per cubetto, con naniti sciolti che fluttuano intorno. La vestizione resta quella di prima.

**Volo**
- Nuovo fuoco dei propulsori: un getto unico, stretto e continuo come una fiamma ossidrica, bianco dentro e blu fuori. Si allunga con la spinta.

## 1.9 (25/12/2026)

- La mod ora si chiama **Stark Solution**. Mondi, armature, tasti e configurazione restano gli stessi.
- Nuovo logo, anche nell'elenco delle mod.

## 1.8 (25/12/2026)

**Bug corretti**
- Mega propulsore: non si riusciva a girare né a tornare indietro, perché la presa in curva era quasi nulla e S non frenava. Ora una curva di 90° dura circa 1,5 secondi e un'inversione circa 3, su Mercurio, Aurora e Linfa. La velocità massima è la stessa.
- S con il mega propulsore attivo fa la frenata d'emergenza e lo ritira. Spegnendolo, la velocità scende poco alla volta.
- Fuoco dei propulsori davanti agli occhi in prima persona: le fiamme erano calcolate sul corpo in piedi e tenevano la vecchia velocità. Ora seguono la posa vera in ogni fotogramma.
- Il tasto G apriva Curios e accendeva l'unibeam: l'unibeam passa a C. Chi lo ha ancora su G viene spostato una volta sola; i tasti scelti da te restano.
- Mech: ogni clic del pilota colpiva il suo stesso mech. Ora punta quello che ha davanti: si scava, si aprono casse e porte, si piazzano blocchi.
- Mech: fame e veleno del pilota consumavano la macchina.

**Volo**
- Volo normale, turbo e mega propulsore usano la stessa spinta: segue lo sguardo, e anche il volo normale gira più stretto.

**Mech**
- Colpo a terra, raffica di pugni, braccio-razzo, micromissili e nova spaccano il terreno e i muri. Casse, macchinari e blocchi più duri dell'ardesia profonda restano. Un mech di guardia da solo non rompe niente. Si regola o si spegne nella configurazione, sezione "mechs".
- Il tasto sinistro scava con le braccia del mech, come un attrezzo di ferro, e sui mob dà il pugno pesante.
- Sott'acqua il pilota non finisce l'aria.

**Nomi**
- Armature e reattori nanotech mostrano solo il nome del design: "Mosaico", "Reattore Linfa". In chat "mark 42" e "bleeding edge" si capiscono ancora. Il manuale cita le armature per nome, con il collegamento alla pagina.

## 1.7 (25/12/2026)

**Tornare a posto**
- Quando rimandi indietro un'armatura e hai più giostre o Hall, scegli in quale: compare l'elenco con nome, distanza e posti liberi. Si sceglie con la rotella e Invio o con un clic. Vale per occhiali, tablet, tavolo olografico e chat.
- Con più armature insieme c'è anche "Ognuna al suo posto".
- Un'armatura già in una teca si può spostare in un'altra giostra o Hall allo stesso modo.
- In chat si può dire dove: "la mark 42 torna alla giostra 2", oppure il nome della giostra.

**Menu degli occhiali**
- Il menu ora ha tre elenchi, uno dentro l'altro: i luoghi dove sono le armature, le armature di quel luogo, le azioni per quella scelta. CTRL + rotella scorre, CTRL + Invio apre o conferma, l'ultima voce torna indietro.
- La ruota delle armature non c'è più: il menu degli occhiali prende il suo posto.
- House Party: ultima voce del primo elenco, per chi ha armature della Legione.
- "Pilota a distanza" e "Togli dall'elenco" sono tra le azioni dell'armatura. Le armature tolte si ritrovano in "Tolte dall'elenco".
- Con un'armatura scelta, un clic con il tasto centrale del mouse la chiama subito.
- L'ologramma dice in quale giostra o Hall si trova l'armatura.
- Con un'armatura addosso gli occhiali si spengono e non si riaccendono finché non la togli. Con una nanotech basta togliere il casco.

**Progressi**
- La mod ha i suoi progressi, collegati in fila: materiali, reattore, prima armatura, volo, occhiali, prima Hall, chiamata, piattaforma, carosello, nuovo elemento, nanotech, House Party, fino a tutte le armature. Dai passi principali partono rami per reattore nel petto, mech, boost, Consorzio Acheron, pilotaggio a distanza e altro.
- Nei mondi già iniziati quello che hai già fatto viene riconosciuto da solo.

**Assistente e manuale**
- La prima volta che accendi gli occhiali l'assistente ti spiega in chat come si usano. Per risentirlo: "jarvis, spiegami gli occhiali".
- Manuale: nuova pagina "I progressi", pagine degli occhiali, della chiamata e degli ordini riscritte.

**Armature**
- Tolta Ironheart, con la sua abilità "Riparazione di fortuna". Nei mondi dove c'era diventa una Mark 2.

**Chiamare le armature**
- Il tasto B non chiama più le armature: si fa dagli occhiali. B resta per far uscire e rientrare la nanotech, e con Shift per togliere il reattore e per il Clean Slate.
- Corretto: senza impianti sottocutanei le armature che volano a pezzi, come la Mark 42, arrivavano intere quando le chiamavi da occhiali, tablet o chat. Ora arrivano a pezzi e ti si montano addosso.

## 1.6 (24/12/2026)

**Occhiali**
- L'ologramma mostra l'armatura com'è davvero, con i suoi colori e i suoi dettagli, ed è più grande.
- L'elenco mostra tre nomi interi. Un nome a metà sopra o sotto indica che continua.
- CTRL + Invio: al posto dell'elenco compaiono le azioni per l'armatura scelta. CTRL + rotella le scorre, CTRL + Invio conferma. Il tasto si cambia dalle opzioni.

**Ordini**
- Nuovo ordine "Resta sul posto": l'armatura si ferma dov'è e non combatte. Si dà da occhiali, tablet, tavolo olografico e chat.

## 1.5 (24/12/2026)

**Piattaforma di vestizione**
- Su una piattaforma singola l'armatura si mette e si toglie in circa 3 secondi, prima erano 6. Anche il cambio tra due armature è più veloce.
- Su una fila di piattaforme l'armatura si mette in circa un secondo e mezzo, appena ci cammini sopra.
- Corretto: su una fila l'armatura si toglieva in un secondo e mezzo ma ce ne metteva 6 per vestirsi, 12 senza energia.

## 1.4 (24/12/2026)

**Giostra**
- Si può dare un nome a ogni giostra: accovacciati, clic destro a mano vuota e scrivilo in alto nella schermata.
- Il nome compare nella ruota delle armature al posto di "Giostra 1" e resta quando ingrandisci o restringi la giostra.

## 1.3 (24/12/2026)

**Ruota delle armature**
- Le armature sono divise per luogo: Giostra 1, Giostra 2, Hall of Armor 1, Piattaforme, Altrove, Deposito. Un clic sul luogo mostra le sue.
- Le teche vicine tra loro formano una sola Hall of Armor. Con un luogo solo le armature si vedono subito.
- Tasto destro su un'armatura: la toglie dalla ruota. Resta dov'è e si rimette da "Tolte dalla ruota".
- Oltre 12 armature nello stesso luogo ci sono più pagine, con la rotella del mouse.

**Piattaforma di vestizione**
- Vestirsi richiede lo stesso tempo che spogliarsi: circa 6 secondi invece di 8.

**Manuale**
- La pagina della giostra spiega come costruirla da zero, con lo schema dei blocchi visto dall'alto e di lato.
- Aggiunti cosa controllare se non si completa e quanti montanti servono per ogni piano.

## 1.2 (24/12/2026)

Da questa versione serve anche **Curios API** (Forge 1.20.1), oltre a GeckoLib.

**Giostra modulare**
- Si costruisce con due blocchi nuovi, modulo e montante: un rettangolo da 1x3 a 9x9 con una colonna di montanti su ogni angolo, alta da 3 a 9 blocchi.
- Base quadrata: piatto che gira. Rettangolare: binario lungo il bordo. Profonda uno o due blocchi: fila che scorre, l'ultima armatura scende nel pavimento e riappare dall'altro lato.
- Un piano in più ogni tre blocchi di altezza, con elevatore.
- Il numero dei posti dipende dall'ingombro vero delle armature: a grandezza naturale e mai a contatto.
- Si ingrandisce e si restringe cambiando i blocchi. Le armature che non ci stanno più vanno nel deposito.
- Le giostre 7x7 già costruite si convertono da sole, con le armature ai loro posti.
- Clic, redstone, comparatore e richiamo funzionano come prima. Il comparatore arriva a 15 e la schermata ha più pagine.

**Piattaforma di vestizione**
- Fino a cinque piattaforme in fila diventano una macchina sola, da 3x6 a 3x15, con i bracci su binari.
- Non serve più stare fermi: ci si muove liberamente e i bracci seguono. Se corri rallentano, se esci si ritirano e poi riprendono da dove erano.
- Cambio al volo da un'armatura all'altra, un pezzo alla volta.
- "Vai alla piattaforma" dagli occhiali, dal tablet e dal tavolo olografico. Ogni piattaforma può avere un nome.

**Freno d'emergenza**
- S durante il turbo ferma l'armatura in 0,8-1,5 secondi, di più con i soli stivali.

**Reattore da petto**
- Il livello 4 si ricarica da solo, i livelli da 1 a 3 fino al 25%.
- I reattori nanotech si potenziano fino al livello 4.

**Occhiali dell'assistente**
- Hanno uno slot proprio (Curios) e mostrano l'elenco delle armature con l'ologramma: CTRL + rotella per scegliere, clic centrale per chiamarla o darle ordini.
- Gli occhiali di analisi già costruiti diventano questi.

**Assistente**
- Il nome predefinito si cambia dal config. Quello scelto da ogni giocatore compare ovunque: oggetti, manuale, schermate e comandi.
- Tolte le missioni. Restano basi, truppe e boss di Acheron, che danno la ricompensa alla prima vittoria.

## 1.1 (24/12/2026)

**Blocco reattore**
- Corretto: la fusione in una forma più grande lasciava disegnate anche le forme vecchie, con facce sovrapposte.
- Costruendo a mano, lo strato non ancora completo resta a blocchi singoli e si unisce quando è finito, con un impulso di luce.
- Guardando un reattore si leggono dimensioni e carica. Il clic con un blocco in mano lo piazza.

**Energia**
- L'armatura indossata consuma solo il reattore nel petto. La batteria interna serve in Sentry, nel richiamo e nel pilotaggio remoto, oppure se nel petto non c'è un reattore.
- La batteria si ricarica lentamente anche dal reattore di chi la indossa.
- Nanotech: reattore e tuta sono la stessa riserva, anche quando la tuta agisce da sola.
- L'HUD scrive REATTORE o BATTERIA, con la percentuale.

**Propulsori**
- Corretto: con soli stivali e gambali compariva il fuoco sulle mani. Ora fiamme, particelle e suoni partono solo dai pezzi montati, ogni mano e ogni piede per conto suo.
- Tre pose di volo: in equilibrio a braccia aperte con i soli stivali, più stabile con i gambali, completa con torace e braccia.

**Turbo**
- Corretto: cambiando direzione l'armatura continuava dritta per molti secondi. Ora la spinta segue lo sguardo: un'inversione completa richiede da 1,2 secondi con le tute agili a 2,5 con le pesanti, senza ripetere il conto alla rovescia. La velocità massima non cambia.

**Camera**
- In virata corpo e camera si inclinano insieme, secondo velocità e strettezza della curva, fino a 65 gradi. In volo sospeso la vista resta dritta.
- Nuova schermata "Stark Armory..." nelle opzioni del gioco: inclinazione della camera da 0 a 150%, volume dei propulsori, grandezza dell'HUD, meno particelle.

## 1.0 (23/12/2026)

**JARVIS**
- L'assistente ora si chiama JARVIS. Chi gli aveva dato un altro nome lo conserva.
- Prende ordini dalla chat, in italiano e in inglese: "Jarvis house party", "Jarvis chiamami la mark 42", "Jarvis tutte a casa". Riconosce le armature per numero, nome e soprannome.
- In chat ci sono tutti i comandi del tablet, che non serve avere con sé: chiama, a casa, segui, difendi, presta a un giocatore, autodistruggi, deposito, pezzi sparsi, missioni, nome. In più House Party, Clean Slate, pilotaggio e stato delle armature. "Jarvis aiuto" mostra l'elenco.
- Autodistruzione e Clean Slate dalla chat chiedono conferma.
- Ogni giocatore ha il suo JARVIS: messaggio e risposta li vede solo chi scrive, e gli ordini valgono solo per le sue armature.
- Nuovo comando /jarvis seguito dall'ordine; /vesper funziona ancora. Opzione chatOrders per spegnere gli ordini in chat.

## 0.9 (23/12/2026)

**Volo**
- Due modi distinti: sospeso, sempre dritto, e volo in avanti, con inerzia, planata e aerofreno.
- Volo capovolto e schivate laterali solo durante il volo in avanti.

**Nanotecnologia** (Mk50, Mk85, Bleeding Edge)
- Ogni tuta è un solo oggetto, il suo reattore: contiene armatura, naniti, energia, danni e potenziamenti. I pezzi che hai già si trasformano da soli.
- Si installa nel petto tenendo premuto il tasto destro. B forma e comprime l'armatura, anche a energia zero. Shift + B toglie il reattore, solo ad armatura compressa.
- I pezzi formati non si possono sfilare. Alla morte l'armatura torna nel reattore, che resta nel petto.
- Il casco si ritira nel colletto e ricresce a celle, insieme all'HUD.

**Reattore nel petto**
- Tutti i reattori ora aderiscono al corpo o alla giacca della skin. Sotto un'altra corazza resta solo un leggero bagliore.

**Pezzi sparsi**
- I pezzi lasciati a terra dopo 5 secondi si radunano e tornano da soli nella teca o nel deposito, o completano l'armatura che indossi.
- Non scadono più e non si perdono in lava, fuoco o vuoto. Un pezzo distrutto torna da riparare.
- Il tablet mostra dove sono i pezzi messi in una cassa o presi da altri giocatori e li richiama.

**Giostra**
- Ora è di 7x7 blocchi, alta 4, con le armature a grandezza naturale e quella davanti illuminata.
- Le giostre già piazzate si ingrandiscono da sole. Se non c'è spazio diventano un oggetto e le armature vanno nel deposito.

## 0.8 (23/12/2026)

**Consorzio Acheron, la nuova fazione nemica**
- Truppe: Corazzato, Tecnico che ripara gli altri, Ricognitore volante, Torretta.
- Tre basi nelle zone ancora da esplorare: avamposto, fabbrica sotterranea, piattaforma volante.
- Tre boss in armatura, tre fasi ciascuno:
  - La Fonditrice lancia metallo fuso e scalda la sala: le valvole sui pilastri la raffreddano.
  - Stormo combatte in volo, protetto da uno sciame di droni.
  - Il Revisore copia la tua ultima abilità e quasi ignora quelle ripetute.
- Nessun nemico attacca la tua base.

**Storia in 6 capitoli**
- VESPER ti affida gli incarichi dalla scheda Missioni, ora anche sul tablet, e cerca per te la base più vicina.
- Ricompense: progetti, materiali e potenziamenti per il reattore, gadget.
- I progressi sono di ogni giocatore; quello che si fa insieme vale per tutti quelli vicini.

**Altro**
- Nuovi blocchi Acheron e uova generatrici nella scheda creativa.
- Comandi per operatori: /starkarmory base e /starkarmory story.
- Nuova sezione nella configurazione per basi, storia, vita e danni dei nemici.
- Nuovo capitolo nella guida.

## 0.7 (23/12/2026)

**Nanotecnologia** (Mk50, Mk85, Bleeding Edge)
- Nuova ruota delle forme con i costi in naniti, sul tasto X.
- Mega propulsore, scudo di energia blu che si incrina, pannelli dorsali con raggi, assorbi fulmini, arieti, morsa e droni-lama.

**VESPER, il nuovo assistente**
- Prende il posto dei vecchi assistenti. Il nome lo scegli tu, dal tablet o con /vesper name.
- Tablet dell'Armeria rifatto: elenco delle tute con stato, carica e posizione, modello 3D da girare, selezione multipla.
- Ordini: chiama, a casa, segui, difendi, invia a un giocatore, autodistruggi (tenendo premuto 2 secondi, senza danni ai blocchi; il progetto resta).
- Prestito a un amico: riceve l'offerta in chat e sceglie se indossarla, farsi difendere o rifiutare. Puoi richiamarla sempre, e se la toglie o esce torna a casa da sola.
- Shift + B su un altro giocatore ora chiede sempre il suo consenso.
- Nuovo Tavolo olografico 2x2: tute in grande, mappa in rilievo della zona, energia dei reattori, missioni.

## 0.6 (23/12/2026)

- Volo più morbido: le virate seguono un arco e la camera si inclina con la tuta (regolabile o disattivabile).
- Giro completo di lato con due tocchi su A o D: devia i proiettili in arrivo.
- Volo libero con Alt sinistro, anche a testa in giù.
- Boost: si tiene premuto CTRL per tre secondi, con un anello attorno al mirino. Da 2,2 a 3,5 volte la velocità normale, secondo la tuta.
- Stabilizzatori su 13 tute avanzate: più velocità nel boost, virate più strette, giri senza attesa. Sulle tute nanotech crescono dalla schiena.
- Dai propulsori esce fuoco, con una scia di scintille bianche dietro.
- Nuova Piattaforma di vestizione 3x3 nel pavimento: sei bracci articolati montano la tuta in circa otto secondi e la smontano. Più piattaforme in fila la tolgono mentre ci cammini sopra.
- Mk1, Mk2, Mk3, Mk4, Mk6 e War Machine Mk1 si mettono e si tolgono solo sulla piattaforma. Se chiamate, volano a quella libera più vicina. Si può disattivare in config.
- Nuovo Telaio rudimentale: economico, a manovella, solo per la Mk1.
- Nuova Giostra delle armature: sei tute su un piatto che gira con un clic o con la redstone.
- Il vecchio Gantry non si fabbrica più. Quelli già piazzati funzionano ancora e diventano una piattaforma con due lingotti di titanio.

## 0.5 (23/12/2026)

- Reattore nel petto: quattro livelli con un disegno proprio, visibile sul corpo, più nove potenziamenti per capacità, produzione ed efficienza. È la fonte di energia delle tute indossate; alla tuta resta una piccola batteria.
- Al 3% di energia la tuta si spegne: visore, luci, volo, armi, scudi e respirazione si fermano. Riparte da sola al 10%. Avvisi al 20% e al 10%.
- Un reattore del tutto vuoto rende lenti e deboli finché non si riprende.
- Le tute nanotech richiedono il reattore di livello 3.
- Reattori a blocchi: quattro livelli. I blocchi vicini dello stesso livello si fondono in file, pannelli e cubi fino a 5x5x5, con un unico grande nucleo. Un blocco rotto si porta via la sua parte di energia.
- Energia senza fili: ogni reattore alimenta ciò che ha intorno, da 8 a 48 blocchi. Nuovo Ripetitore per arrivare più lontano. Ricarica rapida stando sopra un reattore.
- Nuovo Banco prototipi con cinque gadget: guanto a impulsi, occhiali di analisi, drone assistente, granata a impulso, batteria portatile. Ogni progetto è instabile finché non supera tre collaudi.
- I reattori dei mondi già iniziati restano validi: quello col nuovo elemento diventa di livello 3.

## 0.4 (23/12/2026)

- Sparo dal palmo: il braccio si alza, poi resta fermo e teso verso il mirino, in prima e terza persona, da fermi, in corsa, accovacciati e in volo. Luce e colpo partono dallo stesso palmo.
- Suoni di volo rifatti: spinta, turbina e vento cambiano poco alla volta con la velocità, più ovattati in prima persona e a casco chiuso. Suoni propri per accensione e spegnimento.
- Se muori, la tuta indossata e quelle schierate tornano nelle teche con i danni e l'energia che avevano, anche da un'altra dimensione e anche con keepInventory. Senza teche libere finiscono nel deposito.
- Nuovo Tablet dell'Armeria: mostra il deposito e permette di riprendere le tute. Il deposito si apre anche dal Nucleo JARVIS.
- Hall of Armor: ogni tuta è centrata, sta tutta dentro la teca ed è alla stessa scala delle altre.
- Nuova Teca per mech, 3x3x3 blocchi, per Mk38, Mk44, Mk48 e Iron Monger.
- Nuove opzioni: volume dei motori e ritorno delle tute alla morte.

Bug corretti:

- Il suono dei propulsori faceva rumore nelle virate.
- Le tute uscivano dalle teche.
- I pezzi singoli di una tuta registrata lasciati in una teca sparivano ricaricando il mondo.
- Una tuta che tornava a una teca occupata o rotta cadeva a terra.
- In prima persona il braccio appariva più piccolo e spostato finché non si cambiava visuale.

## 0.3 (22/12/2026)

- Dalla Mk6 in poi le tute sono stagne: con la visiera chiusa e tutti i pezzi addosso si respira sott'acqua.
- Se si apre la visiera o si toglie un pezzo, l'acqua entra e le bolle d'aria calano; richiudendo la tuta l'aria torna poco alla volta.
- Menu della creativa: due tute per riga, in ordine dalla Mk1, separate da una colonna vuota.

## 0.2 (22/12/2026)

- Aggiunta la compatibilità con Embeddium.
- Aggiunto l'avviso sui marchi nella descrizione della mod.

## 0.1

- Abilità diverse per ogni tuta, dalla Mk1 alla Mk50.
- Modelli e texture rifatti, più fedeli alle armature originali.
- La tuta chiamata si apre solo dalla schiena e si indossa entrandoci.
- House Party: le tute mantengono le distanze tra loro.
- Pilotaggio remoto senza limiti di distanza per la Mk47.
