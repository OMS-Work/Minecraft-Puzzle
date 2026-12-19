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
