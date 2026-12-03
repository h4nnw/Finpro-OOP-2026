package com.GroupA.frontend.model;

public class Tile {

    // =========================================================================
    // UML ATTRIBUTES
    // =========================================================================
    private int x;
    private int y;
    private int z; //the stack height
    private String face;
    private boolean active;

    // =========================================================================
    // CONSTRUCTORS & GETTERS / SETTERS
    // =========================================================================
    public Tile () {
        reset();
    }

    public Tile(int x, int y, int z, String face) { // [10]
        init(x, y, z, face); // [11]
    }
    public void init (int x, int y, int z, String face) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.face = face;
        this.active = true;
    }

    public int getX() { return x; }
    public void setX (int x) { this.x = x; }
    public int getY() { return y; }
    public void setY (int y) { this.y = y; }
    public int getZ() { return z; }
    public void setZ (int z) { this.z = z; }
    public String getFace() { return face; }
    public void setFace (String Face) { this.face = face; }
    public boolean isActive() { return active; }
    public void setActive (boolean active) { this.active = active; }

    // =========================================================================
    // UML METHODS
    // =========================================================================
    public void reset() {
        this.x = 0;
        this.y = 0;
        this.z = 0;
        this.face = null;
        this.active = false;
    }
}
