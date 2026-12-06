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
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

public class GameHUD implements BoardObserver {

    public static final float WORLD_WIDTH = 1280f;
    public static final float WORLD_HEIGHT = 720f;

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

    private Texture btnTexture;
    private Texture shapesBtnTexture;
    private boolean showShapesButton = false;

    private final LongSupplier scoreSupplier;
    private final IntSupplier remainingTilesSupplier;
    private final IntSupplier matchesAvailableSupplier;

    private final Rectangle topBannerBounds = new Rectangle(0f, 648f, 1280f, 72f);
    private final Rectangle newGameButtonBounds = new Rectangle(32f, 562f, 178f, 52f);
    private final Rectangle reshuffleButtonBounds = new Rectangle(246f, 562f, 226f, 52f);
    private final Rectangle shapesButtonBounds = new Rectangle(504f, 562f, 178f, 52f);
    private final Rectangle tileBoardBounds = new Rectangle(90f, 110f, 730f, 420f);
    private final Rectangle scoreboardCardBounds = new Rectangle(915f, 108f, 325f, 515f);
    private final Rectangle bottomBarBounds = new Rectangle(0f, 0f, 1280f, 68f);

    private String scoreboardStatus = "";
    private final List<String> leaderboardLines = new ArrayList<>();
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
        refreshBoardState();
    }

    public void setButtonTextures(Texture btnTexture, Texture shapesBtnTexture) {
        this.btnTexture = btnTexture;
        this.shapesBtnTexture = shapesBtnTexture;
    }

    public void onNewGamePressed() {
        this.showShapesButton = true;
    }

    public void setShowShapesButton(boolean showShapesButton) {
        this.showShapesButton = showShapesButton;
    }

    public Viewport getViewport() {
        return viewport;
    }

    public Rectangle getTileBoardBounds() {
        return tileBoardBounds;
    }

    public Rectangle getShapesButtonBounds() {
        return shapesButtonBounds;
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

    public boolean isShapesButtonClicked(float worldX, float worldY) {
        return showShapesButton && shapesButtonBounds.contains(worldX, worldY);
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
        }

        if (showShapesButton && shapesBtnTexture != null) {
            batch.draw(
                shapesBtnTexture,
                shapesButtonBounds.x,
                shapesButtonBounds.y,
                shapesButtonBounds.width,
                shapesButtonBounds.height
            );
        }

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
        if (showShapesButton) {
            drawCenteredText(
                batch,
                uiFont,
                "Shapes",
                shapesButtonBounds.x,
                shapesButtonBounds.y,
                shapesButtonBounds.width,
                shapesButtonBounds.height
            );
        }

        renderScoreboardCard(batch);

        renderBottomBar(batch);

        batch.end();
    }

    private void renderScoreboardCard(SpriteBatch batch) {
        float topY = scoreboardCardBounds.y + scoreboardCardBounds.height - 64f;

        uiFont.setColor(0.22f, 0.20f, 0.22f, 1f);
        drawCenteredText(batch, uiFont, "Highest Score", scoreboardCardBounds.x, topY - 24f, scoreboardCardBounds.width, 32f);
        drawCenteredText(batch, uiFont, String.valueOf(score), scoreboardCardBounds.x, topY - 60f, scoreboardCardBounds.width, 30f);

        float lineY = topY - 110f;
        if (!scoreboardStatus.isEmpty()) {
            drawCenteredText(batch, uiFont, scoreboardStatus, scoreboardCardBounds.x, lineY - 20f, scoreboardCardBounds.width, 24f);
            lineY -= 34f;
        }

        if (runEnded) {
            String endMsg = boardCleared ? "Board Cleared!" : "Game Over";
            drawCenteredText(batch, uiFont, endMsg, scoreboardCardBounds.x, lineY - 20f, scoreboardCardBounds.width, 24f);
            lineY -= 32f;
        }

        for (String line : leaderboardLines) {
            drawCenteredText(batch, uiFont, line, scoreboardCardBounds.x, lineY - 20f, scoreboardCardBounds.width, 24f);
            lineY -= 28f;
        }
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
        if (entries == null || entries.isEmpty()) {
            return;
        }

        int rank = 1;
        for (LeaderBoardEntry entry : entries) {
            if (entry != null) {
                leaderboardLines.add(rank + ". " + entry.getPlayerName() + " - " + entry.getPoint());
                rank++;
            }
        }
    }

    public void clearScoreboard() {
        scoreboardStatus = "";
        leaderboardLines.clear();
        runEnded = false;
        boardCleared = false;
        showShapesButton = false;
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
