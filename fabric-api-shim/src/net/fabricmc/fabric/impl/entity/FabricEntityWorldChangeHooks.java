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
