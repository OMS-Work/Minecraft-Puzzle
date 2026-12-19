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
        if (!handled) {
            try {
                handled = net.minecraftforge.network.ForgePayloadBridge.handle(payload);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] forge payload handler failed: " + payload.type().id() + ": " + failure);
            }
        }
        return handled;
    }
}
