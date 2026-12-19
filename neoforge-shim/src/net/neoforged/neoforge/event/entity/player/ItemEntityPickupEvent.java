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

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** Fired when a player is about to pick up an item entity. */
public class ItemEntityPickupEvent extends PlayerEvent {

    public ItemEntityPickupEvent(Player player) {
        super(player);
    }

    public static class Pre extends ItemEntityPickupEvent {
        private final ItemEntity itemEntity;

        public Pre(Player player, ItemEntity itemEntity) {
            super(player);
            this.itemEntity = itemEntity;
        }

        public Player getPlayer() { return getEntity(); }
        public ItemEntity getItemEntity() { return itemEntity; }
    }
}
