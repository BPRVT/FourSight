package com.foursight.engine;

/**
 * Difficulty levels map to a minimax search depth (number of plies looked ahead).
 * Deeper search = stronger, slower play.
 */
public enum Difficulty {
    EASY(3),
    MEDIUM(5),
    HARD(7),
    INSANE(9);

    private final int depth;

    Difficulty(int depth) {
        this.depth = depth;
    }

    public int depth() {
        return depth;
    }

    /** Case-insensitive lookup with a safe default of {@link #MEDIUM}. */
    public static Difficulty fromString(String name) {
        if (name == null) {
            return MEDIUM;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MEDIUM;
        }
    }
}
