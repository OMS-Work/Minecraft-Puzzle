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
