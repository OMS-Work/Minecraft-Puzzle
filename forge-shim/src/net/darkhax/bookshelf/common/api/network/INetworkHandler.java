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
package net.darkhax.bookshelf.common.api.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Puzzle fallback for the Bookshelf {@code INetworkHandler} service surface.
 */
public interface INetworkHandler {

    <T extends CustomPacketPayload> void register(IPacket<T> packet);

    <T extends CustomPacketPayload> void sendToServer(T payload);

    <T extends CustomPacketPayload> void sendToPlayer(ServerPlayer player, T payload);

    default boolean canSendPacket(ServerPlayer player, CustomPacketPayload payload) {
        return true;
    }

    default boolean canSendPacket(ServerPlayer player, IPacket<?> packet) {
        return true;
    }

    boolean canSendPacket(ServerPlayer player, ResourceLocation channelId);
}
