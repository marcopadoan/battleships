#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP_DIR="$(mktemp -d)"
PORT="${PORT:-18080}"
BASE_URL="http://127.0.0.1:${PORT}/api"
SERVER_PID=""
cleanup() {
  if [[ -n "$SERVER_PID" ]]; then
    kill "$SERVER_PID" 2>/dev/null || true
    wait "$SERVER_PID" 2>/dev/null || true
  fi
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

cp "$ROOT/data/giocatore1.csv" "$TMP_DIR/giocatore1.csv"
cp "$ROOT/data/giocatore2.csv" "$TMP_DIR/giocatore2.csv"
(cd "$ROOT" && BATTLESHIPS_DATA_DIR="$TMP_DIR" PORT="$PORT" mvn -q compile exec:java >"$TMP_DIR/server.log" 2>&1) &
SERVER_PID=$!

ready=0
for _ in $(seq 1 60); do
  if curl -fsS "$BASE_URL/games" >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 1
done
if [[ "$ready" != 1 ]]; then
  cat "$TMP_DIR/server.log"
  echo "Server REST non avviato." >&2
  exit 1
fi

check_code() {
  local expected="$1"
  shift
  local actual
  actual="$(curl -sS -o "$TMP_DIR/response.json" -w '%{http_code}' "$@")"
  if [[ "$actual" != "$expected" ]]; then
    cat "$TMP_DIR/response.json" >&2
    echo "HTTP $actual ricevuto, atteso $expected." >&2
    exit 1
  fi
}

check_code 201 -X POST "$BASE_URL/games" -H 'Content-Type: application/json' \
  -d '{"player1":"giocatore1","player2":"giocatore2"}'
GAME_ID="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["data"]["id"])' "$TMP_DIR/response.json")"
check_code 200 "$BASE_URL/games"
check_code 200 "$BASE_URL/games/$GAME_ID"
check_code 200 "$BASE_URL/games/$GAME_ID/boards?player=giocatore1"
python3 - "$TMP_DIR/response.json" <<'PY'
import json, sys
boards = json.load(open(sys.argv[1]))["data"]
assert any("N" in row for row in boards["yours"]), "Il campo del giocatore non contiene le sue navi"
assert all("N" not in row for row in boards["theirs"]), "Le navi avversarie non sono nascoste"
PY

check_code 409 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore2","row":0,"column":0}'
check_code 400 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore1","row":15,"column":0}'
check_code 400 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore1","row":4294967296,"column":0}'
check_code 200 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore1","row":0,"column":0}'
python3 - "$TMP_DIR/response.json" <<'PY'
import json, sys
assert json.load(open(sys.argv[1]))["data"]["result"] == "MISSED"
PY
check_code 200 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore2","row":0,"column":0}'
check_code 200 -X POST "$BASE_URL/games/$GAME_ID/shots" -H 'Content-Type: application/json' \
  -d '{"player":"giocatore1","row":0,"column":0}'
python3 - "$TMP_DIR/response.json" <<'PY'
import json, sys
assert json.load(open(sys.argv[1]))["data"]["result"] == "REPEATED"
PY
check_code 200 "$BASE_URL/games/$GAME_ID/boards?player=giocatore1"
python3 - "$TMP_DIR/response.json" <<'PY'
import json, sys
boards = json.load(open(sys.argv[1]))["data"]
assert boards["yours"][0].split(",")[0] == "M", "Il tiro sul campo proprio non è stato ricaricato dal CSV"
assert boards["theirs"][0].split(",")[0] == "M", "Il tiro sul campo avversario non è stato ricaricato dal CSV"
PY

test "$(find "$TMP_DIR/games" -name '*_meta.csv' | wc -l)" -eq 1
test "$(find "$TMP_DIR/games" -name '*_player*.csv' | wc -l)" -eq 2
echo "OK: creazione, elenco, dettaglio, campi, tiro, validazione turno/coordinate e persistenza CSV."
