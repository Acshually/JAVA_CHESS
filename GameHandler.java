import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class GameHandler implements Runnable {

    private Socket whitePlayer;
    private Socket blackPlayer;
    private BufferedReader whiteIn;
    private PrintWriter whiteOut;
    private BufferedReader blackIn;
    private PrintWriter blackOut;
    private ChessGame game;

    public GameHandler(Socket player1, Socket player2) {
        this.whitePlayer = player1;
        this.blackPlayer = player2;
        this.game = new ChessGame();
    }

    @Override
    public void run() {
        try {
            whiteIn = new BufferedReader(new InputStreamReader(whitePlayer.getInputStream()));
            whiteOut = new PrintWriter(whitePlayer.getOutputStream(), true);
            blackIn = new BufferedReader(new InputStreamReader(blackPlayer.getInputStream()));
            blackOut = new PrintWriter(blackPlayer.getOutputStream(), true);

            // Send starting messages
            whiteOut.println("GAME_START:You are White. It is your turn.");
            blackOut.println("GAME_START:You are Black. Wait for White's move.");
            
            // --- NEW: Send the initial board state ---
            String initialBoard = game.getBoardStateString();
            whiteOut.println(initialBoard);
            blackOut.println(initialBoard);
            
            int currentPlayer = 1; // Start with White

            while (true) {
                if (currentPlayer == 1) {
                    handleTurn(whiteOut, whiteIn, blackOut, 1);
                    currentPlayer = 2;
                } else {
                    handleTurn(blackOut, blackIn, whiteOut, 2);
                    currentPlayer = 1;
                }
            }

        } catch (IOException e) {
            String disconnectMsg = (e.getMessage().contains("resigned") || e.getMessage().contains("Checkmate")) 
                                 ? e.getMessage() 
                                 : "Player disconnected.";
            System.out.println(disconnectMsg);
        } finally {
            closeConnections();
        }
    }

    // Helper method to handle a single player's turn
    private void handleTurn(PrintWriter playerOut, BufferedReader playerIn,
                            PrintWriter opponentOut, int playerNum) throws IOException {
        
        String playerName = (playerNum == 1) ? "White" : "Black";

        // Loop until this player makes a valid move
        while (true) {
            playerOut.println("TURN:Your move.");
            String move = playerIn.readLine();

            if (move == null || move.equalsIgnoreCase("exit")) {
                opponentOut.println("GAME_OVER:" + playerName + " resigned.");
                throw new IOException(playerName + " resigned.");
            }

            // Process the move using the engine
            String result = game.makeMove(move, playerNum);

            if (result.startsWith("ERROR:")) {
                playerOut.println(result);
                continue; // Ask same player for move again
            }

            // --- Move was VALID! ---
            // 1. Get the new board state
            String boardState = game.getBoardStateString();
            
            // 2. Send the board to BOTH players
            playerOut.println(boardState);
            opponentOut.println(boardState);

            // 3. Send the opponent their "OPPONENT_MOVE" message
            opponentOut.println("OPPONENT_MOVE:" + move);


            // 4. Handle Checkmate or Check
            if (result.equals("CHECKMATE")) {
                playerOut.println("GAME_OVER:Checkmate! You win!");
                opponentOut.println("GAME_OVER:Checkmate! You lose.");
                throw new IOException("Checkmate");
            }
            if (result.equals("CHECK")) {
                opponentOut.println("STATUS:Your King is in check!");
            }
            
            break; // Valid move was made, exit this loop to switch turns
        }
    }

    private void closeConnections() {
        try {
            if (whitePlayer != null) whitePlayer.close();
            if (blackPlayer != null) blackPlayer.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}