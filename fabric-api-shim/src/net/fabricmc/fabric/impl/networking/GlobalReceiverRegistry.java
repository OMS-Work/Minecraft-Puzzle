/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.networking;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Permissive receiver registry: the module's implementation refuses handlers whose payload type was
 * not registered first, which breaks several mods during mixed startup. Handlers are accepted as-is.
 */
public final class GlobalReceiverRegistry<H> {

    public static final int DEFAULT_CHANNEL_NAME_MAX_LENGTH = 64;

    private final Map<ResourceLocation, H> handlers = new LinkedHashMap<>();

    public GlobalReceiverRegistry(PacketFlow side, ConnectionProtocol phase,
                                  PayloadTypeRegistryImpl<?> payloadTypeRegistry) {
    }

    public H getHandler(ResourceLocation id) {
        return handlers.get(id);
    }

    public boolean registerGlobalReceiver(ResourceLocation id, H handler) {
        handlers.put(id, handler);
        return true;
    }

    public H unregisterGlobalReceiver(ResourceLocation id) {
        return handlers.remove(id);
    }

    public Map<ResourceLocation, H> getHandlers() {
        return handlers;
    }

    public Set<ResourceLocation> getChannels() {
        return handlers.keySet();
    }

    public void startSession(AbstractNetworkAddon<H> addon) {
    }

    public void endSession(AbstractNetworkAddon<H> addon) {
    }
}
