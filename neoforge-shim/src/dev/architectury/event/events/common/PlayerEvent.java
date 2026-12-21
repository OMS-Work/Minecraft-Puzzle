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
package dev.architectury.event.events.common;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/** Architectury API 13.0.8 dev.architectury.event.events.common.PlayerEvent: the join/quit slice of the player event surface. */
public interface PlayerEvent {

    Event<PlayerJoin> PLAYER_JOIN = EventFactory.createLoop();

    Event<PlayerQuit> PLAYER_QUIT = EventFactory.createLoop();

    interface PlayerJoin {
        void join(ServerPlayer player);
    }

    interface PlayerQuit {
        void quit(ServerPlayer player);
    }
}
