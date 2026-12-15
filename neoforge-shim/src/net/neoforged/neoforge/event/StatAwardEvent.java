/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.event.entity.player.PlayerStatAwardEvent;

/** Backwards-compatible alias used by some mods. */
public class StatAwardEvent extends PlayerStatAwardEvent {

    public StatAwardEvent(net.minecraft.world.entity.player.Player player, ResourceLocation stat) {
        super(player, stat);
    }
}
