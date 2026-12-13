package de.rabenfels.flut;

import de.rabenfels.flut.network.RemoveTsunamiPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Server-Logik: Zufallsraeder, Boni, Wellenbewegung, Treffer.
 * Es werden niemals Bloecke gesetzt oder veraendert, daher gibt es nichts, was aufgeraeumt werden muss.
 */
public final class TsunamiManager {
    private static final List<ActiveTsunami> ACTIVE = new ArrayList<>();
    private static final Random RNG = new Random();
    /** So weit unter der Oberflaeche (Bloecke) wird ein Spieler noch von der Welle erfasst. */
    private static final double GROUND_MARGIN = 6.0;

    private TsunamiManager() {}

    // ------------------------------------------------------------------ Lebenszyklus

    public static void reset() {
        ACTIVE.clear();
    }

    public static void tick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        TsunamiSavedData data = TsunamiSavedData.get(overworld);
        long day = overworld.getDayTime() / 24000L;

        if (data.lastWheelDay == Long.MIN_VALUE) {
            data.lastWheelDay = day;
            data.lastRainDay = day;
            data.setDirty();
        }
        if (day < data.lastWheelDay) {
            data.lastWheelDay = day;
            data.setDirty();
        }

        boolean raining = overworld.isRaining();
        if (raining && !data.wasRaining) {
            spinProbabilityWheel(data);
        }
        if (raining != data.wasRaining) {
            data.wasRaining = raining;
            data.setDirty();
        }
        if (raining && data.lastRainDay != day) {
            data.lastRainDay = day;
            data.setDirty();
        }

        if (day - data.lastWheelDay >= TsunamiConfig.CHECK_INTERVAL_DAYS.get()) {
            data.lastWheelDay = day;
            data.setDirty();
            spinEventWheel(server, data, day);
        }

