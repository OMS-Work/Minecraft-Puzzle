/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.level;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;
import net.neoforged.bus.api.Event;

/** Lets mods add custom spawners to a server level. */
public class ModifyCustomSpawnersEvent extends Event {

    private final ServerLevel serverLevel;
    private final List<CustomSpawner> customSpawners;

    public ModifyCustomSpawnersEvent(ServerLevel serverLevel, List<CustomSpawner> customSpawners) {
        this.serverLevel = serverLevel;
        this.customSpawners = customSpawners;
    }

    public ServerLevel getLevel() {
        return serverLevel;
    }

    public List<CustomSpawner> getCustomSpawners() {
        return customSpawners;
    }

    public void addCustomSpawner(CustomSpawner spawner) {
        customSpawners.add(spawner);
    }
}
