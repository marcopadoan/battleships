# Battaglia Navale - Fase 1

Progetto per la classe quinta, indirizzo Informatica (ITTS). Implementazione in Java del classico gioco della Battaglia Navale, con lettura del campo da file CSV e gestione a due giocatori da console.

## Cosa fa

Ogni giocatore ha il proprio campo di battaglia (15x15), caricato da un file CSV separato. A turno, si spara sul campo dell'avversario indicando riga e colonna. Il programma tiene traccia di colpi andati a segno, mancati e navi affondate, e salva lo stato aggiornato su un file CSV separato dall'originale (così l'originale non viene mai toccato).

Le navi presenti nel campo sono:
- 1 portaerei (lunghezza 5)
- 2 navi da lunghezza 4
- 3 navi da lunghezza 3
- 5 navi da lunghezza 2
- 5 navi da lunghezza 1

## Struttura del progetto

```
├── src/
│   ├── Cell.java              # bean, singola casella (riga, colonna, stato)
│   ├── CellState.java         # enum degli stati possibili (WATER, SHIP, HIT, MISSED)
│   ├── BattleField.java       # modello dati, matrice di Cell
│   ├── Player.java            # bean, nome giocatore + il suo campo
│   ├── GridCsvReader.java     # legge un CSV e costruisce un BattleField
│   ├── GridCsvWriter.java     # scrive un BattleField su CSV (sovrascrive)
│   ├── ShootService.java      # logica di un colpo: A->M, N->C, affondamento, vittoria
│   ├── ShipPlacementService.java # genera automaticamente un campo con le navi posizionate
│   └── Main.java               # entry point, game loop a 2 giocatori
└── data/
    ├── giocatore1.csv          # campo di partenza del giocatore 1 (originale, non viene mai riscritto)
    ├── giocatore2.csv          # campo di partenza del giocatore 2 (originale, non viene mai riscritto)
    ├── giocatore1_stato.csv    # stato aggiornato del campo del giocatore 1, generato/riscritto ad ogni colpo subito
    └── giocatore2_stato.csv    # stato aggiornato del campo del giocatore 2, generato/riscritto ad ogni colpo subito
```

Ho tenuto le classi separate per responsabilità: chi legge il CSV non sa niente della logica di gioco, chi spara non sa niente di come i dati arrivano da file. Se un domani serve leggere da un altro formato basta cambiare `GridCsvReader` senza toccare il resto.

## Come si legge il CSV

Ogni cella è separata da virgola, ogni riga è una riga del campo:

```
A,A,A,A,N,N,N,A,A,A,A,A,A,A,A
A,A,A,A,A,A,A,A,A,A,A,A,A,A,A
...
```

- `A` = acqua
- `N` = nave
- `C` = nave colpita (dopo uno sparo andato a segno)
- `M` = colpo mancato (sparato su acqua)

## Come si esegue

Serve un JDK (io ho usato la 21, ma qualsiasi versione recente va bene). Servono anche due file CSV con le navi già posizionate, uno per giocatore (`data/giocatore1.csv` e `data/giocatore2.csv`). I due file `giocatore1_stato.csv` / `giocatore2_stato.csv` non servono crearli a mano: li genera il programma stesso al primo avvio (dentro `data/`) e li riscrive ad ogni colpo sparato.

Da terminale:

Dalla root del progetto (non da dentro `src/`, altrimenti i CSV non vengono trovati):

```bash
javac src/*.java -d out
java -cp out Main
```

Compilo i `.java` dentro `src/` mettendo i `.class` in una cartella `out` separata, ma lancio `java` restando nella root: così la working directory (da cui vengono cercati i CSV) resta quella giusta.

Se usi IntelliJ: attenzione alla working directory, di default punta alla root del progetto e non a `src/`. La cartella `data/` va messa lì (nella root), altrimenti va in `NoSuchFileException`. Si può cambiare da Edit Configurations se preferisci un'altra cartella.

## Cosa e' stato sistemato di recente

- **Validazione dei limiti**: riga/colonna sparate vengono ora ripetute finche' non rientrano in `0..14`, niente piu' `ArrayIndexOutOfBoundsException`.
- **Colpo ripetuto**: se spari due volte sulla stessa cella, il turno non viene piu' consumato, si ripete subito.
- **Generazione automatica delle navi**: non serve piu' creare i CSV a mano. Se `data/giocatore1.csv` o `data/giocatore2.csv` non esistono, `ShipPlacementService` genera un campo valido (con le quantita' di navi corrette, senza navi adiacenti) e lo salva automaticamente al primo avvio. La cartella `data/` viene creata da sola se manca.

## Note / cose ancora da sistemare

- Non c'e' ancora un modo per far scegliere a un giocatore dove posizionare le proprie navi manualmente: la generazione e' sempre casuale
- Nessun controllo che i due CSV letti da file abbiano davvero le quantita' di navi corrette (se uno modifica il CSV a mano puo' rompere le regole senza che il programma se ne accorga)
- Il log su console e' abbastanza verboso (stampa tutta la griglia ad ogni turno), potrebbe convenire pulire lo schermo o mostrare solo le righe cambiate

## Nota

Alcune parti di questo progetto (in particolare la gestione degli errori di lettura/scrittura dei CSV e il generatore automatico delle navi) le ho fatte con l'aiuto di Claude, chiedendo spiegazioni passo per passo di come funzionavano prima di integrarle.

## Perché queste scelte

Ho usato `Files.lines()` per leggere il CSV invece di un banale `BufferedReader` perché volevo provare lo Stream API, anche se qui con file così piccoli (15x15) la differenza di performance è praticamente nulla - è più che altro un esercizio.

Ho usato un enum (`CellState`) al posto di un semplice `char` per lo stato della cella: con il `char` non c'è niente che ti impedisca di scrivere uno stato non valido per errore, con l'enum sì, il compilatore te lo impedisce a monte.

Per la generazione automatica delle navi (`ShipPlacementService`), invece di un algoritmo "intelligente" ho usato un semplice tentativo casuale ripetuto: scelgo riga/colonna/orientamento a caso, controllo che la nave non esca dai bordi e non tocchi altre navi (nemmeno in diagonale), se non va bene riprovo. E' meno elegante di un algoritmo di backtracking vero, ma per una griglia 15x15 con poche navi trova sempre posto in pochissimi tentativi, quindi non vale la pena complicarlo.