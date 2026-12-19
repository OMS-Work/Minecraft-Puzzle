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
package net.neoforged.neoforge.network.handling;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Payload handling context for the server side of a NeoForge payload handler. */
public final class ServerPayloadContext implements IPayloadContext {

    private final ServerPlayer player;

    public ServerPayloadContext(ServerPlayer player) {
        this.player = player;
    }

    @Override
    public Player player() {
        return player;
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