        tickWaves(server);
    }

    // ------------------------------------------------------------------ Raeder

    /** Rad 1: bestimmt, welcher Typ durch einen neuen Regenabschnitt einen Bonus bekommt. */
    private static void spinProbabilityWheel(TsunamiSavedData data) {
        int idx = RNG.nextInt(4);
        data.rainBonus[idx] += TsunamiConfig.RAIN_BONUS.get();
        data.setDirty();
        RabenfelsMod.LOGGER.info("Rabenfels: Regen-Bonus +{} fuer {}", TsunamiConfig.RAIN_BONUS.get(),
                TsunamiType.byIndex(idx).displayName);
    }

    /** Wahrscheinlichkeiten [0]=kein Tsunami, [1..4]=Typen. Summe ist immer 100. */
    public static double[] chances(ServerLevel overworld, TsunamiSavedData data) {
        double[] p = new double[5];
        p[0] = TsunamiConfig.NONE_CHANCE.get();
        for (int i = 0; i < 4; i++) p[i + 1] = TsunamiConfig.CHANCE[i].get();
        double sum = 0;
        for (double v : p) sum += v;
        if (sum <= 0.0) {
            p[0] = 100.0;
        } else {
            for (int i = 0; i < p.length; i++) p[i] = p[i] * 100.0 / sum;
        }

        for (int i = 0; i < 4; i++) shift(p, i + 1, data.rainBonus[i]);

        if (isDry(overworld, data)) {
            shift(p, TsunamiType.MEGA.ordinal() + 1, TsunamiConfig.DRY_MEGA_BONUS.get());
            shift(p, TsunamiType.APOCALYPSE.ordinal() + 1, TsunamiConfig.DRY_APOCALYPSE_BONUS.get());
        }
        if (data.maxMined() >= TsunamiConfig.MINING_BLOCKS.get()) {
            for (int i = 0; i < 4; i++) shift(p, i + 1, TsunamiConfig.MINING_BONUS.get());
        }
        return p;
    }

    private static void shift(double[] p, int idx, double amount) {
        double take = Math.min(Math.max(0.0, amount), p[0]);
        p[0] -= take;
        p[idx] += take;
    }

    private static boolean isDry(ServerLevel overworld, TsunamiSavedData data) {
        if (data.lastRainDay == Long.MIN_VALUE) return false;
        long day = overworld.getDayTime() / 24000L;
        return day - data.lastRainDay >= TsunamiConfig.DRY_DAYS.get();
    }

    /** Rad 2: entscheidet, ob und welcher Tsunami entsteht. */
    public static String spinEventWheel(MinecraftServer server, TsunamiSavedData data, long day) {
        double[] p = chances(server.overworld(), data);
        double roll = RNG.nextDouble() * 100.0;
        double acc = 0.0;
        int idx = 0;
        for (int i = 0; i < p.length; i++) {
            acc += p[i];
            if (roll < acc) {
                idx = i;
                break;
            }
        }
        if (idx == 0) {
            return "Ereignisrad: Kein Tsunami (Wurf " + fmt(roll) + " von 100)";
        }
        TsunamiType type = TsunamiType.byIndex(idx - 1);
        ServerPlayer anchor = pickAnchor(server.overworld());
        if (anchor == null) {
            return "Ereignisrad: " + type.displayName + " gewürfelt, aber kein Spieler in der Oberwelt";
        }
        spawn(anchor.serverLevel(), type, anchor.getX(), anchor.getZ());
        data.resetAfterTsunami(day);
        return "Ereignisrad: " + type.displayName + " ausgelöst (Wurf " + fmt(roll) + " von 100). Alle Boni wurden zurückgesetzt.";
    }

    private static ServerPlayer pickAnchor(ServerLevel overworld) {
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer p : overworld.players()) {
            if (!p.isSpectator() && p.isAlive()) candidates.add(p);
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(RNG.nextInt(candidates.size()));
    }

    // ------------------------------------------------------------------ Wellen

    public static ActiveTsunami spawn(ServerLevel level, TsunamiType type, double anchorX, double anchorZ) {
        double angle = RNG.nextDouble() * Math.PI * 2.0;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        double dist = TsunamiConfig.SPAWN_DISTANCE.get();
        ActiveTsunami t = new ActiveTsunami(level.dimension(), type,
                anchorX - dx * dist, anchorZ - dz * dist, dx, dz,
                level.getSeaLevel(), TsunamiConfig.WAVE_WIDTH.get(), type.height(), type.speed(),
                TsunamiConfig.TRAVEL_DISTANCE.get(), level.getGameTime(), TsunamiConfig.SHAKE_RANGE.get());
        ACTIVE.add(t);
        for (ServerPlayer p : level.players()) {
            PacketDistributor.sendToPlayer(p, t.toPayload());
            if (TsunamiConfig.ANNOUNCE.get()) {
                p.displayClientMessage(Component.literal("⚠ " + type.displayName + " nähert sich!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            }
        }
        RabenfelsMod.LOGGER.info("Rabenfels: {} gestartet bei {} / {}", type.displayName, t.startX, t.startZ);
        return t;
    }

    public static void clearAll(MinecraftServer server) {
        for (ActiveTsunami t : ACTIVE) {
            broadcastRemove(server, t);
        }
        ACTIVE.clear();
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    public static void sendAllTo(ServerPlayer player) {
        for (ActiveTsunami t : ACTIVE) {
            if (t.dimension.equals(player.serverLevel().dimension())) {
                PacketDistributor.sendToPlayer(player, t.toPayload());
            }
        }
    }

    private static void broadcastRemove(MinecraftServer server, ActiveTsunami t) {
        ServerLevel level = server.getLevel(t.dimension);
        if (level == null) return;
        for (ServerPlayer p : level.players()) {
            PacketDistributor.sendToPlayer(p, new RemoveTsunamiPayload(t.id));
        }
    }

    private static void tickWaves(MinecraftServer server) {
        Iterator<ActiveTsunami> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveTsunami t = it.next();
            ServerLevel level = server.getLevel(t.dimension);
            if (level == null) {
                it.remove();
                continue;
            }
            double dist = t.speed * (level.getGameTime() - t.startTick) / 20.0;
            if (dist > t.travel) {
                broadcastRemove(server, t);
                it.remove();
                continue;
            }
            affectPlayers(level, t, dist);
        }
    }

    private static void affectPlayers(ServerLevel level, ActiveTsunami t, double dist) {
        double fx = t.startX + t.dirX * dist;
        double fz = t.startZ + t.dirZ * dist;
        double perpX = -t.dirZ;
        double perpZ = t.dirX;
        double timeSec = level.getGameTime() / 20.0;

        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            double vx = p.getX() - fx;
            double vz = p.getZ() - fz;
            double s = -(vx * t.dirX + vz * t.dirZ);
            double lat = vx * perpX + vz * perpZ;
            if (Math.abs(lat) > t.width * 0.5) continue;
            if (s < TsunamiGeometry.S_MIN * t.height || s > TsunamiGeometry.S_MAX * t.height) continue;

            int bx = Mth.floor(p.getX());
            int bz = Mth.floor(p.getZ());
            double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            double yAbove = p.getY() - ground;
            if (yAbove < -GROUND_MARGIN) continue;
            if (!TsunamiGeometry.contains(s, lat, yAbove, t.height, t.width, timeSec)) continue;

            // Erster Kontakt: Schaden (einmal pro Welle und Spieler)
            if (t.hit.add(p.getUUID()) && !p.isCreative()) {
                applyDamage(level, t, p);
            }
            if (!p.isAlive()) continue;

            // Mitziehen: feste Stroemung in Wellenrichtung, Gegenlaufen hilft nicht
            double v = t.speed / 20.0 * 1.05;
            p.setDeltaMovement(t.dirX * v, 0.06, t.dirZ * v);
            p.fallDistance = 0.0F;
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
        }
    }

    private static void applyDamage(ServerLevel level, ActiveTsunami t, ServerPlayer p) {
        switch (t.type) {
            case SMALL -> { }
            case LARGE, MEGA -> {
                double hearts = TsunamiConfig.DAMAGE_HEARTS[t.type.ordinal()].get();
                if (hearts > 0.0) {
                    p.invulnerableTime = 0;
                    p.hurt(level.damageSources().drown(), (float) (hearts * 2.0));
                }
            }
            case APOCALYPSE -> {
                p.invulnerableTime = 0;
                p.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
            }
        }
    }

    // ------------------------------------------------------------------ Bergbau

    public static boolean countsAsMined(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.BASE_STONE_NETHER)
                || s.is(Tags.Blocks.STONES)
                || s.is(Tags.Blocks.COBBLESTONES)
                || s.is(Tags.Blocks.ORES);
    }

    public static void addMined(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        TsunamiSavedData data = TsunamiSavedData.get(server.overworld());
        data.mined.merge(player.getUUID(), 1, Integer::sum);
        data.setDirty();
    }

    // ------------------------------------------------------------------ Status

    public static List<String> describe(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        TsunamiSavedData data = TsunamiSavedData.get(ow);
        double[] p = chances(ow, data);
        List<String> out = new ArrayList<>();
        out.add("Kein Tsunami: " + fmt(p[0]) + " %");
        for (TsunamiType t : TsunamiType.values()) {
            out.add(t.displayName + ": " + fmt(p[t.ordinal() + 1]) + " %");
        }
        long day = ow.getDayTime() / 24000L;
        long dry = data.lastRainDay == Long.MIN_VALUE ? 0 : day - data.lastRainDay;
        out.add("Tage ohne Regen: " + dry + " (Bonus ab " + TsunamiConfig.DRY_DAYS.get() + ")");
        out.add("Meiste abgebaute Steine/Erze eines Spielers: " + data.maxMined() + " / " + TsunamiConfig.MINING_BLOCKS.get());
        out.add("Aktive Wellen: " + ACTIVE.size());
        return out;
    }

    public static String rollNow(MinecraftServer server) {
        TsunamiSavedData data = TsunamiSavedData.get(server.overworld());
        long day = server.overworld().getDayTime() / 24000L;
        return spinEventWheel(server, data, day);
    }

    private static String fmt(double v) {
        return String.format("%.1f", v);
    }
}
