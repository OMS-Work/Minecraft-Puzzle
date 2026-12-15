/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;

/** Fired when a player's permission (operator) level changes. */
public class PermissionsChangedEvent extends PlayerEvent {

    private final int oldLevel;
    private final int newLevel;

    public PermissionsChangedEvent(Player player, int oldLevel, int newLevel) {
        super(player);
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
    }

    public PermissionsChangedEvent(Player player) {
        this(player, 0, 0);
    }

    public int getOldPermissionLevel() {
        return oldLevel;
    }

    public int getNewPermissionLevel() {
        return newLevel;
    }
}
