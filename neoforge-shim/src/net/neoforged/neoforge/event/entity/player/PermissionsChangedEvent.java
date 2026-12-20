/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
