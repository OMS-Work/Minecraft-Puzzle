/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.networking;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Permissive payload type registry matching the module's public surface. */
public class PayloadTypeRegistryImpl<B extends FriendlyByteBuf> implements PayloadTypeRegistry {

    public static final PayloadTypeRegistryImpl<FriendlyByteBuf> CONFIGURATION_C2S =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.CONFIGURATION, PacketFlow.SERVERBOUND);
    public static final PayloadTypeRegistryImpl<FriendlyByteBuf> CONFIGURATION_S2C =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.CONFIGURATION, PacketFlow.CLIENTBOUND);
    public static final PayloadTypeRegistryImpl<RegistryFriendlyByteBuf> PLAY_C2S =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.PLAY, PacketFlow.SERVERBOUND);
    public static final PayloadTypeRegistryImpl<RegistryFriendlyByteBuf> PLAY_S2C =
            new PayloadTypeRegistryImpl<>(ConnectionProtocol.PLAY, PacketFlow.CLIENTBOUND);

    private final Map<ResourceLocation, CustomPacketPayload.TypeAndCodec<?, ?>> types = new HashMap<>();
    private final ConnectionProtocol state;
    private final PacketFlow side;

    private PayloadTypeRegistryImpl(ConnectionProtocol state, PacketFlow side) {
        this.state = state;
        this.side = side;
    }

    @Override
    public CustomPacketPayload.TypeAndCodec register(CustomPacketPayload.Type type, StreamCodec codec) {
        PayloadChannel.registerCodec(type, codec);
        CustomPacketPayload.TypeAndCodec value = new CustomPacketPayload.TypeAndCodec(type, codec);
        if (type != null && type.id() != null) {
            types.put(type.id(), value);
        }
        return value;
    }

    public CustomPacketPayload.TypeAndCodec<?, ?> get(ResourceLocation id) {
        return types.get(id);
    }

    public CustomPacketPayload.TypeAndCodec<?, ?> get(CustomPacketPayload.Type<?> type) {
        return type == null ? null : types.get(type.id());
    }

    public ConnectionProtocol getPhase() {
        return state;
    }

    public PacketFlow getSide() {
        return side;
    }
}
