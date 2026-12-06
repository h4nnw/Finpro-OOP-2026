package com.GroupA.frontend.input;

import com.GroupA.frontend.mediator.GameMediator;
import com.GroupA.frontend.model.Tile;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.GroupA.frontend.assets.AssetManager;
import com.badlogic.gdx.audio.Sound;

import java.util.List;

/**
 * Design Pattern: Mediator (Colleague)
 * Captures player clicks on tiles and UI controls (such as Shuffle) and notifies GameMediator.
 */
public class InputHandler extends InputAdapter {

    // TODO: Declare - mediator : GameMediator
    private GameMediator mediator;
    private Tile clickedTile;
    private List<Tile> activeTiles;
    private float tileWidth = 48f;
    private float tileHeight = 64f;
    private Viewport viewport;
    private final Vector2 touchPoint = new Vector2();

    // CONSTRUCTORS & LIBGDX INPUT WIRING
    // TODO: Implement constructor / setter for GameMediator and hook into LibGDX input processing
    public InputHandler() {
        registerInputProcessor();
    }

    public InputHandler(GameMediator mediator) {
        this.mediator = mediator;
        registerInputProcessor();
    }

    public void setMediator(GameMediator mediator) {
        this.mediator = mediator;
    }

    public void setViewport(Viewport viewport) {
        this.viewport = viewport;
    }

    public void setBoardTiles(List<Tile> activeTiles, float tileWidth, float tileHeight) {
        this.activeTiles = activeTiles;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
    }

    public Tile getClickedTile() {
        return clickedTile;
    }

    private void registerInputProcessor() {
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(this);
        }
    }
    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button != Input.Buttons.LEFT || activeTiles == null) {
            return false;
        }

        float worldX;
        float worldY;
        if (viewport != null) {
            touchPoint.set(screenX, screenY);
            viewport.unproject(touchPoint);
            worldX = touchPoint.x;
            worldY = touchPoint.y;
        } else {
            // Flip Y from top-left screen coordinates to bottom-left LibGDX world coordinates
            worldX = screenX;
            worldY = Gdx.graphics.getHeight() - screenY;
        }

        Tile topHit = null;
        for (Tile tile : activeTiles) {
            if (tile == null || !tile.isActive()) continue;

            float drawX = tile.getX() + tile.getZ() * 4f;
            float drawY = tile.getY() + tile.getZ() * 4f;

            if (worldX >= drawX && worldX <= drawX + tileWidth
                && worldY >= drawY && worldY <= drawY + tileHeight) {
                if (topHit == null || tile.getZ() > topHit.getZ()) {
                    topHit = tile;
                }
            }
        }

        if (topHit != null) {
            onTileClick(topHit);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.R) {
            onShuffleClick();
            return true;
        }
        return false;
    }

    // =========================================================================
    // UML METHODS
    // =========================================================================
    // TODO: Implement + onTileClick(tile) : void
    //       Triggered when the player clicks a Tile; forward the interaction to mediator.notify(...).
    public void onTileClick(Tile tile) {
        if (tile == null || !tile.isActive()) return;
        this.clickedTile = tile;

        Sound tickSound = AssetManager.getInstance().getSound("tick");
        if (tickSound != null) {
            tickSound.play(0.8f);
        }
        

        if (mediator != null) {
            mediator.notify(this, "TILE_CLICKED");
        }
    }

    public void onShuffleClick() {
        if (mediator != null) {
            mediator.notify(this, "SHUFFLE_CLICKED");
        }
    }
    // TODO: Implement + onShuffleClick() : void
    //       Triggered when the player clicks the Shuffle button; forward the event to mediator.notify(...).
}
