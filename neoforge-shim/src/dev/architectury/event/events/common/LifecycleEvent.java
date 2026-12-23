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
import net.minecraft.world.level.Level;

/** Architectury API 13.0.8 dev.architectury.event.events.common.LifecycleEvent (common lifecycle event surface, field names and listener interfaces verified against architectury-13.0.8-neoforge.jar with javap). */
public interface LifecycleEvent {

    Event<ServerState> SERVER_BEFORE_START = EventFactory.createLoop(ServerState.class);

    Event<ServerState> SERVER_STARTING = EventFactory.createLoop(ServerState.class);

    Event<ServerState> SERVER_STARTED = EventFactory.createLoop(ServerState.class);

    Event<ServerState> SERVER_STOPPING = EventFactory.createLoop(ServerState.class);

    Event<ServerState> SERVER_STOPPED = EventFactory.createLoop(ServerState.class);

    Event<ServerLevelState> SERVER_LEVEL_LOAD = EventFactory.createLoop(ServerLevelState.class);

    Event<ServerLevelState> SERVER_LEVEL_UNLOAD = EventFactory.createLoop(ServerLevelState.class);

    Event<ServerLevelState> SERVER_LEVEL_SAVE = EventFactory.createLoop(ServerLevelState.class);

    Event<Runnable> SETUP = EventFactory.createLoop(Runnable.class);

    /** A state transition carrying the affected instance. */
    interface InstanceState<T> {
        void stateChanged(T instance);
    }

    /** A level event carrying the affected level. */
    interface LevelState<T extends Level> {
        void act(T level);
    }

    interface ServerState extends InstanceState<MinecraftServer> {
    }

    interface ServerLevelState extends LevelState<ServerLevel> {
    }
}
