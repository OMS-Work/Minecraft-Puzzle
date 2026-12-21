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
package net.fabricmc.fabric.api.transfer.v1.item;

import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;

/** Player inventory storage facade. */
public interface PlayerInventoryStorage extends InventoryStorage {

    static PlayerInventoryStorage of(Player player) {
        return new SimplePlayerInventoryStorage(player);
    }

    static PlayerInventoryStorage of(Inventory inventory) {
        return new SimplePlayerInventoryStorage(inventory.player);
    }

    static SingleSlotStorage<ItemVariant> getCursorStorage(net.minecraft.world.inventory.AbstractContainerMenu menu) {
        return null;
    }

    @Override
    long insert(ItemVariant resource, long maxAmount, TransactionContext transaction);

    default void offerOrDrop(ItemVariant variant, long amount, TransactionContext transaction) {
        offer(variant, amount, transaction);
    }

    long offer(ItemVariant resource, long amount, TransactionContext transaction);

    default void drop(ItemVariant resource, long amount, boolean throwRandomly, TransactionContext transaction) {
    }

    default void drop(ItemVariant resource, long amount, boolean throwRandomly, boolean retainOwnership,
                      TransactionContext transaction) {
    }

    SingleSlotStorage<ItemVariant> getHandSlot(InteractionHand hand);

    final class SimplePlayerInventoryStorage implements PlayerInventoryStorage {
        private final Player player;

        SimplePlayerInventoryStorage(Player player) {
            this.player = player;
        }

        @Override
        public java.util.List<? extends SingleSlotStorage<ItemVariant>> getSlots() {
            return java.util.Collections.emptyList();
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long offer(ItemVariant resource, long amount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public SingleSlotStorage<ItemVariant> getHandSlot(InteractionHand hand) {
            return null;
        }

        @Override
        public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<ItemVariant>> iterator() {
            return java.util.Collections.emptyIterator();
        }
    }
}
