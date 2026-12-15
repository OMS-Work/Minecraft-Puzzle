/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.fabdemo;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A real custom payload used to verify the networking path end to end. */
public record DemoPayload(String text) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DemoPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("fabdemo", "hello"));

    public static final StreamCodec<FriendlyByteBuf, DemoPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.text()),
            buf -> new DemoPayload(buf.readUtf()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
