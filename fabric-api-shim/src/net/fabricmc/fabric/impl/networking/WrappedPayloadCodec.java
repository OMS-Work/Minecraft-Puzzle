/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.networking;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Wraps vanilla's custom-payload codec so payload types registered by mods can actually be encoded
 * and decoded. Vanilla only knows its own types and falls back to {@code DiscardedPayload}, which
 * makes any mod payload fail with a ClassCastException.
 */
public final class WrappedPayloadCodec
        implements StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> {

    private final StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> delegate;

    public WrappedPayloadCodec(StreamCodec<RegistryFriendlyByteBuf, ClientboundCustomPayloadPacket> delegate) {
        this.delegate = delegate;
    }

    @Override
    public ClientboundCustomPayloadPacket decode(RegistryFriendlyByteBuf buffer) {
        buffer.markReaderIndex();
        ResourceLocation id = buffer.readResourceLocation();
        StreamCodec<FriendlyByteBuf, CustomPacketPayload> codec = PayloadChannel.codec(id);
        if (codec == null) {
            buffer.resetReaderIndex();
            return delegate.decode(buffer);
        }
        return new ClientboundCustomPayloadPacket(codec.decode(buffer));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void encode(RegistryFriendlyByteBuf buffer, ClientboundCustomPayloadPacket packet) {
        CustomPacketPayload payload = packet.payload();
        StreamCodec<FriendlyByteBuf, CustomPacketPayload> codec = PayloadChannel.codec(payload.type().id());
        if (codec == null) {
            delegate.encode(buffer, packet);
            return;
        }
        buffer.writeResourceLocation(payload.type().id());
        codec.encode(buffer, payload);
    }
}
