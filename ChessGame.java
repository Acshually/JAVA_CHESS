import java.lang.Math;

public class ChessGame {

    private static final int SIZE = 8;
    private char[][] board;
    private int currentPlayer; // 1 for White, 2 for Black

    // --- Constructor to initialize the board ---
    public ChessGame() {
        this.board = new char[][]{
                {'r', 'n', 'b', 'q', 'k', 'b', 'n', 'r'},
                {'p', 'p', 'p', 'p', 'p', 'p', 'p', 'p'},
                {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
                {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
                {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
                {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
                {'P', 'P', 'P', 'P', 'P', 'P', 'P', 'P'},
                {'R', 'N', 'B', 'Q', 'K', 'B', 'N', 'R'}
        };
        // This is a correction from your C code, which had a few pieces misplaced
        // Let's use a standard setup.
        this.board = new char[][]{
            {'r', 'n', 'b', 'q', 'k', 'b', 'n', 'r'},
            {'p', 'p', 'p', 'p', 'p', 'p', 'p', 'p'},
            {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
            {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
            {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
            {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '},
            {'P', 'P', 'P', 'P', 'P', 'P', 'P', 'P'},
            {'R', 'N', 'B', 'Q', 'K', 'B', 'N', 'R'}
        };
        
        this.currentPlayer = 1; // White starts


        
    }

    public String getBoardStateString() {
        StringBuilder boardString = new StringBuilder();
        boardString.append("BOARD_UPDATE\n"); // Add a prefix so the client knows this is a board
        boardString.append("         a   b   c   d   e   f   g   h     \n");
        boardString.append("       |---|---|---|---|---|---|---|---|  \n");
        for (int y = 0; y < SIZE; y++) {
            boardString.append("     ").append(8 - y).append(" | ");
            for (int x = 0; x < SIZE; x++) {
                boardString.append(board[y][x]).append(" | ");
            }
            boardString.append(8 - y).append("\n");
            if (y < SIZE - 1) {
                boardString.append("       |---|---|---|---|---|---|---|---|   \n");
            }
        }
        boardString.append("       |---|---|---|---|---|---|---|---|  \n");
        boardString.append("         a   b   c   d   e   f   g   h     \n");
        return boardString.toString();
    }

    // --- Public "API" Method ---
    // This is the main method your GameHandler will call.
    // It returns a status string.
    public synchronized String makeMove(String moveNotation, int player) {
        if (player != this.currentPlayer) {
            return "ERROR:Not your turn.";
        }

        if (moveNotation == null || moveNotation.length() != 4) {
            return "ERROR:Invalid move format. Use 'e2e4'.";
        }

        char startFile = moveNotation.charAt(0);
        char startRank = moveNotation.charAt(1);
        char endFile = moveNotation.charAt(2);
        char endRank = moveNotation.charAt(3);

        int startX = fileToIndex(startFile);
        int startY = rankToIndex(startRank);
        int endX = fileToIndex(endFile);
        int endY = rankToIndex(endRank);

        if (!isOnBoard(startX, startY) || !isOnBoard(endX, endY)) {
            return "ERROR:Move is out of bounds.";
        }

        char piece = board[startY][startX];
        if (piece == ' ') {
            return "ERROR:No piece at starting position.";
        }

        // Check if the piece belongs to the current player
        if ((player == 1 && Character.isLowerCase(piece)) ||
            (player == 2 && Character.isUpperCase(piece))) {
            return "ERROR:That is not your piece.";
        }
        
        // Check for capturing own piece
        char targetPiece = board[endY][endX];
        if (targetPiece != ' ' && 
           ((player == 1 && Character.isUpperCase(targetPiece)) || 
            (player == 2 && Character.isLowerCase(targetPiece)))) {
            return "ERROR:Cannot capture your own piece.";
        }

        if (!isValidMove(startX, startY, endX, endY, piece)) {
            return "ERROR:Invalid move for " + piece + ".";
        }

        // --- Simulate the move to check for self-check ---
        char capturedPiece = board[endY][endX];
        board[endY][endX] = piece;
        board[startY][startX] = ' ';

        int kingX = 0, kingY = 0;
        int[] kingPos = findKing(this.currentPlayer);
        kingX = kingPos[0];
        kingY = kingPos[1];

        if (isKingInCheck(kingX, kingY, this.currentPlayer)) {
            // Revert the move
            board[startY][startX] = piece;
            board[endY][endX] = capturedPiece;
            return "ERROR:Invalid move, your King is in check!";
        }

        // --- Move is valid and safe ---
        
        // TODO: Handle Pawn Promotion.
        // For now, we'll auto-queen.
        if (Character.toLowerCase(piece) == 'p') {
            if (endY == 0 && this.currentPlayer == 1) { // White promotion
                board[endY][endX] = 'Q';
            } else if (endY == 7 && this.currentPlayer == 2) { // Black promotion
                board[endY][endX] = 'q';
            }
        }
        
        // Switch player
        this.currentPlayer = (this.currentPlayer == 1) ? 2 : 1;
        
        // --- Check if the *new* player is in checkmate ---
        int[] nextKingPos = findKing(this.currentPlayer);
        if (isCheckmate(nextKingPos[0], nextKingPos[1], this.currentPlayer)) {
            return "CHECKMATE";
        }

        // Check if the *new* player is in check
        if (isKingInCheck(nextKingPos[0], nextKingPos[1], this.currentPlayer)) {
            return "CHECK";
        }
        
        // If nothing special, the move is just OK.
        return "OK";
    }

    // --- Ported C Logic (now as private Java methods) ---

    private int fileToIndex(char file) {
        return file - 'a';
    }

    private int rankToIndex(char rank) {
        return SIZE - (rank - '0');
    }

    private boolean isOnBoard(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private boolean isSlidePathClear(int startX, int startY, int endX, int endY) {
        int dx = (endX - startX);
        int dy = (endY - startY);

        int stepX = (dx != 0) ? dx / Math.abs(dx) : 0;
        int stepY = (dy != 0) ? dy / Math.abs(dy) : 0;

        int x = startX + stepX;
        int y = startY + stepY;

        while (x != endX || y != endY) {
            if (board[y][x] != ' ') {
                return false; // Path is blocked
            }
            x += stepX;
            y += stepY;
        }
        return true;
    }

    private boolean isJumpMoveValid(int startX, int startY, int endX, int endY) {
        int dx = Math.abs(endX - startX);
        int dy = Math.abs(endY - startY);
        return (dx == 2 && dy == 1) || (dx == 1 && dy == 2);
    }

    private boolean isValidMove(int startX, int startY, int endX, int endY, char piece) {
        int dx = endX - startX;
        int dy = endY - startY;

        switch (Character.toLowerCase(piece)) {
            case 'p': // Pawn
                if (piece == 'P') { // White pawn
                    // Normal 1-step move
                    if (dx == 0 && dy == -1 && board[endY][endX] == ' ') return true;
                    // First 2-step move
                    if (startY == 6 && dx == 0 && dy == -2 && board[endY][endX] == ' ' && board[startY - 1][endX] == ' ') return true;
                    // Capture
                    if (Math.abs(dx) == 1 && dy == -1 && Character.isLowerCase(board[endY][endX])) return true;
                } else { // Black pawn
                    // Normal 1-step move
                    if (dx == 0 && dy == 1 && board[endY][endX] == ' ') return true;
                    // First 2-step move
                    if (startY == 1 && dx == 0 && dy == 2 && board[endY][endX] == ' ' && board[startY + 1][endX] == ' ') return true;
                    // Capture
                    if (Math.abs(dx) == 1 && dy == 1 && Character.isUpperCase(board[endY][endX])) return true;
                }
                return false; // En passant not implemented

            case 'r': // Rook
                return (dx == 0 || dy == 0) && isSlidePathClear(startX, startY, endX, endY);
            case 'b': // Bishop
                return (Math.abs(dx) == Math.abs(dy)) && isSlidePathClear(startX, startY, endX, endY);
            case 'q': // Queen
                return (dx == 0 || dy == 0 || Math.abs(dx) == Math.abs(dy)) && isSlidePathClear(startX, startY, endX, endY);
            case 'k': // King
                return Math.abs(dx) <= 1 && Math.abs(dy) <= 1; // Castling not implemented
            case 'n': // Knight
                return isJumpMoveValid(startX, startY, endX, endY);
        }
        return false;
    }

    private int[] findKing(int player) {
        char king = (player == 1) ? 'K' : 'k';
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (board[y][x] == king) {
                    return new int[]{x, y};
                }
            }
        }
        return new int[]{-1, -1}; // Should never happen
    }

    private boolean isKingInCheck(int kingX, int kingY, int player) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                char piece = board[y][x];
                if (piece == ' ') continue;

                // Check if the piece belongs to the opponent
                if ((player == 1 && Character.isLowerCase(piece)) ||
                    (player == 2 && Character.isUpperCase(piece))) {
                    
                    // Check if this opponent piece can legally move to the king's square
                    if (isValidMove(x, y, kingX, kingY, piece)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isCheckmate(int kingX, int kingY, int player) {
        if (!isKingInCheck(kingX, kingY, player)) {
            return false; // Not in check, so can't be checkmate
        }
        return !canPlayerMakeAnyValidMove(player);
    }
    
    private boolean canPlayerMakeAnyValidMove(int player) {
        for (int startY = 0; startY < SIZE; startY++) {
            for (int startX = 0; startX < SIZE; startX++) {
                char piece = board[startY][startX];

                // Skip if not the player's piece
                if (piece == ' ' ||
                    (player == 1 && Character.isLowerCase(piece)) ||
                    (player == 2 && Character.isUpperCase(piece))) {
                    continue;
                }

                // Try moving this piece to every square on the board
                for (int endY = 0; endY < SIZE; endY++) {
                    for (int endX = 0; endX < SIZE; endX++) {
                        
                        // Check if the move is pseudo-legal
                        if (!isValidMove(startX, startY, endX, endY, piece)) {
                            continue;
                        }

                        // Check for capturing own piece (isValidMove should catch, but double-check)
                        char targetPiece = board[endY][endX];
                         if (targetPiece != ' ' && 
                           ((player == 1 && Character.isUpperCase(targetPiece)) || 
                            (player == 2 && Character.isLowerCase(targetPiece)))) {
                             continue;
                         }

                        // Simulate the move
                        char capturedPiece = board[endY][endX];
                        board[endY][endX] = piece;
                        board[startY][startX] = ' ';

                        int[] kingPos = findKing(player);
                        boolean stillInCheck = isKingInCheck(kingPos[0], kingPos[1], player);

                        // Undo the move
                        board[startY][startX] = piece;
                        board[endY][endX] = capturedPiece;

                        if (!stillInCheck) {
                            return true; // Found a valid move that gets king out of check
                        }
                    }
                }
            }
        }
        return false; // No valid moves found
    }
}