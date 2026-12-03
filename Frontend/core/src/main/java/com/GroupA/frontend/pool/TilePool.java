package com.GroupA.frontend.pool;

import com.GroupA.frontend.model.Tile;

import java.util.ArrayDeque;
import java.util.Deque;

public class TilePool {

    // =========================================================================
    // ATTRIBUTES
    // =========================================================================
    private final Deque<Tile> availableTiles = new ArrayDeque<>();

    // =========================================================================
    // UML METHODS
    // =========================================================================
    public Tile obtain(int x, int y, int z, String face) {
        Tile tile = availableTiles.pollFirst();
        if (tile == null) {
            tile = new Tile();
        }
        tile.init(x, y, z, face);
        return tile;
    }

    public void free(Tile tile) {
        if (tile == null) {
            return;
        }
        tile.reset();
        if (!availableTiles.contains(tile)) {
            availableTiles.offerLast(tile);
        }
    }
}
