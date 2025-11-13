import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChessServer {
    public static void main(String[] args) {
        int port = 12345;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Chess Server is running. Waiting for two players...");

            // Wait for Player 1 (White)
            Socket player1 = serverSocket.accept();
            System.out.println("Player 1 (White) connected from " + player1.getInetAddress());

            // Wait for Player 2 (Black)
            Socket player2 = serverSocket.accept();
            System.out.println("Player 2 (Black) connected from " + player2.getInetAddress());

            // Start a new thread to handle the game
            GameHandler game = new GameHandler(player1, player2);
            new Thread(game).start();

        } catch (IOException e) {
            System.out.println("Server exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
