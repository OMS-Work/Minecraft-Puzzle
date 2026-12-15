/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
