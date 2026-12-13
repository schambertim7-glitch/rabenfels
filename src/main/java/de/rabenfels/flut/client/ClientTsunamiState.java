package de.rabenfels.flut.client;

import de.rabenfels.flut.network.SpawnTsunamiPayload;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Auf dem Client bekannte Wellen. Enthaelt absichtlich keine Minecraft-Klassen. */
public final class ClientTsunamiState {
    private static final Map<UUID, SpawnTsunamiPayload> WAVES = new ConcurrentHashMap<>();

    private ClientTsunamiState() {}

    public static void add(SpawnTsunamiPayload payload) {
        WAVES.put(payload.id(), payload);
    }

    public static void remove(UUID id) {
        WAVES.remove(id);
    }

    public static void clear() {
        WAVES.clear();
    }

    public static Collection<SpawnTsunamiPayload> all() {
        return WAVES.values();
    }
}
