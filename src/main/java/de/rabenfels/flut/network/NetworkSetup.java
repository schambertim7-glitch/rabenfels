package de.rabenfels.flut.network;

import de.rabenfels.flut.RabenfelsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = RabenfelsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class NetworkSetup {
    private NetworkSetup() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SpawnTsunamiPayload.TYPE, SpawnTsunamiPayload.CODEC, ClientPayloadHandler::onSpawn);
        registrar.playToClient(RemoveTsunamiPayload.TYPE, RemoveTsunamiPayload.CODEC, ClientPayloadHandler::onRemove);
    }
}
