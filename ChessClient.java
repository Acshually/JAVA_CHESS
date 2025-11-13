import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class ChessClient {

    public static void main(String[] args) {
        String host = "localhost"; // or server IP
        int port = 12345;

        try (
            Socket socket = new Socket(host, port);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            Scanner consoleIn = new Scanner(System.in)
        ) {
            System.out.println("Connected to chess server. Waiting for another player...");

            // Start a new thread to listen for server messages
            new Thread(() -> {
                try {
                    String serverMessage;
                    StringBuilder boardBuilder = new StringBuilder();

                    while ((serverMessage = in.readLine()) != null) {
                        
                        // --- UPDATED LOGIC ---
                        
                        if (serverMessage.startsWith("BOARD_UPDATE")) {
                            // This is the start of a board message
                            boardBuilder.setLength(0); // Clear the builder
                            // The line "BOARD_UPDATE" is consumed, we'll print the rest
                        } else if (serverMessage.contains("|") || serverMessage.contains(" a   b   c")) {
                            // This is part of a board
                            boardBuilder.append(serverMessage).append("\n");
                        } else {
                            // This is a normal message
                            
                            // If we just finished printing a board, print it now
                            if (boardBuilder.length() > 0) {
                                System.out.println(boardBuilder.toString());
                                boardBuilder.setLength(0); // Clear it
                            }
                            
                            // Print the normal message
                            System.out.println("Server: " + serverMessage);
                            
                            if (serverMessage.startsWith("GAME_OVER")) {
                                System.out.println("Game is over. Disconnecting.");
                                break; // Exit listener thread
                            }
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Connection to server lost.");
                } finally {
                     System.out.println("Listener thread stopping.");
                }
            }).start();

            // Main thread: read user input and send to server
            String userInput;
            while (consoleIn.hasNextLine()) {
                userInput = consoleIn.nextLine();
                out.println(userInput); // Send the move to the server
                if (userInput.equalsIgnoreCase("exit")) {
                    break;
                }
            }

        } catch (IOException e) {
            System.out.println("Client exception: " + e.getMessage());
        } finally {
            System.out.println("Client shutting down.");
        }
    }
}