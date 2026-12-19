/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.fabricmc.fabric.impl.networking;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Permissive receiver registry: the module's implementation refuses handlers whose payload type was not registered first, which breaks several mods during mixed startup. Handlers are accepted as-is. */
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
