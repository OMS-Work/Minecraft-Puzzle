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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Architectury API 13.0.8 dev.architectury.event.events.common.TickEvent (field names and nested listener interfaces verified against architectury-13.0.8-neoforge.jar with javap). */
public interface TickEvent<T> {

    Event<Server> SERVER_PRE = EventFactory.createLoop(Server.class);

    Event<Server> SERVER_POST = EventFactory.createLoop(Server.class);

    Event<ServerLevelTick> SERVER_LEVEL_PRE = EventFactory.createLoop(ServerLevelTick.class);

    Event<ServerLevelTick> SERVER_LEVEL_POST = EventFactory.createLoop(ServerLevelTick.class);

    Event<Player> PLAYER_PRE = EventFactory.createLoop(Player.class);

    Event<Player> PLAYER_POST = EventFactory.createLoop(Player.class);

    void tick(T instance);

    interface Server extends TickEvent<MinecraftServer> {
    }

    interface Player extends TickEvent<net.minecraft.world.entity.player.Player> {
    }

    interface LevelTick<T> extends TickEvent<T> {
    }

    interface ServerLevelTick extends LevelTick<ServerLevel> {
    }
}
