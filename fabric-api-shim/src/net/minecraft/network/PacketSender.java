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
package net.minecraft.network;

/** Legacy (1.20.1) packet sender surface. Removed in 1.21.1; kept as a stub so cross-version mods that still reference {@code net.minecraft.network.PacketSender} in their handler signatures can link. */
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
