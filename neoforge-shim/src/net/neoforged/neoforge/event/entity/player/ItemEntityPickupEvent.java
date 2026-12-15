/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
