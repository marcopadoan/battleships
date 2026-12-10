# Battleships REST API

Progetto Java per la gestione di una partita a battaglia navale tramite servizi REST. I campi dei giocatori e lo stato delle partite vengono letti e salvati in file CSV; non viene usato alcun database.

## Modello

- `Player`: giocatore identificato dal nome e associato al proprio campo.
- `BattleField`: campo quadrato 15×15 composto da celle.
- `Cell`: posizione e stato della cella (`A` acqua, `N` nave, `C` colpita, `M` mancata).
- `GameSession`: identificativo, partecipanti, turno, stato, vincitore e campi della partita.
- `GameStatus`: stato della partita (`IN_PROGRESS` o `FINISHED`).

Il flusso di gioco riusa i servizi di validazione CSV e di tiro già presenti nel progetto. Una partita viene creata caricando `data/<nome-giocatore>.csv` per entrambi i partecipanti. I nomi ammessi contengono da 1 a 24 lettere, numeri, trattini o underscore.

## Avvio

Requisiti: JDK 17+ e Maven 3.8+.

```bash
mvn compile exec:java
```

Il server parte su `http://localhost:8080`; l'API ha prefisso `/api`. Per cambiare porta o cartella dei CSV:

```bash
PORT=8081 BATTLESHIPS_DATA_DIR=/percorso/ai/dati mvn compile exec:java
```

Per impostazione predefinita il server ascolta solo su `127.0.0.1`. Il progetto è una demo didattica senza login: il valore `player` identifica il turno, quindi non va esposto su una rete pubblica.

I CSV originali restano in `data/`. Per ogni partita vengono creati `data/games/<id>_player1.csv`, `data/games/<id>_player2.csv` e `data/games/<id>_meta.csv`. I primi due conservano i colpi e le navi; il file dei metadati conserva giocatori, turno, stato e vincitore. Riavviando il server, le partite si possono rileggere dai file.

## Servizi REST

Tutte le risposte sono JSON. Le risposte riuscite usano la forma `{"status":"ok","data":...}`; gli errori riportano `status`, `error` e `message`.

| Risorsa | Metodo e percorso | Descrizione |
| --- | --- | --- |
| Partite | `GET /api/games` | Elenca le partite salvate. |
| Partite | `POST /api/games` | Crea una partita caricando i CSV dei due giocatori. Risponde `201 Created`. |
| Partita | `GET /api/games/{id}` | Legge partecipanti, turno, stato e vincitore. |
| Campi | `GET /api/games/{id}/boards?player={nome}` | Legge i due campi dal punto di vista del giocatore; le navi avversarie non colpite sono nascoste. |
| Tiro | `POST /api/games/{id}/shots` | Effettua un tiro, aggiorna turno e partita e salva i CSV. |

`POST /api/games` richiede `player1` e `player2`. `POST /api/games/{id}/shots` richiede `player`, `row` e `column`; riga e colonna sono numeri da 0 a 14. Un tiro ripetuto restituisce `REPEATED` e non consuma il turno. Un tiro fuori griglia dà `400`; turno errato o partita finita danno `409`.

## Prova rapida con cURL

Avviare il server in un terminale, poi eseguire le chiamate dalla cartella del progetto. Entrambi i CSV di esempio sono già inclusi.

```bash
# Crea una partita e conserva l'ID restituito
GAME=$(curl -s -X POST http://localhost:8080/api/games \
  -H 'Content-Type: application/json' \
  -d '{"player1":"giocatore1","player2":"giocatore2"}')
echo "$GAME"
ID=$(echo "$GAME" | python3 -c 'import json,sys; print(json.load(sys.stdin)["data"]["id"])')

# Elenco e dettaglio partita
curl -i http://localhost:8080/api/games
curl -i "http://localhost:8080/api/games/$ID"

# Campi visti dal giocatore 1 (le navi avversarie non colpite sono oscurate)
curl -i "http://localhost:8080/api/games/$ID/boards?player=giocatore1"

# Tiro del giocatore di turno
curl -i -X POST "http://localhost:8080/api/games/$ID/shots" \
  -H 'Content-Type: application/json' \
  -d '{"player":"giocatore1","row":0,"column":0}'
```

Per provare tutti gli endpoint e i casi di errore principali, avviare `scripts/test-api.sh` (richiede `curl`, `python3` e Maven). Lo script usa una cartella temporanea, non modifica i CSV di esempio e termina il server al termine.

## Struttura

```text
src/main/java/battleships/
├── BattleshipsServer.java
├── model/       # modelli, regole e lettura/scrittura CSV dei campi
├── persistence/ # repository basato su file CSV
└── rest/        # risorsa REST e mapping JSON
data/            # campi CSV iniziali dei giocatori
```
