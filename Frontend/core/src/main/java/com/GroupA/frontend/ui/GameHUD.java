package com.GroupA.frontend.ui;

import com.GroupA.frontend.network.LeaderBoardEntry;
import com.GroupA.frontend.observer.BoardObserver;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/**
 - Design Pattern: Observer (Concrete Observer)
 - Displays live HUD stats, button hitboxes, the New Game shape-selection popup,
 - and scoreboard/leaderboard updates in a 16:9 (1280x720) presentation layout.
 */
public class GameHUD implements BoardObserver {

    public static final float WORLD_WIDTH = 1280f;
    public static final float WORLD_HEIGHT = 720f;
    public static final float SHUFFLE_TIME_PENALTY_SECONDS = 30f;
    public static final String[] SHAPE_CHOICES = {"Flower", "Butterfly", "Bird", "Music"};

    // =========================================================================
    // ATTRIBUTES & UI COMPONENTS
    // =========================================================================
    private long score = 0L;
    private int moves = 0;
    private int remainingTiles = 144;
    private int matchesAvailable = 0;
    private int shuffleCount = 0;
    private float elapsedTime = 0f;

    private final Viewport viewport;
    private final BitmapFont titleFont;
    private final BitmapFont uiFont;
    private final GlyphLayout layout = new GlyphLayout();

    // Textures from AssetManager
    private Texture btnTexture;
    private Texture shapesBtnTexture;

    // New Game -> Select Shape popup state
    private boolean showShapePopup = false;
    private String selectedShape = null;
    private Consumer<String> onShapeSelected;

    // Suppliers for live board/score state
    private final LongSupplier scoreSupplier;
    private final IntSupplier remainingTilesSupplier;
    private final IntSupplier matchesAvailableSupplier;

    // Layout bounds in 1280x720 world units aligned with background.jpg
    private final Rectangle topBannerBounds = new Rectangle(0f, 625f, 1280f, 85f);
    private final Rectangle newGameButtonBounds = new Rectangle(32f, 562f, 178f, 52f);
    private final Rectangle reshuffleButtonBounds = new Rectangle(246f, 562f, 226f, 52f);
    private final Rectangle accountButtonBounds = new Rectangle(508f, 562f, 196f, 52f);
    private final Rectangle shapesPopupBounds = new Rectangle(32f, 214f, 230f, 336f);
    private final Rectangle[] shapeChoiceBounds = new Rectangle[SHAPE_CHOICES.length];
    private final Rectangle tileBoardBounds = new Rectangle(90f, 110f, 730f, 420f);
    private final Rectangle scoreboardCardBounds = new Rectangle(895f, 108f, 325f, 495f);
    private final Rectangle bottomBarBounds = new Rectangle(0f, 0f, 1280f, 68f);

    // Scoreboard, account & end-of-run UI state
    private String playerName = "Guest";
    private Integer personalBestSeconds = null;
    private boolean guestMode = true;
    private String scoreboardStatus = "";
    private final List<String> leaderboardLines = new ArrayList<>();
    private final List<String> leaderboardPlayers = new ArrayList<>();
    private boolean runEnded = false;
    private boolean boardCleared = false;

    // =========================================================================
    // CONSTRUCTORS & RENDERING
    // =========================================================================
    public GameHUD() {
        this(
            new FitViewport(WORLD_WIDTH, WORLD_HEIGHT),
            new BitmapFont(),
            new BitmapFont(),
            () -> 0L,
            () -> 144,
            () -> 0
        );
    }

    public GameHUD(
        Viewport viewport,
        BitmapFont titleFont,
        BitmapFont uiFont,
        LongSupplier scoreSupplier,
        IntSupplier remainingTilesSupplier,
        IntSupplier matchesAvailableSupplier
    ) {
        this.viewport = (viewport != null) ? viewport : new FitViewport(WORLD_WIDTH, WORLD_HEIGHT);
        this.titleFont = (titleFont != null) ? titleFont : new BitmapFont();
        this.uiFont = (uiFont != null) ? uiFont : new BitmapFont();
        this.scoreSupplier = (scoreSupplier != null) ? scoreSupplier : () -> this.score;
        this.remainingTilesSupplier = (remainingTilesSupplier != null) ? remainingTilesSupplier : () -> this.remainingTiles;
        this.matchesAvailableSupplier = (matchesAvailableSupplier != null)
            ? matchesAvailableSupplier
            : () -> this.matchesAvailable;
        initShapeChoiceBounds();
        refreshBoardState();
    }

