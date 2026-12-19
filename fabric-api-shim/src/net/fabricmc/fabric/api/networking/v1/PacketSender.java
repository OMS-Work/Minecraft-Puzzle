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
