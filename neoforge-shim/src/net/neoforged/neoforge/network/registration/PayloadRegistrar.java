/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network.registration;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadHandler;

public class PayloadRegistrar {

    private final String namespace;

    public PayloadRegistrar(String namespace) {
        this.namespace = namespace;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(
            CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationToClient(
            CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationToServer(
            CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationBidirectional(
            CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public <T extends CustomPacketPayload> PayloadRegistrar commonBidirectional(
            CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        return register(type, codec, handler);
    }

    public PayloadRegistrar executesOn(HandlerThread thread) {
        return this;
    }

    /** NeoForge marks a payload/channel as optional for clients that do not have the mod. */
    public PayloadRegistrar optional() {
        return this;
    }

    public PayloadRegistrar optional(boolean optional) {
        return this;
    }

    public PayloadRegistrar versioned(String version) {
        return this;
    }

    private <T extends CustomPacketPayload> PayloadRegistrar register(
            CustomPacketPayload.Type<T> type, StreamCodec<?, ?> codec, IPayloadHandler<T> handler) {
        NeoForgePayloads.register(type, codec, handler);
        System.out.println("[Puzzle] payload registered by " + namespace + ": " + type.id());
        return this;
    }
}