    private void initShapeChoiceBounds() {
        float rowWidth = 178f;
        float rowHeight = 50f;
        float gap = 10f;
        float rowX = shapesPopupBounds.x + (shapesPopupBounds.width - rowWidth) / 2f;
        float topRowY = shapesPopupBounds.y + shapesPopupBounds.height - 118f;

        for (int i = 0; i < SHAPE_CHOICES.length; i++) {
            float y = topRowY - i * (rowHeight + gap);
            shapeChoiceBounds[i] = new Rectangle(rowX, y, rowWidth, rowHeight);
        }
    }

    public void setButtonTextures(Texture btnTexture, Texture shapesBtnTexture) {
        this.btnTexture = btnTexture;
        this.shapesBtnTexture = shapesBtnTexture;
    }

    public void setOnShapeSelected(Consumer<String> onShapeSelected) {
        this.onShapeSelected = onShapeSelected;
    }

    public void onNewGamePressed() {
        this.showShapePopup = !this.showShapePopup;
    }

    public void setShowShapePopup(boolean showShapePopup) {
        this.showShapePopup = showShapePopup;
    }

    public boolean isShapePopupVisible() {
        return showShapePopup;
    }

    public String getSelectedShape() {
        return selectedShape;
    }

    public Viewport getViewport() {
        return viewport;
    }

