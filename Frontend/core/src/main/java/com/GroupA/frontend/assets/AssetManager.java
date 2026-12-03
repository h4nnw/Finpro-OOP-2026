package com.GroupA.frontend.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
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
    private final Map<String, Music> musicTracks = new HashMap<>();
    private Music currentMusic;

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

        registerMusic("driverslicense", "driverslicense.mp3");
        registerMusic("enoughforyou", "enoughforyou.mp3");
        registerMusic("favourite crime", "favourite crime.mp3");
        registerMusic("happier", "happier.mp3");
        registerMusic("lacy", "lacy.mp3");
        registerMusic("less", "less.mp3");
        registerMusic("teenagedream", "teenagedream.mp3");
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
    public void registerSound(String key, String path) {
        if (sounds.containsKey(key)) {
            return;
        }
        Sound sound = Gdx.audio.newSound(Gdx.files.internal(path));
        sounds.put(key, sound);
    }

    // =========================================================================
    // ADDITIONAL HELPERS (OPTIONAL)
    // =========================================================================
    // TODO: Add sound playback/retrieval helpers and a dispose() method to free GPU/audio resources
    public void registerMusic(String key, String path) {
        if (musicTracks.containsKey(key)) {
            return;
        }
        Music music = Gdx.audio.newMusic(Gdx.files.internal(path));
        music.setLooping(true);
        musicTracks.put(key, music);
    }

    public Music getMusic(String key) {
        return musicTracks.get(key);
    }

    public void playMusic(String key, float volume) {
        Music nextMusic = musicTracks.get(key);
        if (nextMusic == null) {
            return;
        }
        if (currentMusic != null && currentMusic != nextMusic) {
            currentMusic.stop();
        }
        currentMusic = nextMusic;
        currentMusic.setVolume(volume);
        currentMusic.play();
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
        }
    }

    public Sound getSound(String key) {
        return sounds.get(key);
    }

    public void playSound(String key) {
        Sound sound = sounds.get(key);
        if (sound != null) {
            sound.play();
        }
    }

    public void dispose() {
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
        textures.clear();

        for (Sound sound : sounds.values()) {
            sound.dispose();
        }
        sounds.clear();

        for (Music music : musicTracks.values()) {
            music.dispose();
        }
        musicTracks.clear();
        currentMusic = null;
    }
}
