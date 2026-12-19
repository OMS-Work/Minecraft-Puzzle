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
package net.neoforged.neoforge.network.registration;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import net.neoforged.neoforge.network.handling.ServerPayloadContext;
import net.neoforged.neoforge.network.handling.SimplePayloadContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bridges NeoForge payload registration into the shared payload channel used for dispatch. */
public final class NeoForgePayloads {

    private static final Map<CustomPacketPayload.Type<?>, IPayloadHandler<?>> HANDLERS = new ConcurrentHashMap<>();

    private NeoForgePayloads() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(CustomPacketPayload.Type<?> type, StreamCodec<?, ?> codec, IPayloadHandler<?> handler) {
        PayloadChannel.registerCodec(type, codec);
        // Default main-thread execution: the handler runs through the context's enqueueWork, matching
        // NeoForge MainThreadPayloadHandler semantics. Directional handlers keep their own side split.
        IPayloadHandler<?> wrapped = handler instanceof DirectionalPayloadHandler
                ? handler
                : new MainThreadPayloadHandler<>(handler);
        HANDLERS.put(type, wrapped);
    }

    /** Client-side dispatch (payload arrived on the client). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean handle(CustomPacketPayload payload) {
        return dispatch(payload, null);
    }

    /** Server-side dispatch (payload arrived on the server from a player). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean handleServer(CustomPacketPayload payload, ServerPlayer player) {
        return dispatch(payload, player);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean dispatch(CustomPacketPayload payload, ServerPlayer player) {
        IPayloadHandler handler = HANDLERS.get(payload.type());
        if (handler == null) {
            return false;
        }
        if (handler instanceof DirectionalPayloadHandler directional) {
            handler = player != null ? directional.serverHandler() : directional.clientHandler();
        }
        if (handler == null) {
            return false;
        }
        IPayloadContext context = player != null ? new ServerPayloadContext(player) : new SimplePayloadContext();
        handler.handle(payload, context);
        return true;
    }
}
