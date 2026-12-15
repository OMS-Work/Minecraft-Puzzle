/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
