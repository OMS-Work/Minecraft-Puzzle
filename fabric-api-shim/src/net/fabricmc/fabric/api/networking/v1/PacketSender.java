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
