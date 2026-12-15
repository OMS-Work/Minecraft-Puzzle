/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Called from the patched server packet listener to dispatch client-to-server payloads. */
public final class ServerPayloadBridge {

    private ServerPayloadBridge() {
    }

    public static void handle(CustomPacketPayload payload, ServerPlayer player) {
        if (payload == null) {
            return;
        }
        try {
            if (net.fabricmc.fabric.impl.networking.PayloadChannel.handleServer(payload, player)) {
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            net.neoforged.neoforge.network.registration.NeoForgePayloads.handleServer(payload, player);
        } catch (Throwable ignored) {
        }
    }
}
