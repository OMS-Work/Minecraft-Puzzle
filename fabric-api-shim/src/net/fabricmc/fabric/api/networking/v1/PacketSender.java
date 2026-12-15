/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface PacketSender {

    Packet<?> createPacket(CustomPacketPayload payload);

    default void sendPacket(CustomPacketPayload payload) {
    }

    default void sendPacket(CustomPacketPayload payload,
                            net.minecraft.network.PacketSendListener listener) {
        sendPacket(payload);
    }

    default void sendPacket(Packet<?> packet) {
    }

    default void sendPacket(Packet<?> packet, Object listener) {
    }

    default void disconnect(Component reason) {
    }
}
