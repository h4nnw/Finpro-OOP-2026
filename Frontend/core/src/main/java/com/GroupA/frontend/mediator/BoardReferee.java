package com.GroupA.frontend.mediator;

import com.GroupA.frontend.input.InputHandler;
import com.GroupA.frontend.model.MahjongBoard;
import com.GroupA.frontend.model.Tile;
import com.GroupA.frontend.pool.TilePool;

import java.util.ArrayList;
import java.util.List;

/**
 * Design Pattern: Mediator (Concrete Mediator)
 * Coordinates interactions between InputHandler, MahjongBoard, and TilePool.
 */
public class BoardReferee implements GameMediator {

    // =========================================================================
    // CONSTANTS
    // =========================================================================
    public static final int MAX_SHUFFLES = 5;

    // =========================================================================
    // UML ATTRIBUTES
    // =========================================================================
    private final MahjongBoard board;
    private final TilePool tilePool;
    private final InputHandler inputHandler;

    private Tile selectedTile;
    private int shufflesRemaining = MAX_SHUFFLES;
    private boolean boardCleared = false;
    private boolean gameOver = false;

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================
    public BoardReferee(MahjongBoard board, TilePool tilePool, InputHandler inputHandler) {
        this.board = board;
        this.tilePool = tilePool;
        this.inputHandler = inputHandler;

        if (this.board != null) {
            this.board.setMediator(this);
        }
        if (this.inputHandler != null) {
            this.inputHandler.setMediator(this);
        }
    }

    // =========================================================================
    // RUN LIFECYCLE & STATE GETTERS (for Main / GameHUD)
    // =========================================================================

    /**
     * Recycles any leftover active tiles into TilePool, loads the new layout,
     * and resets referee flags for a fresh game.
     */
    public void startNewGame(List<Tile> newTiles) {
        recycleRemainingTiles();
        selectedTile = null;
        shufflesRemaining = MAX_SHUFFLES;
        boardCleared = false;
        gameOver = false;

        if (board != null) {
            board.initializeBoard(newTiles);
            evaluateBoardState();
        }
    }

    public void recycleRemainingTiles() {
        if (board == null || tilePool == null) return;

        List<Tile> leftover = new ArrayList<>(board.getActiveTiles());
        board.getActiveTiles().clear();
        for (Tile tile : leftover) {
            tilePool.free(tile);
        }
    }

    public Tile getSelectedTile() {
        return selectedTile;
    }

    public int getShufflesRemaining() {
        return shufflesRemaining;
    }

    public boolean isBoardCleared() {
        return boardCleared;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public boolean isNoMovesLeft() {
        return board != null && board.isNoMovesLeft();
    }

    // =========================================================================
    // UML METHODS (from GameMediator)
    // =========================================================================
    @Override
    public void notify(Object sender, String event) {
        if (event == null || board == null || gameOver) {
            return;
        }

        switch (event) {
            case "TILE_CLICKED":
                handleTileClicked();
                break;

            case "SHUFFLE_CLICKED":
                handleShuffleClicked();
                break;

            case "TILES_MATCHED":
                evaluateBoardState();
                break;

            default:
                break;
        }
    }

    // =========================================================================
    // INTERNAL EVENT HANDLERS
    // =========================================================================
    private void handleTileClicked() {
        if (inputHandler == null) return;

        Tile clicked = inputHandler.getClickedTile();
        if (clicked == null || !board.isTileFree(clicked)) {
            return;
        }

        // 1. First tile selected
        if (selectedTile == null) {
            selectedTile = clicked;
            return;
        }

        // 2. Clicking the already-selected tile deselects it
        if (selectedTile == clicked) {
            selectedTile = null;
            return;
        }

        // 3. Second distinct free tile clicked -> attempt match
        Tile first = selectedTile;
        boolean matched = board.tryMatch(first, clicked);

        if (matched) {
            if (tilePool != null) {
                tilePool.free(first);
                tilePool.free(clicked);
            }
            selectedTile = null;
        } else {
            // Faces didn't match: switch selection to the newly clicked free tile
            selectedTile = clicked;
        }
    }

    private void handleShuffleClicked() {
        if (shufflesRemaining <= 0 || board.isBoardCleared()) {
            return;
        }

        selectedTile = null;
        shufflesRemaining--;
        board.shuffleRemaining();
        evaluateBoardState();
    }

    private void evaluateBoardState() {
        if (board.isBoardCleared()) {
            boardCleared = true;
            gameOver = true;
        } else if (board.isNoMovesLeft() && shufflesRemaining <= 0) {
            boardCleared = false;
            gameOver = true;
        }
    }
}
