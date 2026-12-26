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
package net.neoforged.neoforge.network.handling;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/** Payload handling context for the server side of a NeoForge payload handler. */
public final class ServerPayloadContext implements IPayloadContext {

    private final ServerPlayer player;

    public ServerPayloadContext(ServerPlayer player) {
        this.player = player;
    }

    @Override
    public ICommonPacketListener listener() {
        return (ICommonPacketListener) player.connection;
    }

    @Override
    public Player player() {
        return player;
    }

    @Override
    public PacketFlow flow() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable task) {
        if (player.getServer() != null) {
            return java.util.concurrent.CompletableFuture.runAsync(task, player.getServer());
        }
        task.run();
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }

    @Override
    public void reply(CustomPacketPayload payload) {
        if (player.connection != null) {
            player.connection.send(new ClientboundCustomPayloadPacket(payload));
        }
    }

    @Override
    public void disconnect(Component reason) {
        if (player.connection != null) {
            player.connection.disconnect(reason);
        }
    }
}
