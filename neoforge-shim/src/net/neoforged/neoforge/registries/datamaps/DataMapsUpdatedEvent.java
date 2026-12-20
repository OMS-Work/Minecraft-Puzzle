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
package net.neoforged.neoforge.registries.datamaps;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;

/** Fired after the server's data maps were (re)loaded. */
public class DataMapsUpdatedEvent extends Event {

    private final ServerLevel level;
    private final RegistryAccess registryAccess;
    private final Cause cause;

    public DataMapsUpdatedEvent(ServerLevel level, RegistryAccess registryAccess, Cause cause) {
        this.level = level;
        this.registryAccess = registryAccess;
        this.cause = cause;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public RegistryAccess getRegistryAccess() {
        return registryAccess;
    }

    public Cause getCause() {
        return cause;
    }

    public enum Cause {
        SERVER_DATA_LOAD,
        RELOAD
    }
}
