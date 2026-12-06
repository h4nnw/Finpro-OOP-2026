package com.GroupA.frontend;

import com.GroupA.frontend.assets.AssetManager;
import com.GroupA.frontend.input.InputHandler;
import com.GroupA.frontend.mediator.BoardReferee;
import com.GroupA.frontend.model.MahjongBoard;
import com.GroupA.frontend.model.Tile;
import com.GroupA.frontend.network.LeaderBoardFacade;
import com.GroupA.frontend.network.PlayerSession;
import com.GroupA.frontend.observer.BoardObserver;
import com.GroupA.frontend.pool.TilePool;
import com.GroupA.frontend.ui.AccountOverlay;
import com.GroupA.frontend.ui.GameHUD;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 - Main LibGDX Application entry point (corresponds to MahjongGame in the UML diagram).
 - Launched by Lwjgl3Launcher.
 */
public class Main extends ApplicationAdapter {

    // =========================================================================
    // ATTRIBUTES & SCOREBOARD CONSTANTS
    // =========================================================================
    private static final String PREFS_NAME = "somahjong-account";
    private static final String PREF_LAST_USERNAME = "lastUsername";
    private static final String SHUFFLE_PENALTY_STATUS = "+30s shuffle penalty";
    private static final int LEADERBOARD_SIZE = 5;

    private static final int TILE_WIDTH = 42;
    private static final int TILE_HEIGHT = 50;
    private static final float TILE_DRAW_WIDTH = 49f;
    private static final float TILE_DRAW_HEIGHT = 57f;
    private static final float TILE_DRAW_OFFSET_X = -2f;
    private static final float TILE_DRAW_OFFSET_Y = -2f;
    private static final float Z_OFFSET_X = -4f;
    private static final float Z_OFFSET_Y = 4f;
    private static final int TILE_FACE_COUNT = 21;
    private static final String BGM_KEY = "Olivia Rodrigo Instruments";
    private static final float BGM_VOLUME = 0.35f;

    private static final Color SELECTED_TILE_TINT = new Color(1f, 0.92f, 0.45f, 1f);
    private static final Color BLOCKED_TILE_TINT = new Color(0.62f, 0.62f, 0.68f, 1f);

    private static final Comparator<Tile> TILE_DRAW_ORDER = (a, b) -> {
        int zCmp = Integer.compare(a.getZ(), b.getZ());
        if (zCmp != 0) return zCmp;
        int yCmp = Integer.compare(a.getY(), b.getY());
        if (yCmp != 0) return yCmp;
        return Integer.compare(a.getX(), b.getX());
    };

    private enum BoardShape {
        FLOWER,
        BUTTERFLY,
        BIRD,
        MUSIC
    }

    private static final class TileSlot {
        final int x;
        final int y;
        final int z;