    public Rectangle getTileBoardBounds() {
        return tileBoardBounds;
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void update(float delta) {
        if (!runEnded) {
            elapsedTime += Math.max(0f, delta);
        }
    }

    public void recordMove() {
        if (!runEnded) {
            moves++;
        }
    }

    public boolean isNewGameClicked(float worldX, float worldY) {
        return newGameButtonBounds.contains(worldX, worldY);
    }

    public boolean isReshuffleClicked(float worldX, float worldY) {
        return !runEnded && reshuffleButtonBounds.contains(worldX, worldY);
    }

    public boolean isAccountButtonClicked(float worldX, float worldY) {
        return accountButtonBounds.contains(worldX, worldY);
    }

    public void setPlayerSession(String username, Integer personalBestSeconds, boolean guest) {
        this.playerName = (username != null && !username.trim().isEmpty()) ? username.trim() : "Guest";
        this.personalBestSeconds = (personalBestSeconds != null && personalBestSeconds >= 0) ? personalBestSeconds : null;
        this.guestMode = guest;
    }

    public int getElapsedSeconds() {
        return Math.max(0, (int) elapsedTime);
    }

    public String getScoreboardStatus() {
        return scoreboardStatus;
    }

    public static String formatDuration(int totalSeconds) {
        int safe = Math.max(0, totalSeconds);
        int mins = safe / 60;
        int secs = safe % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    /**
     - Checks whether a click inside the open shape popup hit one of the shape choices
     - ("Flower", "Butterfly", "Bird", or "Music"). Returns the chosen shape or null.
     */
    public String getClickedShape(float worldX, float worldY) {
        if (!showShapePopup) {
            return null;
        }
        for (int i = 0; i < SHAPE_CHOICES.length; i++) {
            if (shapeChoiceBounds[i].contains(worldX, worldY)) {
                this.selectedShape = SHAPE_CHOICES[i];
                this.showShapePopup = false;
                if (onShapeSelected != null) {
                    onShapeSelected.accept(this.selectedShape);
                }
                return this.selectedShape;
            }
        }
        return null;
    }

    public void setRunEnded(boolean runEnded, boolean boardCleared) {
        this.runEnded = runEnded;
        this.boardCleared = boardCleared;
    }

    public void render(SpriteBatch batch) {
        if (batch == null) {
            return;
        }

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);

        batch.begin();

        // Action buttons
        if (btnTexture != null) {
            batch.draw(
                btnTexture,
                newGameButtonBounds.x,
                newGameButtonBounds.y,
                newGameButtonBounds.width,
                newGameButtonBounds.height
            );
            batch.draw(
                btnTexture,
                reshuffleButtonBounds.x,
                reshuffleButtonBounds.y,
                reshuffleButtonBounds.width,
                reshuffleButtonBounds.height
            );
            batch.draw(
                btnTexture,
                accountButtonBounds.x,
                accountButtonBounds.y,
                accountButtonBounds.width,
                accountButtonBounds.height
            );
        }

        // Top pink banner title & active player badge
        titleFont.setColor(0.62f, 0.25f, 0.36f, 1f);
        drawCenteredText(
            batch,
            titleFont,
            "So Mahjong!",
            topBannerBounds.x,
            topBannerBounds.y,
            topBannerBounds.width,
            topBannerBounds.height
        );

        uiFont.setColor(0.62f, 0.25f, 0.36f, 1f);
        String playerBadge = guestMode ? "Guest (Offline)" : "Player: " + playerName;
        drawCenteredText(batch, uiFont, playerBadge, 900f, 625f, 350f, 85f);

        // Action button labels
        uiFont.setColor(Color.WHITE);
        drawCenteredText(
            batch,
            uiFont,
            "New Game",
            newGameButtonBounds.x,
            newGameButtonBounds.y,
            newGameButtonBounds.width,
            newGameButtonBounds.height
        );
        drawCenteredText(
            batch,
            uiFont,
            "Reshuffle Tiles",
            reshuffleButtonBounds.x,
            reshuffleButtonBounds.y,
            reshuffleButtonBounds.width,
            reshuffleButtonBounds.height
        );
        drawCenteredText(
            batch,
            uiFont,
            "Switch User",
            accountButtonBounds.x,
            accountButtonBounds.y,
            accountButtonBounds.width,
            accountButtonBounds.height
        );

        // Right lace scoreboard card
        renderScoreboardCard(batch);

        // Bottom status bar
        renderBottomBar(batch);

        // Popup directly beneath New Game showing shape choices
        if (showShapePopup) {
            renderShapePopup(batch);
        }

        batch.end();
    }

    private void renderShapePopup(SpriteBatch batch) {
        if (shapesBtnTexture != null) {
            batch.draw(
                shapesBtnTexture,
                shapesPopupBounds.x,
                shapesPopupBounds.y,
                shapesPopupBounds.width,
                shapesPopupBounds.height
            );
        }

        uiFont.setColor(0.22f, 0.20f, 0.22f, 1f);
        drawCenteredText(
            batch,
            uiFont,
            "Select Shape",
            shapesPopupBounds.x,
            shapesPopupBounds.y + shapesPopupBounds.height - 62f,
            shapesPopupBounds.width,
            34f
        );

        uiFont.setColor(Color.WHITE);
        for (int i = 0; i < SHAPE_CHOICES.length; i++) {
            Rectangle choice = shapeChoiceBounds[i];
            drawCenteredText(batch, uiFont, SHAPE_CHOICES[i], choice.x, choice.y, choice.width, choice.height);
        }
    }

    private void renderScoreboardCard(SpriteBatch batch) {
        Color defaultTextColor = new Color(0.22f, 0.20f, 0.22f, 1f);
        Color accentTextColor = new Color(0.62f, 0.25f, 0.36f, 1f);
        uiFont.setColor(defaultTextColor);

        // Time header near the top of the inner cream box
        drawCenteredText(batch, uiFont, "Time", scoreboardCardBounds.x, 518f, scoreboardCardBounds.width, 28f);
        drawCenteredText(batch, uiFont, formatTime(elapsedTime), scoreboardCardBounds.x, 488f, scoreboardCardBounds.width, 28f);
        if (!guestMode) {
            uiFont.setColor(accentTextColor);
            String bestText = "Best: " + (personalBestSeconds != null ? formatDuration(personalBestSeconds) : "--:--");
            drawCenteredText(batch, uiFont, bestText, scoreboardCardBounds.x, 456f, scoreboardCardBounds.width, 26f);
            uiFont.setColor(defaultTextColor);
        }

        // Vertically center the status / end-of-run / leaderboard rows inside the middle of the lace card
        float rowStep = 28f;
        int rowCount = leaderboardLines.size()
            + (!scoreboardStatus.isEmpty() ? 1 : 0)
            + (runEnded ? 1 : 0);

        if (rowCount == 0) {
            return;
        }

        float areaCenterY = 296f;
        float currentRowTop = areaCenterY + (rowCount * rowStep) / 2f;

        if (!scoreboardStatus.isEmpty()) {
            drawCenteredText(batch, uiFont, scoreboardStatus, scoreboardCardBounds.x, currentRowTop - rowStep, scoreboardCardBounds.width, rowStep);
            currentRowTop -= rowStep;
        }

        if (runEnded) {
            String endMsg = boardCleared ? "Board Cleared!" : "Start a New Game!";
            drawCenteredText(batch, uiFont, endMsg, scoreboardCardBounds.x, currentRowTop - rowStep, scoreboardCardBounds.width, rowStep);
            currentRowTop -= rowStep;
        }

        for (int i = 0; i < leaderboardLines.size(); i++) {
            String line = leaderboardLines.get(i);
            String rowPlayer = (i < leaderboardPlayers.size()) ? leaderboardPlayers.get(i) : "";
            boolean isActiveUser = !guestMode && rowPlayer.equalsIgnoreCase(playerName);
            uiFont.setColor(isActiveUser ? accentTextColor : defaultTextColor);
            String displayLine = isActiveUser ? ("> " + line) : line;
            drawCenteredText(batch, uiFont, displayLine, scoreboardCardBounds.x, currentRowTop - rowStep, scoreboardCardBounds.width, rowStep);
            currentRowTop -= rowStep;
        }
        uiFont.setColor(defaultTextColor);
    }

    private void renderBottomBar(SpriteBatch batch) {
        uiFont.setColor(Color.WHITE);

        drawCenteredText(batch, uiFont, formatTime(elapsedTime), 24f, 0f, 140f, bottomBarBounds.height);
        drawStatColumn(batch, String.valueOf(moves), "moves", 360f);
        drawStatColumn(batch, String.valueOf(remainingTiles), "tile count", 500f);
        drawStatColumn(batch, String.valueOf(matchesAvailable), "matches available", 710f);
        drawStatColumn(batch, String.valueOf(shuffleCount), "reshuffle count", 890f);
    }

    private void drawStatColumn(SpriteBatch batch, String value, String label, float centerX) {
        float colWidth = 170f;
        float leftX = centerX - (colWidth / 2f);
        drawCenteredText(batch, uiFont, value, leftX, 34f, colWidth, 24f);
        drawCenteredText(batch, uiFont, label, leftX, 8f, colWidth, 22f);
    }

    private void drawCenteredText(
        SpriteBatch batch,
        BitmapFont targetFont,
        String text,
        float boxX,
        float boxY,
        float boxWidth,
        float boxHeight
    ) {
        layout.setText(targetFont, text);
        float x = boxX + (boxWidth - layout.width) / 2f;
        float y = boxY + (boxHeight + layout.height) / 2f;
        targetFont.draw(batch, text, x, y);
    }

    private void refreshBoardState() {
        this.score = scoreSupplier.getAsLong();
        this.remainingTiles = remainingTilesSupplier.getAsInt();
        this.matchesAvailable = matchesAvailableSupplier.getAsInt();
    }

    private String formatTime(float seconds) {
        int totalSeconds = Math.max(0, (int) seconds);
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%02d : %02d", mins, secs);
    }

    // =========================================================================
    // UML & OBSERVER METHODS (from BoardObserver)
    // =========================================================================
    @Override
    public void onTilesChanged() {
        refreshBoardState();
    }

    @Override
    public void onBoardShuffled() {
        this.shuffleCount++;
        if (this.matchesAvailable > 0) {
            this.elapsedTime += SHUFFLE_TIME_PENALTY_SECONDS;
        }
        refreshBoardState();
    }

    @Override
    public void onScoreChanged() {
        this.score = scoreSupplier.getAsLong();
    }

    // =========================================================================
    // SCOREBOARD FACADE UI CALLBACKS
    // =========================================================================
    public void setScoreboardStatus(String status) {
        this.scoreboardStatus = (status != null) ? status : "";
    }

    public void showLeaderboard(List<LeaderBoardEntry> entries) {
        leaderboardLines.clear();
        leaderboardPlayers.clear();
        if (entries == null || entries.isEmpty()) {
            return;
        }

        int rank = 1;
        for (LeaderBoardEntry entry : entries) {
            if (entry != null) {
                leaderboardLines.add(rank + ". " + entry.getPlayerName() + " - " + formatDuration(entry.getPoint()));
                leaderboardPlayers.add(entry.getPlayerName());
                rank++;
            }
        }
    }

    public void clearScoreboard() {
        scoreboardStatus = "";
        leaderboardLines.clear();
        leaderboardPlayers.clear();
        runEnded = false;
        boardCleared = false;
        showShapePopup = false;
        score = 0L;
        moves = 0;
        shuffleCount = 0;
        elapsedTime = 0f;
        refreshBoardState();
    }

    public void dispose() {
        if (titleFont != null) {
            titleFont.dispose();
        }
        if (uiFont != null && uiFont != titleFont) {
            uiFont.dispose();
        }
    }
}
