package com.GroupA.frontend.model;

import com.GroupA.frontend.mediator.GameMediator;
import com.GroupA.frontend.observer.BoardObserver;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Design Pattern: Mediator (Colleague) & Observer (Subject / Observable)
 * Holds active tiles on the Solitaire Mahjong layout, enforces free-tile & matching rules,
 * tracks run score/completion state, and notifies registered BoardObservers.
 */
public class MahjongBoard {

    private static final long MATCH_POINTS = 100L; // nambah 100 tiap match (kalo jago)
    private static final long SHUFFLE_PENALTY = 50L; //woy kejauhan penaltinya gblk

    private GameMediator mediator;
    private final List<BoardObserver> observers = new ArrayList<>();
    private final List<Tile> activeTiles = new ArrayList<>();
    private long score = 0L;

    private int tileWidth = 1;
    private int tileHeight = 1;

    public MahjongBoard() {
    }

    public MahjongBoard(GameMediator mediator) {
        this.mediator = mediator;
    }

    public void setMediator(GameMediator mediator) {
        this.mediator = mediator;
    }

    public void setTileDimensions(int tileWidth, int tileHeight) {
        this.tileWidth = Math.max(1, tileWidth);
        this.tileHeight = Math.max(1, tileHeight);
    }

    public void initializeBoard(List<Tile> tiles) {
        activeTiles.clear();
        if (tiles != null) {
            activeTiles.addAll(tiles);
        }
        score = 0L;
        notifyTilesChanged();
        notifyScoreChanged();
    }

    public List<Tile> getActiveTiles() {
        return activeTiles;
    }

    public long getScore() {
        return score;
    }

    public void resetScore() {
        this.score = 0L;
        notifyScoreChanged();
    }

    public boolean isBoardCleared() {
        return activeTiles.isEmpty();
    }

    public boolean isNoMovesLeft() {
        return countAvailableMatches() == 0;
    }

    public int countAvailableMatches() {
        int matches = 0;
        int n = activeTiles.size();
        for (int i = 0; i < n; i++) {
            Tile a = activeTiles.get(i);
            if (!isTileFree(a)) continue;

            for (int j = i + 1; j < n; j++) {
                Tile b = activeTiles.get(j);
                if (isTileFree(b) && facesMatch(a.getFace(), b.getFace())) {
                    matches++;
                }
            }
        }
        return matches;
    }

    // =========================================================================
    // OBSERVER MANAGEMENT
    // =========================================================================
    public void addObserver(BoardObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(BoardObserver observer) {
        observers.remove(observer);
    }

    private void notifyTilesChanged() {
        for (BoardObserver observer : observers) {
            observer.onTilesChanged();
        }
    }

    private void notifyBoardShuffled() {
        for (BoardObserver observer : observers) {
            observer.onBoardShuffled();
        }
    }

    private void notifyScoreChanged() {
        for (BoardObserver observer : observers) {
            observer.onScoreChanged();
        }
    }

    // =========================================================================
    // UML METHODS
    // =========================================================================
    public boolean isTileFree(Tile tile) {
        if (tile == null || !tile.isActive()) {
            return false;
        }

        boolean leftBlocked = false;
        boolean rightBlocked = false;

        for (Tile other : activeTiles) {
            if (other == null || other == tile || !other.isActive()) {
                continue;
            }

            boolean overlapsY = other.getY() < tile.getY() + tileHeight
                && other.getY() + tileHeight > tile.getY();
            if (!overlapsY) {
                continue;
            }

            // Blocked from above (z + 1)
            if (other.getZ() == tile.getZ() + 1) {
                boolean overlapsX = other.getX() < tile.getX() + tileWidth
                    && other.getX() + tileWidth > tile.getX();
                if (overlapsX) {
                    return false;
                }
            }

            // Blocked on left or right neighbor on the same z layer
            if (other.getZ() == tile.getZ()) {
                if (other.getX() < tile.getX() && other.getX() + tileWidth >= tile.getX()) {
                    leftBlocked = true;
                }
                if (other.getX() > tile.getX() && other.getX() <= tile.getX() + tileWidth) {
                    rightBlocked = true;
                }
            }
        }

        return !(leftBlocked && rightBlocked);
    }

    public boolean tryMatch(Tile a, Tile b) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (!isTileFree(a) || !isTileFree(b)) {
            return false;
        }
        if (!facesMatch(a.getFace(), b.getFace())) {
            return false;
        }

        a.setActive(false);
        b.setActive(false);
        activeTiles.remove(a);
        activeTiles.remove(b);

        score += MATCH_POINTS;

        notifyTilesChanged();
        notifyScoreChanged();

        if (mediator != null) {
            mediator.notify(this, "TILES_MATCHED");
        }
        return true;
    }

    public void shuffleRemaining() {
        if (activeTiles.size() <= 1) {
            return;
        }

        boolean hadAvailableMatches = countAvailableMatches() > 0; //skips if available matches = 0

        List<String> remainingFaces = new ArrayList<>(activeTiles.size());
        for (Tile tile : activeTiles) {
            remainingFaces.add(tile.getFace());
        }

        Collections.shuffle(remainingFaces);

        for (int i = 0; i < activeTiles.size(); i++) {
            activeTiles.get(i).setFace(remainingFaces.get(i));
        }

        if (hadAvailableMatches) {
            // score deduction +30s to stopwatch
            score = Math.max(0L, score - SHUFFLE_PENALTY);
            notifyScoreChanged();
        }

        notifyBoardShuffled();
    }

    private boolean facesMatch(String faceA, String faceB) {
        if (faceA == null || faceB == null) {
            return false;
        }
        if (faceA.equalsIgnoreCase(faceB)) {
            return true;
        }
        String upperA = faceA.toUpperCase();
        String upperB = faceB.toUpperCase();
        return (upperA.startsWith("SEASON") && upperB.startsWith("SEASON"))
            || (upperA.startsWith("FLOWER") && upperB.startsWith("FLOWER"));
    }
}
