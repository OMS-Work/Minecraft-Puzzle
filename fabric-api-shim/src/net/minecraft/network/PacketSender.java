/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraft.network;

/**
 * Legacy (1.20.1) packet sender surface. Removed in 1.21.1; kept as a stub so cross-version mods
 * that still reference {@code net.minecraft.network.PacketSender} in their handler signatures can
 * link. Puzzle passes {@code null} where a live sender is not available.
 */
public interface PacketSender {
    default void sendPacket(net.minecraft.network.protocol.Packet<?> packet) {
    }

    default void sendPacket(net.minecraft.network.protocol.Packet<?> packet,
                            net.minecraft.network.PacketSendListener listener) {
    }

    default void sendPacketAndFlush(net.minecraft.network.protocol.Packet<?> packet) {
    }

    default void sendPacketAndFlush(net.minecraft.network.protocol.Packet<?> packet,
                                    net.minecraft.network.PacketSendListener listener) {
    }
}
