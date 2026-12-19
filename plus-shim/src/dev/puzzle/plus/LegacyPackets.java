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
package dev.puzzle.plus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Bridges the pre-1.20.2 packet API: translated mods still call
 * {@code new ClientboundCustomPayloadPacket(ResourceLocation, FriendlyByteBuf)}, which no longer
 * exists. {@link LegacyPacketFix} rewrites those constructor calls into these factories.
 *
 * <p>1.21.1 encodes custom payloads through a type registry; a payload whose type was never
 * registered fails with "Unknown custom packet payload to encode". Modded 1.20.1 code used the old
 * channel API and therefore never registers a {@link CustomPacketPayload.Type}, so the factories
 * register a raw codec for the channel with Fabric's payload registry (best effort).</p>
 */
public final class LegacyPackets {

    private static final Map<ResourceLocation, CustomPacketPayload.Type<RawPayload>> TYPES =
            new ConcurrentHashMap<>();

    private LegacyPackets() {
    }

    public static ClientboundCustomPayloadPacket clientbound(ResourceLocation id, FriendlyByteBuf buf) {
        return new ClientboundCustomPayloadPacket(new RawPayload(id, bytes(buf), typeFor(id)));
    }

    public static ServerboundCustomPayloadPacket serverbound(ResourceLocation id, FriendlyByteBuf buf) {
        return new ServerboundCustomPayloadPacket(new RawPayload(id, bytes(buf), typeFor(id)));
    }

    private static byte[] bytes(FriendlyByteBuf buf) {
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        return data;
    }

    private static CustomPacketPayload.Type<RawPayload> typeFor(ResourceLocation id) {
        return TYPES.computeIfAbsent(id, key -> {
            CustomPacketPayload.Type<RawPayload> type = new CustomPacketPayload.Type<>(key);
            StreamCodec<FriendlyByteBuf, RawPayload> codec = StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeResourceLocation(payload.id());
                        buf.writeByteArray(payload.data());
                    },
                    buf -> new RawPayload(buf.readResourceLocation(), buf.readByteArray(), type));
            register("playS2C", type, codec);
            register("playC2S", type, codec);
            return type;
        });
    }

    private static void register(String side, CustomPacketPayload.Type<RawPayload> type, StreamCodec<?, ?> codec) {
        try {
            Class<?> registry = Class.forName("net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry");
            Object instance = registry.getMethod(side).invoke(null);
            instance.getClass().getMethod("register", CustomPacketPayload.Type.class, StreamCodec.class)
                    .invoke(instance, type, codec);
        } catch (Throwable ignored) {
            // Fabric API absent or a different networking implementation: the payload still encodes
            // through vanilla's fallback where possible.
        }
    }

    /** Minimal payload carrying a legacy channel id and raw bytes. */
    public record RawPayload(ResourceLocation id, byte[] data,
                             CustomPacketPayload.Type<RawPayload> type) implements CustomPacketPayload {
    }
}
