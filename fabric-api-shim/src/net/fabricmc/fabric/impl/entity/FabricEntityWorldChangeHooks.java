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
