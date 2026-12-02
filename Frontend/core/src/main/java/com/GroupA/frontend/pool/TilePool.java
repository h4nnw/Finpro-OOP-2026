package com.GroupA.frontend.pool;

import com.GroupA.frontend.model.Tile;

import java.util.ArrayDeque;
import java.util.Deque;

public class TilePool {

    // =========================================================================
    // ATTRIBUTES
    // =========================================================================
    // TODO: Declare a collection/queue of inactive Tile objects available for reuse
    private final Deque<Tile> availableTiles = new ArrayDeque<>();

    // =========================================================================
    // UML METHODS
    // =========================================================================
    // TODO: Implement + obtain(x, y, z, face) : Tile
    //       Reuse an available Tile from the pool (or instantiate a new Tile if the pool is empty),
    //       configure its (x, y, z, face) and set active = true, then return it.
    public Tile obtain(int x, int y, int z, String face) {
        Tile tile = availableTiles.pollFirst();
        if (tile == null) {
            tile = new Tile();
        }
        tile.init(x, y, z, face);
        return tile;
    }

    // TODO: Implement + free(tile) : void
    //       Call tile.reset() on the matched/removed Tile and return it to the pool collection.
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
