package de.rabenfels.flut.network;

import de.rabenfels.flut.client.ClientTsunamiState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void onSpawn(SpawnTsunamiPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTsunamiState.add(payload));
    }

    public static void onRemove(RemoveTsunamiPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTsunamiState.remove(payload.id()));
    }
}