        TileSlot(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private LeaderBoardFacade scoreboard;
    private PlayerSession currentSession;
    private AccountOverlay accountOverlay;
    private boolean scoreSubmitted = false;

    private SpriteBatch batch;
    private Viewport viewport;
    private Stage stage;

    private TilePool tilePool;
    private MahjongBoard board;
    private InputHandler inputHandler;
    private BoardReferee referee;
    private GameHUD gameHUD;

    private final Vector2 hudTouchPoint = new Vector2();
    private final List<Tile> renderOrder = new ArrayList<>();
    private BoardShape currentShape = BoardShape.FLOWER;
    private int lastObservedTileCount = 0;
    private int lastObservedMatchesAvailable = 0;
    private boolean startingNewGame = false;

    @Override
    public void create() {
        AssetManager assets = AssetManager.getInstance();
        assets.init();
        assets.startMusic(BGM_KEY, BGM_VOLUME);

        batch = new SpriteBatch();
        viewport = new FitViewport(GameHUD.WORLD_WIDTH, GameHUD.WORLD_HEIGHT);
        stage = new Stage(viewport, batch);

        tilePool = new TilePool();
        board = new MahjongBoard();
        board.setTileDimensions(TILE_WIDTH, TILE_HEIGHT);

        inputHandler = new InputHandler();
        inputHandler.setViewport(viewport);

        BitmapFont titleFont = new BitmapFont();
        titleFont.getData().setScale(2.2f);
        BitmapFont uiFont = new BitmapFont();
        uiFont.getData().setScale(1.25f);

        gameHUD = new GameHUD(
            viewport,
            titleFont,
            uiFont,
            board::getScore,
            () -> board.getActiveTiles().size(),
            board::countAvailableMatches
        );
        gameHUD.setButtonTextures(
            assets.getTexture("btn"),
            assets.getTexture("btn_shapes")
        );
        gameHUD.setOnShapeSelected(shapeName -> {
            currentShape = parseShape(shapeName);
            startNewGame();
        });

        board.addObserver(gameHUD);
        board.addObserver(new BoardObserver() {
            @Override
            public void onTilesChanged() {
                int currentCount = board.getActiveTiles().size();
                if (!startingNewGame && currentCount < lastObservedTileCount) {
                    gameHUD.recordMove();
                    if (SHUFFLE_PENALTY_STATUS.equals(gameHUD.getScoreboardStatus())) {
                        gameHUD.setScoreboardStatus("");
                    }
                }
                lastObservedTileCount = currentCount;
                lastObservedMatchesAvailable = board.countAvailableMatches();
            }

            @Override
            public void onBoardShuffled() {
                boolean penalized = lastObservedMatchesAvailable > 0;
                lastObservedMatchesAvailable = board.countAvailableMatches();
                if (referee != null && !referee.isGameOver()) {
                    if (board.isNoMovesLeft()) {
                        gameHUD.setScoreboardStatus("No moves! Click Reshuffle");
                    } else if (penalized) {
                        gameHUD.setScoreboardStatus(SHUFFLE_PENALTY_STATUS);
                    } else {
                        gameHUD.setScoreboardStatus("");
                    }
                }
            }

            @Override
            public void onScoreChanged() {
            }
        });

        referee = new BoardReferee(board, tilePool, inputHandler);
        scoreboard = new LeaderBoardFacade();

        Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
        String savedUsername = prefs.getString(PREF_LAST_USERNAME, "");

        accountOverlay = new AccountOverlay(
            stage,
            scoreboard,
            titleFont,
            uiFont,
            assets.getTexture("btn"),
            session -> {
                boolean wasNull = (currentSession == null);
                boolean accountChanged = wasNull
                    || currentSession.isGuest() != session.isGuest()
                    || !currentSession.getUsername().equalsIgnoreCase(session.getUsername());

                currentSession = session;
                if (!session.isGuest()) {
                    prefs.putString(PREF_LAST_USERNAME, session.getUsername());
                    prefs.flush();
                }

                gameHUD.setPlayerSession(
                    session.getUsername(),
                    session.getBestTimeSeconds(),
                    session.isGuest()
                );

                if (wasNull || accountChanged) {
                    startNewGame();
                }
            },
            () -> {
                // Keep playing current session on Cancel
            }
        );

        Gdx.input.setInputProcessor(new InputMultiplexer(
            stage,
            createOverlayInputBlocker(),
            createHudInputProcessor(),
            inputHandler
        ));

        startNewGame();
        accountOverlay.show(false, savedUsername);
    }

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();
        boolean overlayVisible = accountOverlay != null && accountOverlay.isVisible();
        if (!overlayVisible) {
            gameHUD.update(delta);
        }

        if (currentSession != null && referee.isGameOver()) {
            gameHUD.setRunEnded(true, referee.isBoardCleared());
            submitScoreOnRunEnd();
        } else if (board.isNoMovesLeft()) {
            gameHUD.setScoreboardStatus("No moves! Click Reshuffle");
        }

        ScreenUtils.clear(0.15f, 0.18f, 0.22f, 1f);

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);

