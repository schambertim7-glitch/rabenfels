package de.rabenfels.flut;

import de.rabenfels.flut.network.SpawnTsunamiPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Eine laufende Welle auf dem Server. Es werden keine Bloecke veraendert. */
public final class ActiveTsunami {
    public final UUID id = UUID.randomUUID();
    public final ResourceKey<Level> dimension;
    public final TsunamiType type;
    public final double startX;
    public final double startZ;
    public final double dirX;
    public final double dirZ;
    public final double baseY;
    public final double width;
    public final double height;
    public final double speed;
    public final double travel;
    public final long startTick;
    public final double shakeRange;
    public final Set<UUID> hit = new HashSet<>();

    public ActiveTsunami(ResourceKey<Level> dimension, TsunamiType type, double startX, double startZ,
                         double dirX, double dirZ, double baseY, double width, double height,
                         double speed, double travel, long startTick, double shakeRange) {
        this.dimension = dimension;
        this.type = type;
        this.startX = startX;
        this.startZ = startZ;
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.baseY = baseY;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.travel = travel;
        this.startTick = startTick;
        this.shakeRange = shakeRange;
    }

    public SpawnTsunamiPayload toPayload() {
        return new SpawnTsunamiPayload(id, type.ordinal(), dimension.location().toString(),
                startX, startZ, dirX, dirZ, baseY,
                (float) width, (float) height, (float) speed, (float) travel, startTick, (float) shakeRange);
    }
}
