/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired when a {@link LootTable} is loaded from JSON during server resource load/reload.
 *
 * <p>Shape only in this lane: the 1.21.1 loot-table load path runs through the generic data-map
 * registry, and no clean per-table injection point is patched here. Cancelling the event would make
 * the table empty; {@link #setTable(LootTable)} would replace it before it registers.</p>
 */
@Cancelable
public class LootTableLoadEvent extends Event {

    private final ResourceLocation name;
    private LootTable table;

    public LootTableLoadEvent(ResourceLocation name, LootTable table) {
        this.name = name;
        this.table = table;
    }

    public ResourceLocation getName() {
        return name;
    }

    public LootTable getTable() {
        return table;
    }

    public void setTable(LootTable table) {
        this.table = table;
    }
}
