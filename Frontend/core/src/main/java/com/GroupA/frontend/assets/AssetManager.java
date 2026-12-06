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
    private static AssetManager instance;

    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Sound> sounds = new HashMap<>();
    private final Map<String, Music> musicTracks = new HashMap<>();
    private Music currentMusic;

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================
    private AssetManager() {
    }

    // =========================================================================
    // UML METHODS
    // =========================================================================
    public static AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    public void init() {
        loadTexture("background", "ui/background.png");
        loadTexture("btn", "ui/btn.png");
        loadTexture("btn_shapes", "ui/btn_shapes.png");
        for (int i = 1; i <= 21; i++) {
            String key = "tile" + i;
            loadTexture(key, "tiles/" + key + ".png");
        }

        registerMusic("Olivia Rodrigo Instruments", "bgm/orsongs.mp3");
        registerSound("tick", "sound/tick.mp3");
    }

    public void loadTexture(String key, String path) {
        if (textures.containsKey(key)) {
            return;
        }
        Texture texture = new Texture(Gdx.files.internal(path));
        textures.put(key, texture);
    }

    public Texture getTexture(String key) {
        return textures.get(key);
    }

    public void registerSound(String key, String path) {
        if (sounds.containsKey(key)) {
            return;
        }
        Sound sound = Gdx.audio.newSound(Gdx.files.internal(path));
        sounds.put(key, sound);
    }

    public Sound getSound(String key) { return sounds.get(key); }

    // =========================================================================
    // ADDITIONAL HELPERS (OPTIONAL)
    // =========================================================================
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

    public void startMusic(String key, float volume) {
        Music track = musicTracks.get(key);
        if (track != null && !track.isPlaying()) {
            track.setLooping(true);
            track.setVolume(volume);
            track.play();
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
