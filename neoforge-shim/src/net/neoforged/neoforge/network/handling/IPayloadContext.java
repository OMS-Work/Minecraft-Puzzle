/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network.handling;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** Payload handling context for NeoForge networking mods. */
public interface IPayloadContext {

    Player player();

    java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable task);

    void reply(CustomPacketPayload payload);

    void disconnect(Component reason);
}
