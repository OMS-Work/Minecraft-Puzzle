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
        try {
            net.minecraftforge.network.ForgePayloadBridge.handleServer(payload, player);
        } catch (Throwable ignored) {
        }
    }
}
