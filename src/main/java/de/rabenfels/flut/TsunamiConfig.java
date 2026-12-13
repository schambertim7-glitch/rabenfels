package de.rabenfels.flut;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TsunamiConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue[] HEIGHT = new ModConfigSpec.DoubleValue[4];
    public static final ModConfigSpec.DoubleValue[] SPEED = new ModConfigSpec.DoubleValue[4];
    public static final ModConfigSpec.DoubleValue[] CHANCE = new ModConfigSpec.DoubleValue[4];
    public static final ModConfigSpec.DoubleValue[] DAMAGE_HEARTS = new ModConfigSpec.DoubleValue[3];
    public static final ModConfigSpec.DoubleValue NONE_CHANCE;

    public static final ModConfigSpec.DoubleValue RAIN_BONUS;
    public static final ModConfigSpec.IntValue DRY_DAYS;
    public static final ModConfigSpec.DoubleValue DRY_MEGA_BONUS;
    public static final ModConfigSpec.DoubleValue DRY_APOCALYPSE_BONUS;
    public static final ModConfigSpec.IntValue MINING_BLOCKS;
    public static final ModConfigSpec.DoubleValue MINING_BONUS;

    public static final ModConfigSpec.IntValue CHECK_INTERVAL_DAYS;
    public static final ModConfigSpec.IntValue SPAWN_DISTANCE;
    public static final ModConfigSpec.IntValue TRAVEL_DISTANCE;
    public static final ModConfigSpec.IntValue WAVE_WIDTH;
    public static final ModConfigSpec.IntValue SHAKE_RANGE;
    public static final ModConfigSpec.BooleanValue ANNOUNCE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        String[] ids = {"kleine_flut", "grosse_flut", "megaflut", "apokalypse"};
        String[] names = {"Kleine Flut", "Grosse Flut", "Megaflut", "Apokalypse"};
        double[] heights = {15, 30, 60, 80};
        double[] speeds = {8, 12, 18, 14};
        double[] chances = {25, 18, 10, 7};
        double[] damage = {0, 5, 9.5};

        b.comment("Wellenhoehe (Bloecke) und Geschwindigkeit (Bloecke pro Sekunde)").push("wellen");
        for (int i = 0; i < 4; i++) {
            HEIGHT[i] = b.comment("Hoehe in Bloecken: " + names[i])
                    .defineInRange(ids[i] + "_hoehe", heights[i], 1.0, 400.0);
            SPEED[i] = b.comment("Geschwindigkeit in Bloecken pro Sekunde: " + names[i])
                    .defineInRange(ids[i] + "_tempo", speeds[i], 0.5, 100.0);
        }
        b.comment("Breite der Welle in Bloecken")
                .push("form");
        WAVE_WIDTH = b.defineInRange("breite", 400, 40, 2000);
        b.pop();
        b.comment("Schaden bei direktem Treffer in Herzen (Apokalypse = immer Sofort-Tod)")
                .push("schaden");
        for (int i = 0; i < 3; i++) {
            DAMAGE_HEARTS[i] = b.defineInRange(ids[i] + "_herzen", damage[i], 0.0, 100.0);
        }
        b.pop();
        b.pop();

        b.comment("Grundwahrscheinlichkeiten in Prozent. Werden automatisch auf genau 100 % umgerechnet.")
                .push("wahrscheinlichkeiten");
        NONE_CHANCE = b.defineInRange("kein_tsunami", 40.0, 0.0, 100.0);
        for (int i = 0; i < 4; i++) {
            CHANCE[i] = b.defineInRange(ids[i], chances[i], 0.0, 100.0);
        }
        b.pop();

        b.comment("Boni in Prozentpunkten (werden von 'Kein Tsunami' abgezogen)").push("boni");
        RAIN_BONUS = b.comment("Bonus pro neuem Regenabschnitt fuer den vom Wahrscheinlichkeitsrad gewaehlten Typ")
                .defineInRange("regen_bonus", 5.0, 0.0, 100.0);
        DRY_DAYS = b.comment("Minecraft-Tage ohne Regen, bis der Trockenheits-Bonus gilt")
                .defineInRange("trocken_tage", 5, 1, 1000);
        DRY_MEGA_BONUS = b.defineInRange("trocken_bonus_megaflut", 15.0, 0.0, 100.0);
        DRY_APOCALYPSE_BONUS = b.defineInRange("trocken_bonus_apokalypse", 5.0, 0.0, 100.0);
        MINING_BLOCKS = b.comment("Abgebaute Stein-/Erzbloecke, ab denen der Bergbau-Bonus gilt")
                .defineInRange("bergbau_bloecke", 128, 1, 1000000);
        MINING_BONUS = b.comment("Bergbau-Bonus fuer JEDEN der vier Tsunami-Typen")
                .defineInRange("bergbau_bonus", 10.0, 0.0, 100.0);
        b.pop();

        b.comment("Ablauf").push("ablauf");
        CHECK_INTERVAL_DAYS = b.comment("Ereignisrad wird alle X Minecraft-Tage gedreht")
                .defineInRange("ereignisrad_alle_tage", 1, 1, 1000);
        SPAWN_DISTANCE = b.comment("So weit vor dem Zielspieler entsteht die Welle (Bloecke)")
                .defineInRange("start_entfernung", 500, 50, 5000);
        TRAVEL_DISTANCE = b.comment("Gesamtstrecke, die die Welle zurücklegt, bevor sie verschwindet (Bloecke)")
                .defineInRange("strecke", 1400, 100, 10000);
        SHAKE_RANGE = b.comment("Entfernung, ab der der Bildschirm wackelt (Bloecke)")
                .defineInRange("wackel_reichweite", 300, 20, 3000);
        ANNOUNCE = b.comment("Warnmeldung in der Actionbar anzeigen")
                .define("warnmeldung", true);
        b.pop();

        SPEC = b.build();
    }

    private TsunamiConfig() {}
}
