package de.rabenfels.flut;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Speichert Boni, Regen-/Trockenheitszustand und Bergbau-Zaehler pro Welt. */
public class TsunamiSavedData extends SavedData {
    public static final String NAME = "rabenfels_tsunami";

    public final double[] rainBonus = new double[4];
    public long lastRainDay = Long.MIN_VALUE;
    public long lastWheelDay = Long.MIN_VALUE;
    public boolean wasRaining = false;
    public final Map<UUID, Integer> mined = new HashMap<>();

    public static TsunamiSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TsunamiSavedData::new, TsunamiSavedData::load, DataFixTypes.LEVEL), NAME);
    }

    public static TsunamiSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TsunamiSavedData d = new TsunamiSavedData();
        for (int i = 0; i < 4; i++) {
            d.rainBonus[i] = tag.getDouble("rain" + i);
        }
        if (tag.contains("lastRainDay")) d.lastRainDay = tag.getLong("lastRainDay");
        if (tag.contains("lastWheelDay")) d.lastWheelDay = tag.getLong("lastWheelDay");
        d.wasRaining = tag.getBoolean("wasRaining");
        CompoundTag m = tag.getCompound("mined");
        for (String key : m.getAllKeys()) {
            try {
                d.mined.put(UUID.fromString(key), m.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // kaputter Eintrag wird verworfen
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        for (int i = 0; i < 4; i++) {
            tag.putDouble("rain" + i, rainBonus[i]);
        }
        if (lastRainDay != Long.MIN_VALUE) tag.putLong("lastRainDay", lastRainDay);
        if (lastWheelDay != Long.MIN_VALUE) tag.putLong("lastWheelDay", lastWheelDay);
        tag.putBoolean("wasRaining", wasRaining);
        CompoundTag m = new CompoundTag();
        for (Map.Entry<UUID, Integer> e : mined.entrySet()) {
            m.putInt(e.getKey().toString(), e.getValue());
        }
        tag.put("mined", m);
        return tag;
    }

    public int maxMined() {
        int max = 0;
        for (int v : mined.values()) max = Math.max(max, v);
        return max;
    }

    /** Alles zurueck auf Grundwerte, sobald ein Tsunami ausgeloest wurde. */
    public void resetAfterTsunami(long currentDay) {
        for (int i = 0; i < 4; i++) rainBonus[i] = 0.0;
        lastRainDay = currentDay;
        mined.clear();
        setDirty();
    }
}