        AssetManager assets = AssetManager.getInstance();
        Texture background = assets.getTexture("background");
        Tile selectedTile = referee.getSelectedTile();

        batch.begin();

        if (background != null) {
            batch.setColor(Color.WHITE);
            batch.draw(background, 0f, 0f, GameHUD.WORLD_WIDTH, GameHUD.WORLD_HEIGHT);
        }

        renderOrder.clear();
        renderOrder.addAll(board.getActiveTiles());
        renderOrder.sort(TILE_DRAW_ORDER);

        for (Tile tile : renderOrder) {
            if (tile == null || !tile.isActive()) {
                continue;
            }
            Texture tileTexture = assets.getTexture(tile.getFace());
            if (tileTexture == null) {
                continue;
            }

            if (tile == selectedTile) {
                batch.setColor(SELECTED_TILE_TINT);
            } else if (!board.isTileFree(tile)) {
                batch.setColor(BLOCKED_TILE_TINT);
            } else {
                batch.setColor(Color.WHITE);
            }

            float drawX = tile.getX() + tile.getZ() * Z_OFFSET_X + TILE_DRAW_OFFSET_X;
            float drawY = tile.getY() + tile.getZ() * Z_OFFSET_Y + TILE_DRAW_OFFSET_Y;
            batch.draw(tileTexture, drawX, drawY, TILE_DRAW_WIDTH, TILE_DRAW_HEIGHT);
        }

        batch.setColor(Color.WHITE);
        batch.end();

        gameHUD.render(batch);

        if (overlayVisible) {
            stage.act(delta);
            stage.draw();
        }
    }

    @Override
    public void resize(int width, int height) {
        if (gameHUD != null) {
            gameHUD.resize(width, height);
        } else if (viewport != null) {
            viewport.update(width, height, true);
        }
    }

