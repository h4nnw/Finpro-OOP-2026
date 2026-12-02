package com.GroupA.frontend.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;

import java.util.HashMap;
import java.util.Map;

public class AssetManager {

    // =========================================================================
    // ATTRIBUTES
    // =========================================================================
    // TODO: Declare the single static instance of AssetManager (e.g., private static AssetManager instance)
    private static AssetManager instance;
    // TODO: Declare data structures (e.g., Map) to store loaded LibGDX Textures and Sounds
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Sound> sounds = new HashMap<>();

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================
    // TODO: Implement a private constructor so AssetManager cannot be instantiated outside this class
    private AssetManager() { }

    // =========================================================================
    // UML METHODS
    // =========================================================================
    // TODO: Implement + getInstance()
    //       Return the singleton instance of AssetManager (lazy-initialize if null).
    public static AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    // TODO: Implement + init()
    //       Preload/initialize all default tile textures, UI assets, and game sounds.
    public void init() {
        loadTexture("background", "background.png");
        loadTexture("btn", "btn.png");
        loadTexture("shapes_btn", "shapes_btn.png");
        for (int i = 1; i <= 21; i++) {
            String key = "tile" + i;
            loadTexture(key, key + ".png");
        }
    }

    // TODO: Implement + loadTexture(...)
    //       Load a LibGDX Texture from the assets folder and cache it by key/name.
    public void loadTexture(String key, String path) {
        if (textures.containsKey(key)) {
            return;
        }
        Texture texture = new Texture(Gdx.files.internal(path));
        textures.put(key, texture);
    }

    // TODO: Implement + getTexture(...)
    //       Retrieve a cached Texture by key/name for rendering tiles or UI.
    public Texture getTexture(String key) {
        return textures.get(key);
    }

    // TODO: Implement + registerSound(...)
    //       Load a LibGDX Sound effect from the assets folder and register it by key/name.

    // =========================================================================
    // ADDITIONAL HELPERS (OPTIONAL)
    // =========================================================================
    // TODO: Add sound playback/retrieval helpers and a dispose() method to free GPU/audio resources
}
