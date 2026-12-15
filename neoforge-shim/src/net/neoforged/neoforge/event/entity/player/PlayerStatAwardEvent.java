/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.resources.ResourceLocation;

/** NeoForge: fired when a statistic is awarded to a player. */
public class PlayerStatAwardEvent extends PlayerEvent {

    private final ResourceLocation stat;

    public PlayerStatAwardEvent(net.minecraft.world.entity.player.Player player, ResourceLocation stat) {
        super(player);
        this.stat = stat;
    }

    public ResourceLocation getStat() {
        return stat;
    }

    public net.minecraft.world.entity.player.Player getPlayer() {
        return super.getEntity();
    }
}
