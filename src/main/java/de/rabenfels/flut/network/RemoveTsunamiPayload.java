package de.rabenfels.flut.network;

import de.rabenfels.flut.RabenfelsMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record RemoveTsunamiPayload(UUID id) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RemoveTsunamiPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RabenfelsMod.MODID, "remove_tsunami"));

    public static final StreamCodec<FriendlyByteBuf, RemoveTsunamiPayload> CODEC =
            CustomPacketPayload.codec(RemoveTsunamiPayload::write, RemoveTsunamiPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
    }

    private static RemoveTsunamiPayload read(FriendlyByteBuf buf) {
        return new RemoveTsunamiPayload(buf.readUUID());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
