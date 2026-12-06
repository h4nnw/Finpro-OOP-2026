package com.GroupA.frontend.ui;

import com.GroupA.frontend.network.LeaderBoardFacade;
import com.GroupA.frontend.network.PlayerSession;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Scene2D modal overlay allowing players to create an account, sign in by username,
 * or play offline as a Guest.
 */
public class AccountOverlay {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9 _-]{2,24}$");
    private static final Color BACKDROP_COLOR = new Color(0f, 0f, 0f, 0.55f);
    private static final Color CARD_COLOR = new Color(0.96f, 0.94f, 0.90f, 1f);
    private static final Color HEADER_COLOR = new Color(0.97f, 0.78f, 0.82f, 1f);
    private static final Color TITLE_COLOR = new Color(0.62f, 0.25f, 0.36f, 1f);
    private static final Color TEXT_DARK = new Color(0.22f, 0.20f, 0.22f, 1f);
    private static final Color ERROR_COLOR = new Color(0.75f, 0.18f, 0.22f, 1f);
    private static final Color FIELD_BG_COLOR = Color.WHITE;
    private static final Color FIELD_FOCUSED_COLOR = new Color(1f, 0.98f, 0.95f, 1f);
    private static final Color SELECTION_COLOR = new Color(0.97f, 0.78f, 0.82f, 0.75f);
    private static final Color SECONDARY_BTN_COLOR = new Color(0.49f, 0.45f, 0.44f, 1f);
    private static final Color SECONDARY_BTN_DOWN_COLOR = new Color(0.38f, 0.35f, 0.34f, 1f);

    private final Stage stage;
    private final LeaderBoardFacade facade;
    private final Consumer<PlayerSession> onSessionSelected;
    private final Runnable onCancelled;
    private final List<Texture> ownedTextures = new ArrayList<>();

    private final Table root;
    private final Label titleLabel;
    private final TextField usernameField;
    private final Label statusLabel;
    private final TextButton createButton;
    private final TextButton signInButton;
    private final TextButton guestButton;
    private final TextButton cancelButton;

    private boolean busy = false;
    private boolean allowCancel = false;
    private int requestGeneration = 0;

    public AccountOverlay(
        Stage stage,
        LeaderBoardFacade facade,
        BitmapFont titleFont,
        BitmapFont uiFont,
        Texture btnTexture,
        Consumer<PlayerSession> onSessionSelected,
        Runnable onCancelled
    ) {
        this.stage = stage;
        this.facade = facade;
        this.onSessionSelected = onSessionSelected;
        this.onCancelled = onCancelled;

        Drawable backdropDrawable = solidDrawable(BACKDROP_COLOR);
        Drawable cardDrawable = solidDrawable(CARD_COLOR);
        Drawable headerDrawable = solidDrawable(HEADER_COLOR);
        Drawable fieldBg = solidDrawable(FIELD_BG_COLOR);
        Drawable fieldFocusedBg = solidDrawable(FIELD_FOCUSED_COLOR);
        Drawable cursorDrawable = solidDrawable(TEXT_DARK);
        Drawable selectionDrawable = solidDrawable(SELECTION_COLOR);
        Drawable primaryBtnUp = (btnTexture != null)
            ? new TextureRegionDrawable(new TextureRegion(btnTexture))
            : solidDrawable(new Color(0.55f, 0.62f, 0.36f, 1f));
        Drawable primaryBtnDown = primaryBtnUp;
        Drawable secondaryBtnUp = solidDrawable(SECONDARY_BTN_COLOR);
        Drawable secondaryBtnDown = solidDrawable(SECONDARY_BTN_DOWN_COLOR);

        Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, TITLE_COLOR);
        Label.LabelStyle bodyStyle = new Label.LabelStyle(uiFont, TEXT_DARK);
        Label.LabelStyle statusStyle = new Label.LabelStyle(uiFont, ERROR_COLOR);

        TextField.TextFieldStyle fieldStyle = new TextField.TextFieldStyle(
            uiFont,
            TEXT_DARK,
            cursorDrawable,
            selectionDrawable,
            fieldBg
        );
        fieldStyle.focusedBackground = fieldFocusedBg;
        fieldStyle.messageFont = uiFont;
        fieldStyle.messageFontColor = new Color(0.55f, 0.52f, 0.54f, 1f);

        TextButton.TextButtonStyle primaryButtonStyle = new TextButton.TextButtonStyle(
            primaryBtnUp,
            primaryBtnDown,
            primaryBtnUp,
            uiFont
        );
        primaryButtonStyle.fontColor = Color.WHITE;
        primaryButtonStyle.disabledFontColor = new Color(0.85f, 0.85f, 0.85f, 0.7f);

        TextButton.TextButtonStyle secondaryButtonStyle = new TextButton.TextButtonStyle(
            secondaryBtnUp,
            secondaryBtnDown,
            secondaryBtnUp,
            uiFont
        );
        secondaryButtonStyle.fontColor = Color.WHITE;
        secondaryButtonStyle.disabledFontColor = new Color(0.85f, 0.85f, 0.85f, 0.7f);

        titleLabel = new Label("Welcome to So Mahjong!", titleStyle);
        titleLabel.setAlignment(Align.center);

        Label promptLabel = new Label("Create an account or sign in with your username", bodyStyle);
        promptLabel.setAlignment(Align.center);

        usernameField = new TextField("", fieldStyle);
        usernameField.setMessageText("Enter username (2-24 chars)...");
        usernameField.setMaxLength(24);
        usernameField.setAlignment(Align.center);
        usernameField.setTextFieldFilter((textField, c) ->
            Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-'
        );
        usernameField.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER && !busy) {
                    handleSignIn();
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE && allowCancel) {
                    handleCancel();
                    return true;
                }
                return false;
            }
        });

        statusLabel = new Label("", statusStyle);
        statusLabel.setAlignment(Align.center);
        statusLabel.setWrap(true);

        createButton = new TextButton("Create Account", primaryButtonStyle);
        createButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!busy) {
                    handleCreateAccount();
                }
            }
        });

        signInButton = new TextButton("Sign In", primaryButtonStyle);
        signInButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!busy) {
                    handleSignIn();
                }
            }
        });

        guestButton = new TextButton("Play as Guest", secondaryButtonStyle);
        guestButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                handleGuest();
            }
        });

        cancelButton = new TextButton("Cancel", secondaryButtonStyle);
        cancelButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (allowCancel) {
                    handleCancel();
                }
            }
        });

        Table headerTable = new Table();
        headerTable.setBackground(headerDrawable);
        headerTable.add(titleLabel).expandX().fillX().pad(12f, 18f, 12f, 18f);

        Table primaryRow = new Table();
        primaryRow.add(createButton).width(210f).height(48f).padRight(14f);
        primaryRow.add(signInButton).width(210f).height(48f);

        Table secondaryRow = new Table();
        secondaryRow.add(guestButton).width(210f).height(44f);
        secondaryRow.add(cancelButton).width(140f).height(44f).padLeft(14f);

        Table card = new Table();
        card.setBackground(cardDrawable);
        card.add(headerTable).growX().row();
        card.add(promptLabel).pad(20f, 24f, 12f, 24f).row();
        card.add(usernameField).width(380f).height(44f).pad(4f, 24f, 8f, 24f).row();
        card.add(statusLabel).width(440f).minHeight(36f).pad(4f, 24f, 8f, 24f).row();
        card.add(primaryRow).pad(8f, 24f, 10f, 24f).row();
        card.add(secondaryRow).pad(2f, 24f, 22f, 24f).row();

        root = new Table();
        root.setFillParent(true);
        root.setBackground(backdropDrawable);
        root.add(card).width(520f);
        root.setVisible(false);

        if (this.stage != null) {
            this.stage.addActor(root);
        }
    }

    public void show(boolean allowCancel, String prefillUsername) {
        this.allowCancel = allowCancel;
        requestGeneration++;
        setBusy(false);

        titleLabel.setText(allowCancel ? "Switch Account" : "Welcome to So Mahjong!");
        statusLabel.setText("");
        cancelButton.setVisible(allowCancel);
        usernameField.setText(prefillUsername != null ? prefillUsername : "");
        usernameField.setCursorPosition(usernameField.getText().length());

        root.setVisible(true);
        if (stage != null) {
            stage.setKeyboardFocus(usernameField);
        }
    }

    public void hide() {
        requestGeneration++;
        root.setVisible(false);
        setBusy(false);
        if (stage != null && stage.getKeyboardFocus() == usernameField) {
            stage.setKeyboardFocus(null);
        }
    }

    public boolean isVisible() {
        return root.isVisible();
    }

    public void dispose() {
        for (Texture texture : ownedTextures) {
            if (texture != null) {
                texture.dispose();
            }
        }
        ownedTextures.clear();
    }

    private void handleCreateAccount() {
        String username = validateUsernameInput();
        if (username == null) {
            return;
        }

        final int generation = ++requestGeneration;
        setStatus("Creating account... (server may take ~20s to wake)", false);
        setBusy(true);
        facade.registerAccount(
            username,
            account -> {
                if (generation != requestGeneration) {
                    return;
                }
                hide();
                if (onSessionSelected != null) {
                    onSessionSelected.accept(PlayerSession.fromAccount(account));
                }
            },
            error -> {
                if (generation != requestGeneration) {
                    return;
                }
                setBusy(false);
                setStatus(formatOfflineHint(error), true);
            }
        );
    }

    private void handleSignIn() {
        String username = validateUsernameInput();
        if (username == null) {
            return;
        }

        final int generation = ++requestGeneration;
        setStatus("Signing in... (server may take ~20s to wake)", false);
        setBusy(true);
        facade.loginAccount(
            username,
            account -> {
                if (generation != requestGeneration) {
                    return;
                }
                hide();
                if (onSessionSelected != null) {
                    onSessionSelected.accept(PlayerSession.fromAccount(account));
                }
            },
            error -> {
                if (generation != requestGeneration) {
                    return;
                }
                setBusy(false);
                setStatus(formatOfflineHint(error), true);
            }
        );
    }

    private void handleGuest() {
        requestGeneration++;
        hide();
        if (onSessionSelected != null) {
            onSessionSelected.accept(PlayerSession.guest());
        }
    }

    private void handleCancel() {
        requestGeneration++;
        hide();
        if (onCancelled != null) {
            onCancelled.run();
        }
    }

    private String validateUsernameInput() {
        String trimmed = usernameField.getText() != null
            ? usernameField.getText().trim().replaceAll(" +", " ")
            : "";
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            setStatus("Username must be 2-24 chars (letters, numbers, spaces, _ or -)", true);
            return null;
        }
        return trimmed;
    }

    private String formatOfflineHint(String error) {
        if (error != null && error.toLowerCase().contains("offline")) {
            return "Backend offline - try Play as Guest";
        }
        return (error != null && !error.isEmpty()) ? error : "Request failed";
    }

    private void setStatus(String message, boolean isError) {
        statusLabel.getStyle().fontColor = isError ? ERROR_COLOR : TEXT_DARK;
        statusLabel.setText(message != null ? message : "");
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        createButton.setDisabled(busy);
        signInButton.setDisabled(busy);
        guestButton.setDisabled(false);
        cancelButton.setDisabled(!allowCancel);
    }

    private Drawable solidDrawable(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        ownedTextures.add(texture);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }
}
