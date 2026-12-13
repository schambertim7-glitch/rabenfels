package de.rabenfels.flut.network;

import de.rabenfels.flut.RabenfelsMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Server -> Client: eine neue Welle. Der Client berechnet die Position selbst aus Startpunkt, Tempo und Spielzeit. */
public record SpawnTsunamiPayload(UUID id, int type, String dimension,
                                  double startX, double startZ, double dirX, double dirZ, double baseY,
                                  float width, float height, float speed, float travel,
                                  long startTick, float shakeRange) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SpawnTsunamiPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RabenfelsMod.MODID, "spawn_tsunami"));

    public static final StreamCodec<FriendlyByteBuf, SpawnTsunamiPayload> CODEC =
            CustomPacketPayload.codec(SpawnTsunamiPayload::write, SpawnTsunamiPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeInt(type);
        buf.writeUtf(dimension);
        buf.writeDouble(startX);
        buf.writeDouble(startZ);
        buf.writeDouble(dirX);
        buf.writeDouble(dirZ);
        buf.writeDouble(baseY);
        buf.writeFloat(width);
        buf.writeFloat(height);
        buf.writeFloat(speed);
        buf.writeFloat(travel);
        buf.writeLong(startTick);
        buf.writeFloat(shakeRange);
    }

    private static SpawnTsunamiPayload read(FriendlyByteBuf buf) {
        return new SpawnTsunamiPayload(
                buf.readUUID(), buf.readInt(), buf.readUtf(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readLong(), buf.readFloat());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
