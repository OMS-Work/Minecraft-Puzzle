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
