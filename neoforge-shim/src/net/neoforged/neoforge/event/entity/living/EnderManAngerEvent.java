/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

/** Fired when an enderman decides whether to get angry at a player. */
public class EnderManAngerEvent extends Event {

    private final EnderMan entity;
    private final Player player;

    public EnderManAngerEvent(EnderMan entity, Player player) {
        this.entity = entity;
        this.player = player;
    }

    public EnderMan getEntity() {
        return entity;
    }

    public Player getPlayer() {
        return player;
    }
}
