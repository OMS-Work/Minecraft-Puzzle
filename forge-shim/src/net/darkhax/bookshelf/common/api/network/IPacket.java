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
