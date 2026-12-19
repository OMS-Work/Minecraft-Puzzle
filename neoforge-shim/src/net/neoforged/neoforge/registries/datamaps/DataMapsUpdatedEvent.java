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
