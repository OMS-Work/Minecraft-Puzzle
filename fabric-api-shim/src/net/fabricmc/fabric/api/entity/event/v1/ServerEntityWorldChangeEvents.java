/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Fabric API entity world change events (shim).
 *
 * <p>Signatures mirror Fabric API: the entity callback receives both the original entity (removed
 * from the origin world) and the copy created in the destination world.</p>
 */
public final class ServerEntityWorldChangeEvents {

    public interface AfterPlayerChange {
        void afterChangeWorld(ServerPlayer player, ServerLevel origin, ServerLevel destination);
    }

    public interface AfterEntityChange {
        void afterChangeWorld(Entity originalEntity, Entity newEntity, ServerLevel origin, ServerLevel destination);
    }

    public static final Event<AfterPlayerChange> AFTER_PLAYER_CHANGE_WORLD =
            EventFactory.createArrayBacked(AfterPlayerChange.class, callbacks -> (player, origin, destination) -> {
                for (AfterPlayerChange callback : callbacks) {
                    callback.afterChangeWorld(player, origin, destination);
                }
            });

    public static final Event<AfterEntityChange> AFTER_ENTITY_CHANGE_WORLD =
            EventFactory.createArrayBacked(AfterEntityChange.class,
                    callbacks -> (original, newEntity, origin, destination) -> {
                        for (AfterEntityChange callback : callbacks) {
                            callback.afterChangeWorld(original, newEntity, origin, destination);
                        }
                    });

    private ServerEntityWorldChangeEvents() {
    }
}