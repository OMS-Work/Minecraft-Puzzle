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

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/** Payload handling context for NeoForge networking mods. */
public interface IPayloadContext {

    ICommonPacketListener listener();

    default Connection connection() {
        ICommonPacketListener listener = listener();
        return listener == null ? null : listener.getConnection();
    }

    default ConnectionProtocol protocol() {
        ICommonPacketListener listener = listener();
        return listener == null ? null : listener.protocol();
    }

    Player player();

    PacketFlow flow();

    java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable task);

    default <T> java.util.concurrent.CompletableFuture<T> enqueueWork(java.util.function.Supplier<T> task) {
        java.util.concurrent.CompletableFuture<T> future = new java.util.concurrent.CompletableFuture<>();
        enqueueWork(() -> {
            try {
                future.complete(task.get());
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        });
        return future;
    }

    void reply(CustomPacketPayload payload);

    default void handle(CustomPacketPayload payload) {
        reply(payload);
    }

    void disconnect(Component reason);

    default void finishCurrentTask(ConfigurationTask.Type type) {
    }

    default ChannelHandlerContext channelHandlerContext() {
        return null;
    }
}
