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

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;

/** Fired when a player is about to pick up an item entity. */
public class ItemEntityPickupEvent extends PlayerEvent {

    public ItemEntityPickupEvent(Player player) {
        super(player);
    }

    public static class Pre extends ItemEntityPickupEvent {
        private final ItemEntity itemEntity;
        private TriState canPickup = TriState.DEFAULT;

        public Pre(Player player, ItemEntity itemEntity) {
            super(player);
            this.itemEntity = itemEntity;
        }

        public Player getPlayer() { return getEntity(); }
        public ItemEntity getItemEntity() { return itemEntity; }
        public void setCanPickup(TriState canPickup) { this.canPickup = canPickup; }
        public TriState canPickup() { return canPickup; }
    }

    public static class Post extends ItemEntityPickupEvent {
        private final ItemEntity itemEntity;
        private final ItemStack originalStack;

        public Post(Player player, ItemEntity itemEntity, ItemStack originalStack) {
            super(player);
            this.itemEntity = itemEntity;
            this.originalStack = originalStack;
        }

        public Player getPlayer() { return getEntity(); }
        public ItemEntity getItemEntity() { return itemEntity; }
        public ItemStack getOriginalStack() { return originalStack; }
        public ItemStack getCurrentStack() { return itemEntity.getItem(); }
    }
}