    @Override
    public void dispose() {
        if (accountOverlay != null) {
            accountOverlay.dispose();
        }
        if (stage != null) {
            stage.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
        if (gameHUD != null) {
            gameHUD.dispose();
        }
        AssetManager.getInstance().dispose();
    }

    private InputProcessor createOverlayInputBlocker() {
        return new InputAdapter() {
            private boolean blocked() {
                return accountOverlay != null && accountOverlay.isVisible();
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                return blocked();
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                return blocked();
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                return blocked();
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                return blocked();
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                return blocked();
            }

            @Override
            public boolean keyDown(int keycode) {
                return blocked();
            }

            @Override
            public boolean keyUp(int keycode) {
                return blocked();
            }

            @Override
            public boolean keyTyped(char character) {
                return blocked();
            }
        };
    }

    private InputProcessor createHudInputProcessor() {
        return new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (button != Input.Buttons.LEFT) {
                    return false;
                }

                hudTouchPoint.set(screenX, screenY);
                viewport.unproject(hudTouchPoint);
                float worldX = hudTouchPoint.x;
                float worldY = hudTouchPoint.y;

                if (gameHUD.isAccountButtonClicked(worldX, worldY)) {
                    gameHUD.setShowShapePopup(false);
                    String prefill = (currentSession != null && !currentSession.isGuest())
                        ? currentSession.getUsername()
                        : Gdx.app.getPreferences(PREFS_NAME).getString(PREF_LAST_USERNAME, "");
                    accountOverlay.show(true, prefill);
                    return true;
                }
                if (gameHUD.isNewGameClicked(worldX, worldY)) {
                    gameHUD.onNewGamePressed();
                    return true;
                }
                if (gameHUD.isShapePopupVisible()) {
                    if (gameHUD.getClickedShape(worldX, worldY) == null) {
                        gameHUD.setShowShapePopup(false);
                    }
                    return true;
                }
                if (gameHUD.isReshuffleClicked(worldX, worldY)) {
                    inputHandler.onShuffleClick();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.ESCAPE && gameHUD.isShapePopupVisible()) {
                    gameHUD.setShowShapePopup(false);
                    return true;
                }
                if (keycode == Input.Keys.N) {
                    startNewGame();
                    return true;
                }
                if ((keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)
                    && referee != null && referee.isGameOver()) {
                    startNewGame();
                    return true;
                }
                return false;
            }
        };
    }

    private void startNewGame() {
        startingNewGame = true;
        try {
            List<Tile> tiles = buildBoardLayout(currentShape);
            referee.startNewGame(tiles);
            inputHandler.setBoardTiles(board.getActiveTiles(), TILE_WIDTH, TILE_HEIGHT);
            lastObservedTileCount = board.getActiveTiles().size();
            lastObservedMatchesAvailable = board.countAvailableMatches();
        } finally {
            startingNewGame = false;
        }

        scoreSubmitted = false;
        gameHUD.clearScoreboard();
        scoreboard.fetchLeaderboard(
            LEADERBOARD_SIZE,
            gameHUD::showLeaderboard,
            gameHUD::setScoreboardStatus
        );
    }

    private BoardShape parseShape(String shapeName) {
        if (shapeName == null) {
            return BoardShape.FLOWER;
        }
        switch (shapeName.trim().toUpperCase()) {
            case "BUTTERFLY":
                return BoardShape.BUTTERFLY;
            case "BIRD":
                return BoardShape.BIRD;
            case "MUSIC":
                return BoardShape.MUSIC;
            case "FLOWER":
            default:
                return BoardShape.FLOWER;
        }
    }

    private List<Tile> buildBoardLayout(BoardShape shape) {
        List<TileSlot> slots = new ArrayList<>();
        Rectangle bounds = gameHUD.getTileBoardBounds();

        switch (shape) {
            case BUTTERFLY:
                buildButterflySlots(slots, bounds);
                break;
            case BIRD:
                buildBirdSlots(slots, bounds);
                break;
            case MUSIC:
                buildMusicSlots(slots, bounds);
                break;
            case FLOWER:
            default:
                buildFlowerSlots(slots, bounds);
                break;
        }

        int pairCount = slots.size() / 2;
        List<String> faces = new ArrayList<>(slots.size());
        for (int i = 0; i < pairCount; i++) {
            String face = "tile" + ((i % TILE_FACE_COUNT) + 1);
            faces.add(face);
            faces.add(face);
        }
        Collections.shuffle(faces);

        List<Tile> tiles = new ArrayList<>(slots.size());
        for (int i = 0; i < slots.size(); i++) {
            TileSlot slot = slots.get(i);
            tiles.add(tilePool.obtain(slot.x, slot.y, slot.z, faces.get(i)));
        }
        return tiles;
    }

    private void buildFlowerSlots(List<TileSlot> slots, Rectangle bounds) {
        int originX = Math.round(bounds.x + (bounds.width - 12f * TILE_WIDTH) / 2f);
        int originY = Math.round(bounds.y + (bounds.height - 8f * TILE_HEIGHT) / 2f);

        // Layer 0 (60 tiles)
        addGridSlots(slots, originX, originY, 4, 7, 0, 0, 0);
        addGridSlots(slots, originX, originY, 3, 8, 1, 1, 0);
        addGridSlots(slots, originX, originY, 1, 2, 2, 2, 0);
        addGridSlots(slots, originX, originY, 4, 7, 2, 2, 0);
        addGridSlots(slots, originX, originY, 9, 10, 2, 2, 0);
        addGridSlots(slots, originX, originY, 0, 11, 3, 4, 0);
        addGridSlots(slots, originX, originY, 1, 2, 5, 5, 0);
        addGridSlots(slots, originX, originY, 4, 7, 5, 5, 0);
        addGridSlots(slots, originX, originY, 9, 10, 5, 5, 0);
        addGridSlots(slots, originX, originY, 3, 8, 6, 6, 0);
        addGridSlots(slots, originX, originY, 4, 7, 7, 7, 0);

        // Layer 1 (24 tiles)
        addGridSlots(slots, originX, originY, 4, 7, 2, 5, 1);
        addGridSlots(slots, originX, originY, 2, 3, 3, 4, 1);
        addGridSlots(slots, originX, originY, 8, 9, 3, 4, 1);

        // Layer 2 (4 tiles)
        addGridSlots(slots, originX, originY, 5, 6, 3, 4, 2);

        // Layer 3 (2 tiles -> 90 total)
        int midY = originY + 3 * TILE_HEIGHT + TILE_HEIGHT / 2;
        slots.add(new TileSlot(originX + 5 * TILE_WIDTH, midY, 3));
        slots.add(new TileSlot(originX + 6 * TILE_WIDTH, midY, 3));
    }

    private void buildButterflySlots(List<TileSlot> slots, Rectangle bounds) {
        int originX = Math.round(bounds.x + (bounds.width - 14f * TILE_WIDTH) / 2f);
        int originY = Math.round(bounds.y + (bounds.height - 8f * TILE_HEIGHT) / 2f);

        // Layer 0 (76 tiles)
        addGridSlots(slots, originX, originY, 3, 4, 0, 0, 0);
        addGridSlots(slots, originX, originY, 9, 10, 0, 0, 0);
        addGridSlots(slots, originX, originY, 2, 5, 1, 1, 0);
        addGridSlots(slots, originX, originY, 8, 11, 1, 1, 0);
        addGridSlots(slots, originX, originY, 1, 12, 2, 2, 0);
        addGridSlots(slots, originX, originY, 2, 11, 3, 3, 0);
        addGridSlots(slots, originX, originY, 1, 12, 4, 4, 0);
        addGridSlots(slots, originX, originY, 0, 13, 5, 5, 0);
        addGridSlots(slots, originX, originY, 0, 4, 6, 6, 0);
        addGridSlots(slots, originX, originY, 9, 13, 6, 6, 0);
        addGridSlots(slots, originX, originY, 1, 3, 7, 7, 0);
        addGridSlots(slots, originX, originY, 10, 12, 7, 7, 0);

        // Layer 1 (28 tiles)
        addGridSlots(slots, originX, originY, 2, 4, 5, 6, 1);
        addGridSlots(slots, originX, originY, 9, 11, 5, 6, 1);
        addGridSlots(slots, originX, originY, 3, 4, 2, 3, 1);
        addGridSlots(slots, originX, originY, 9, 10, 2, 3, 1);
        addGridSlots(slots, originX, originY, 6, 7, 2, 5, 1);

        // Layer 2 (4 tiles -> 108 total)
        addGridSlots(slots, originX, originY, 6, 7, 3, 4, 2);
    }

    private void buildBirdSlots(List<TileSlot> slots, Rectangle bounds) {
        int originX = Math.round(bounds.x + (bounds.width - 14f * TILE_WIDTH) / 2f);
        int originY = Math.round(bounds.y + (bounds.height - 7f * TILE_HEIGHT) / 2f);

        // Layer 0 (48 tiles)
        addGridSlots(slots, originX, originY, 6, 7, 0, 0, 0);
        addGridSlots(slots, originX, originY, 5, 8, 1, 1, 0);
        addGridSlots(slots, originX, originY, 0, 1, 2, 2, 0);
        addGridSlots(slots, originX, originY, 4, 11, 2, 2, 0);
        addGridSlots(slots, originX, originY, 2, 13, 3, 3, 0);
        addGridSlots(slots, originX, originY, 0, 1, 4, 4, 0);
        addGridSlots(slots, originX, originY, 5, 12, 4, 4, 0);
        addGridSlots(slots, originX, originY, 4, 9, 5, 5, 0);
        addGridSlots(slots, originX, originY, 5, 8, 6, 6, 0);

        // Layer 1 (24 tiles)
        addGridSlots(slots, originX, originY, 6, 7, 1, 1, 1);
        addGridSlots(slots, originX, originY, 5, 10, 2, 2, 1);
        addGridSlots(slots, originX, originY, 4, 11, 3, 3, 1);
        addGridSlots(slots, originX, originY, 6, 11, 4, 4, 1);
        addGridSlots(slots, originX, originY, 6, 7, 5, 5, 1);

        // Layer 2 (8 tiles)
        addGridSlots(slots, originX, originY, 6, 9, 3, 4, 2);

        // Layer 3 (4 tiles -> 84 total)
        addGridSlots(slots, originX, originY, 7, 8, 3, 4, 3);
    }

    private void buildMusicSlots(List<TileSlot> slots, Rectangle bounds) {
        int originX = Math.round(bounds.x + (bounds.width - 12f * TILE_WIDTH) / 2f);
        int originY = Math.round(bounds.y + (bounds.height - 7f * TILE_HEIGHT) / 2f);

        // Layer 0 (52 tiles)
        addGridSlots(slots, originX, originY, 1, 3, 0, 0, 0);
        addGridSlots(slots, originX, originY, 8, 10, 0, 0, 0);
        addGridSlots(slots, originX, originY, 0, 4, 1, 1, 0);
        addGridSlots(slots, originX, originY, 7, 11, 1, 1, 0);
        addGridSlots(slots, originX, originY, 1, 4, 2, 2, 0);
        addGridSlots(slots, originX, originY, 8, 11, 2, 2, 0);
        addGridSlots(slots, originX, originY, 3, 4, 3, 4, 0);
        addGridSlots(slots, originX, originY, 10, 11, 3, 4, 0);
        addGridSlots(slots, originX, originY, 2, 11, 5, 6, 0);

        // Layer 1 (26 tiles)
        addGridSlots(slots, originX, originY, 4, 10, 5, 6, 1);
        addGridSlots(slots, originX, originY, 1, 3, 1, 2, 1);
        addGridSlots(slots, originX, originY, 8, 10, 1, 2, 1);

        // Layer 2 (4 tiles -> 82 total)
        addGridSlots(slots, originX, originY, 2, 2, 1, 2, 2);
        addGridSlots(slots, originX, originY, 9, 9, 1, 2, 2);
    }

    private void addGridSlots(
        List<TileSlot> slots,
        int originX,
        int originY,
        int minCol,
        int maxCol,
        int minRow,
        int maxRow,
        int z
    ) {
        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                slots.add(new TileSlot(originX + col * TILE_WIDTH, originY + row * TILE_HEIGHT, z));
            }
        }
    }

    private void submitScoreOnRunEnd() {
        if (scoreSubmitted) {
            return;
        }
        scoreSubmitted = true;

        if (!referee.isBoardCleared()) {
            gameHUD.setScoreboardStatus("Board not cleared");
            return;
        }

        if (currentSession == null || currentSession.isGuest()) {
            gameHUD.setScoreboardStatus("Guest mode (time not saved)");
            return;
        }

        int completionSeconds = gameHUD.getElapsedSeconds();
        gameHUD.setScoreboardStatus("Saving time...");
        scoreboard.submitScore(
            currentSession.getUsername(),
            completionSeconds,
            saved -> {
                currentSession.updateBestTime(saved.getPoint());
                gameHUD.setPlayerSession(
                    currentSession.getUsername(),
                    currentSession.getBestTimeSeconds(),
                    false
                );
                if (saved.isPersonalBestUpdated()) {
                    gameHUD.setScoreboardStatus("New Best: " + GameHUD.formatDuration(saved.getPoint()) + "!");
                } else {
                    gameHUD.setScoreboardStatus("Best remains " + GameHUD.formatDuration(saved.getPoint()));
                }
                scoreboard.fetchLeaderboard(
                    LEADERBOARD_SIZE,
                    gameHUD::showLeaderboard,
                    gameHUD::setScoreboardStatus
                );
            },
            gameHUD::setScoreboardStatus
        );
    }
}
