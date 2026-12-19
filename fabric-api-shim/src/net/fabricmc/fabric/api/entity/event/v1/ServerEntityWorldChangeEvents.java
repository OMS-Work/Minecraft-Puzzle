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
package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Fabric API entity world change events (shim). */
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
