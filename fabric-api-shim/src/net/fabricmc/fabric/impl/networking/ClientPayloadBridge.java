/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.networking;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Called from the patched client packet listener to dispatch custom payloads. */
public final class ClientPayloadBridge {

    private ClientPayloadBridge() {
    }

    public static boolean handle(CustomPacketPayload payload) {
        if (payload == null) {
            return false;
        }
        boolean handled = false;
        try {
            handled = PayloadChannel.handle(payload);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] fabric payload handler failed: " + payload.type().id() + ": " + failure);
        }
        if (!handled) {
            try {
                handled = net.neoforged.neoforge.network.registration.NeoForgePayloads.handle(payload);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] neoforge payload handler failed: " + payload.type().id() + ": " + failure);
            }
        }
        return handled;
    }
}
