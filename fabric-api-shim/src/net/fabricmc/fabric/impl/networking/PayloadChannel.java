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

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Payload type/codec registry plus the client-side receiver table. */
public final class PayloadChannel {

    private static final boolean DEBUG = Boolean.getBoolean("puzzle.debug.payload");
    private static final Map<net.minecraft.resources.ResourceLocation, StreamCodec<net.minecraft.network.FriendlyByteBuf,
            CustomPacketPayload>> CODECS = new ConcurrentHashMap<>();
    private static final Map<CustomPacketPayload.Type<?>, ClientPlayNetworking.PlayPayloadHandler> HANDLERS =
            new ConcurrentHashMap<>();
    private static final Map<CustomPacketPayload.Type<?>, net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.PlayPayloadHandler<?>>
            SERVER_HANDLERS = new ConcurrentHashMap<>();

    private PayloadChannel() {
    }

    @SuppressWarnings("unchecked")
    /** Payload types with a server-side global receiver. */
    public static java.util.Set<CustomPacketPayload.Type<?>> serverHandlerTypes() {
        return new java.util.HashSet<>(SERVER_HANDLERS.keySet());
    }

    /** Payload types with a client-side global receiver. */
    public static java.util.Set<CustomPacketPayload.Type<?>> clientHandlerTypes() {
        return new java.util.HashSet<>(HANDLERS.keySet());
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> serverHandlerIds() {
        java.util.Set<net.minecraft.resources.ResourceLocation> ids = new java.util.HashSet<>();
        for (CustomPacketPayload.Type<?> type : SERVER_HANDLERS.keySet()) {
            ids.add(type.id());
        }
        return ids;
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> clientHandlerIds() {
        java.util.Set<net.minecraft.resources.ResourceLocation> ids = new java.util.HashSet<>();
        for (CustomPacketPayload.Type<?> type : HANDLERS.keySet()) {
            ids.add(type.id());
        }
        return ids;
    }

    public static java.util.Set<net.minecraft.resources.ResourceLocation> codecIds() {
        return new java.util.HashSet<>(CODECS.keySet());
    }

    public static net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.PlayPayloadHandler<?>
            unregisterServerHandler(net.minecraft.resources.ResourceLocation id) {
        for (CustomPacketPayload.Type<?> type : SERVER_HANDLERS.keySet()) {
            if (type.id().equals(id)) {
                return SERVER_HANDLERS.remove(type);
            }
        }
        return null;
    }

    public static ClientPlayNetworking.PlayPayloadHandler unregisterHandler(
            net.minecraft.resources.ResourceLocation id) {
        for (CustomPacketPayload.Type<?> type : HANDLERS.keySet()) {
            if (type.id().equals(id)) {
                return HANDLERS.remove(type);
            }
        }
        return null;
    }

    public static void registerCodec(CustomPacketPayload.Type<?> type, StreamCodec<?, ?> codec) {
        CODECS.put(type.id(), (StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload>) codec);
    }

    /** Wraps the vanilla fallback so unknown ids can resolve against the live registry. */
    public static CustomPacketPayload.FallbackProvider fallback(CustomPacketPayload.FallbackProvider delegate) {
        return id -> {
            StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload> known = CODECS.get(id);
            if (DEBUG) {
                System.out.println("[Puzzle] compat: payload fallback " + id + " known=" + (known != null) + " size=" + CODECS.size());
            }
            if (known != null) {
                return known;
            }
            return delegate.create(id);
        };
    }


    /** Builds a codec that resolves payload ids against the live registry on every use. */
    @SuppressWarnings("unchecked")
    public static StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload> dynamicCodec(
            CustomPacketPayload.FallbackProvider fallback, java.util.List<CustomPacketPayload.TypeAndCodec<?, ?>> list) {
        java.util.Map<net.minecraft.resources.ResourceLocation, StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload>> fixed =
                new java.util.HashMap<>();
        for (CustomPacketPayload.TypeAndCodec<?, ?> entry : list) {
            fixed.put(entry.type().id(), (StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload>) entry.codec());
        }
        return new StreamCodec<>() {
            @Override
            public CustomPacketPayload decode(net.minecraft.network.FriendlyByteBuf buf) {
                net.minecraft.resources.ResourceLocation id = buf.readResourceLocation();
                StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload> codec = CODECS.get(id);
                if (codec == null) {
                    codec = fixed.get(id);
                }
                if (codec != null) {
                    return codec.decode(buf);
                }
                if (DEBUG) {
                    System.out.println("[Puzzle] compat: payload decode " + id + " fell back");
                }
                return (CustomPacketPayload) fallback.create(id).decode(buf);
            }

            @Override
            public void encode(net.minecraft.network.FriendlyByteBuf buf, CustomPacketPayload payload) {
                StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload> codec = CODECS.get(payload.type().id());
                if (codec == null) {
                    codec = fixed.get(payload.type().id());
                }
                if (codec == null) {
                    throw new io.netty.handler.codec.EncoderException("Unknown custom packet payload to encode: " + payload.type().id());
                }
                buf.writeResourceLocation(payload.type().id());
                if (DEBUG) {
                    System.out.println("[Puzzle] compat: payload encode " + payload.type().id() + " via " + (CODECS.containsKey(payload.type().id()) ? "registry" : "list"));
                }
                codec.encode(buf, payload);
            }
        };
    }
    /** Appends every registered payload type to the vanilla codec list. */
    public static java.util.List<CustomPacketPayload.TypeAndCodec<?, ?>> augment(java.util.List<CustomPacketPayload.TypeAndCodec<?, ?>> list) {
        if (CODECS.isEmpty()) {
            return list;
        }
        if (DEBUG) {
            System.out.println("[Puzzle] compat: payload list augmented with " + CODECS.keySet());
        }
        java.util.List<CustomPacketPayload.TypeAndCodec<?, ?>> merged = new java.util.ArrayList<>(list);
        for (java.util.Map.Entry<net.minecraft.resources.ResourceLocation, StreamCodec<net.minecraft.network.FriendlyByteBuf,
                CustomPacketPayload>> entry : CODECS.entrySet()) {
            boolean present = false;
            for (CustomPacketPayload.TypeAndCodec<?, ?> existing : merged) {
                if (existing.type().id().equals(entry.getKey())) {
                    present = true;
                    break;
                }
            }
            if (!present) {
                merged.add(new CustomPacketPayload.TypeAndCodec<>(new CustomPacketPayload.Type<>(entry.getKey()), entry.getValue()));
            }
        }
        return merged;
    }

    public static StreamCodec<net.minecraft.network.FriendlyByteBuf, CustomPacketPayload> codec(
            net.minecraft.resources.ResourceLocation id) {
        return CODECS.get(id);
    }

    public static void registerServerHandler(CustomPacketPayload.Type<?> type,
                                             net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.PlayPayloadHandler<?> handler) {
        if (type != null && handler != null) {
            SERVER_HANDLERS.put(type, handler);
        }
    }

    public static void registerHandler(CustomPacketPayload.Type<?> type,
                                       ClientPlayNetworking.PlayPayloadHandler handler) {
        HANDLERS.put(type, handler);
    }

    public static boolean handle(CustomPacketPayload payload) {
        ClientPlayNetworking.PlayPayloadHandler handler = HANDLERS.get(payload.type());
        if (handler == null) {
            return false;
        }
        handler.receive(payload, new ClientPlayNetworking.Context() {
            @Override
            public net.minecraft.client.Minecraft client() {
                return net.minecraft.client.Minecraft.getInstance();
            }

            @Override
            public net.minecraft.client.player.LocalPlayer player() {
                return net.minecraft.client.Minecraft.getInstance().player;
            }

            @Override
            public net.fabricmc.fabric.api.networking.v1.PacketSender responseSender() {
                return net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.getSender();
            }
        });
        return true;
    }

    /** Server-side dispatch: invokes a global receiver registered via ServerPlayNetworking. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean handleServer(CustomPacketPayload payload,
                                       net.minecraft.server.level.ServerPlayer player) {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.PlayPayloadHandler handler =
                SERVER_HANDLERS.get(payload.type());
        if (handler == null) {
            return false;
        }
        handler.receive(payload, new net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.Context() {
            @Override
            public net.minecraft.server.MinecraftServer server() {
                return player.getServer();
            }

            @Override
            public net.minecraft.server.level.ServerPlayer player() {
                return player;
            }

            @Override
            public net.fabricmc.fabric.api.networking.v1.PacketSender responseSender() {
                return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.getSender(player);
            }
        });
        return true;
    }
}
