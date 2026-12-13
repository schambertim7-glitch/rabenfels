package de.rabenfels.flut;

public enum TsunamiType {
    SMALL("small", "Kleine Flut", 0.35f),
    LARGE("large", "Große Flut", 0.9f),
    MEGA("mega", "Megaflut", 1.8f),
    APOCALYPSE("apocalypse", "Apokalypse", 3.2f);

    public final String id;
    public final String displayName;
    /** Maximale Kamera-Auslenkung in Grad. */
    public final float shakeDegrees;

    TsunamiType(String id, String displayName, float shakeDegrees) {
        this.id = id;
        this.displayName = displayName;
        this.shakeDegrees = shakeDegrees;
    }

    public double height() {
        return TsunamiConfig.HEIGHT[ordinal()].get();
    }

    public double speed() {
        return TsunamiConfig.SPEED[ordinal()].get();
    }

    public double baseChance() {
        return TsunamiConfig.CHANCE[ordinal()].get();
    }

    public static TsunamiType byIndex(int i) {
        TsunamiType[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
