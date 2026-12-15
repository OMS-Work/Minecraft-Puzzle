/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;

/** Fired when a player wakes up. */
public class PlayerWakeUpEvent extends PlayerEvent {

    public PlayerWakeUpEvent(Player player) {
        super(player);
    }

    public boolean updateLevel() {
        return false;
    }

    public boolean shouldSetSpawn() {
        return false;
    }
}
