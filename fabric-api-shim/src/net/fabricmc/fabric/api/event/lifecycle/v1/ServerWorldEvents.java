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
package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Server world load/unload events. */
public final class ServerWorldEvents {

    public interface Load {
        void onWorldLoad(MinecraftServer server, ServerLevel world);
    }

    public interface Unload {
        void onWorldUnload(MinecraftServer server, ServerLevel world);
    }

    public static final Event<Load> LOAD = EventFactory.createArrayBacked(Load.class,
            listeners -> (server, world) -> {
                for (Load listener : listeners) {
                    listener.onWorldLoad(server, world);
                }
            });

    public static final Event<Unload> UNLOAD = EventFactory.createArrayBacked(Unload.class,
            listeners -> (server, world) -> {
                for (Unload listener : listeners) {
                    listener.onWorldUnload(server, world);
                }
            });

    private ServerWorldEvents() {
    }
}
