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
