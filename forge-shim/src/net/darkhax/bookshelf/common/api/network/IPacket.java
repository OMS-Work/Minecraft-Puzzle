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

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

/**
 * Puzzle fallback for the Bookshelf {@code IPacket} payload abstraction.
 */
public interface IPacket<T extends CustomPacketPayload> {

    CustomPacketPayload.Type<T> type();

    StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();

    Destination destination();

    void handle(ServerPlayer player, boolean fromServer, T packet);

    default void toPlayer(ServerPlayer player, T packet) {
        // Puzzle loopback: packet dispatch is provided by the network kernel; the
        // mod-level helper is a no-op fallback on the dedicated server path.
    }

    default void toAllPlayers(ServerLevel level, T packet) {
    }

    default void toAllPlayers(MinecraftServer server, T packet) {
    }

    default void toAllPlayers(PlayerList players, T packet) {
    }

    default void toServer(T packet) {
    }
}
