/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
