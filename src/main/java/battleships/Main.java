package battleships;

import battleships.model.*;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Ggestisce il game loop a 2 giocatori
 * Ogni giocatore ha il proprio campo (letto da un CSV distinto) e a
 * turno spara sul campo DELL'AVVERSARIO leggendo riga/colonna da input
 */
public class Main {

    public static void main(String[] args) {
        GridCsvReader reader = new GridCsvReader();
        GridCsvWriter writer = new GridCsvWriter();
        ShootService shootService = new ShootService();
        Scanner scanner = new Scanner(System.in);

        // Ogni giocatore ha il proprio file CSV originale (le proprie navi)
        // e un proprio file di statondove verranno salvati i colpi subiti
        // Tutti i CSV stanno nella cartella data/ separata dal codice sorgente
        ShipPlacementService placementService = new ShipPlacementService();
        Player player1;
        Player player2;
        try {
            player1 = new Player("Giocatore 1", caricaOGenera(reader, writer, placementService, Path.of("data/giocatore1.csv")));
            player2 = new Player("Giocatore 2", caricaOGenera(reader, writer, placementService, Path.of("data/giocatore2.csv")));
        } catch (IOException e) {
            System.err.println("Errore durante la lettura/generazione dei CSV: " + e.getMessage());
            return;
        }

        Path statePath1 = Path.of("data/giocatore1_stato.csv");
        Path statePath2 = Path.of("data/giocatore2_stato.csv");
        try {
            writer.writeToFile(player1.getField(), statePath1);
            writer.writeToFile(player2.getField(), statePath2);
        } catch (IOException e) {
            System.err.println("Errore durante la scrittura dei file di stato: " + e.getMessage());
            return;
        }

        // Riferimento a "chi gioca ora" e "il suo avversario", cosi' nel
        // loop basta scambiarli
        Player current = player1;
        Player opponent = player2;
        Path opponentStatePath = statePath2;

        boolean gameOver = false;

        while (!gameOver) {
            System.out.println();
            System.out.println("Turno di " + current.getName());
            System.out.println();
            System.out.println("Il tuo campo (" + current.getName() + ") - colpi subiti finora:");
            current.getField().print();
            System.out.println();
            System.out.println("Campo dell'avversario (" + opponent.getName() + ") - cosa hai scoperto finora:");
            opponent.getField().printHidingShips();

            int row = leggiIndiceValido(scanner, "Riga (0-" + (opponent.getField().getSize() - 1) + "): ", opponent.getField().getSize());
            int column = leggiIndiceValido(scanner, "Colonna (0-" + (opponent.getField().getSize() - 1) + "): ", opponent.getField().getSize());

            CellState statoPrecedente = shootService.shoot(opponent.getField(), row, column);
            try {
                writer.writeToFile(opponent.getField(), opponentStatePath);
            } catch (IOException e) {
                System.err.println("Errore durante il salvataggio dello stato: " + e.getMessage());
                break;
            }

            if (statoPrecedente == CellState.HIT || statoPrecedente == CellState.MISSED) {
                // Colpo ripetuto: il turno NON viene consumato e si rigioca subito
                System.out.println("Cella gia' colpita in precedenza: il turno si ripete.");
                continue;
            }

            if (shootService.allShipsSunk(opponent.getField())) {
                System.out.println();
                System.out.println(current.getName() + " ha vinto! Tutte le navi di " + opponent.getName() + " sono affondate.");
                gameOver = true;
            } else {
                // Scambio i ruoli per il prossimo turno
                Player temp = current;
                current = opponent;
                opponent = temp;
                opponentStatePath = (opponent == player1) ? statePath1 : statePath2;
            }
        }

        scanner.close();
    }

    /**
     * Legge il campo da csvPath. Se il file non esiste, ne genera uno nuovo
     * con ShipPlacementService e lo salva li' (cosi' non serve piu' creare
     * i CSV a mano: al primo avvio vengono generati da soli).
     */
    private static BattleField caricaOGenera(GridCsvReader reader, GridCsvWriter writer,
                                             ShipPlacementService placementService, Path csvPath) throws IOException {
        try {
            return reader.readFromFile(csvPath);
        } catch (NoSuchFileException e) {
            System.out.println("File " + csvPath + " non trovato: genero un nuovo campo automaticamente.");
            BattleField field = placementService.generate(15);
            writer.writeToFile(field, csvPath);
            return field;
        }
    }

    /**
     * Legge un intero da input ripetendo la richiesta finche' l'utente
     * non inserisce un numero valido (gestisce l'input non numerico senza
     * far crashare il programma).
     */
    private static int leggiIntero(Scanner scanner, String messaggio) {
        while (true) {
            System.out.print(messaggio);
            String input = scanner.nextLine();
            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException e) {
                System.out.println("Inserisci un numero valido.");
            }
        }
    }

    /**
     * Come leggiIntero, ma ripete la richiesta finche' il valore non e'
     * compreso tra [0, dimensione-1]. Evita l'ArrayIndexOutOfBoundsException
     * se l'utente inserisce una riga/colonna fuori dal campo
     */
    private static int leggiIndiceValido(Scanner scanner, String messaggio, int dimensione) {
        while (true) {
            int valore = leggiIntero(scanner, messaggio);
            if (valore >= 0 && valore < dimensione) {
                return valore;
            }
            System.out.println("Valore fuori dal campo, inserisci un numero tra 0 e " + (dimensione - 1) + ".");
        }
    }
}
