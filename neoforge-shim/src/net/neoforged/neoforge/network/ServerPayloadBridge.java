/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
