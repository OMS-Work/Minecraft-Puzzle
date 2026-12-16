/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Entry points called by Puzzle's bytecode bridge once an entity changed dimensions. */
public final class FabricEntityWorldChangeHooks {

    private FabricEntityWorldChangeHooks() {
    }

    public static void afterPlayerChange(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.invoker()
                .afterChangeWorld(player, origin, destination);
    }

    public static void afterEntityChange(Entity original, Entity newEntity, ServerLevel origin, ServerLevel destination) {
        ServerEntityWorldChangeEvents.AFTER_ENTITY_CHANGE_WORLD.invoker()
                .afterChangeWorld(original, newEntity, origin, destination);
    }
}