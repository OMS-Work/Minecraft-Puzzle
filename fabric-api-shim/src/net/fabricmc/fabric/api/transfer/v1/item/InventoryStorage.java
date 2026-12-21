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

import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;

/** Inventory-backed item storage. */
public interface InventoryStorage extends SlottedStorage<ItemVariant> {

    static InventoryStorage of(Container inventory, Direction side) {
        return new InventoryStorage() {
            @Override
            public List<? extends SingleSlotStorage<ItemVariant>> getSlots() {
                return Collections.emptyList();
            }

            @Override
            public long insert(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
                return 0L;
            }

            @Override
            public long extract(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
                return 0L;
            }

            @Override
            public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<ItemVariant>> iterator() {
                return getSlots().stream().map(view -> (net.fabricmc.fabric.api.transfer.v1.storage.StorageView<ItemVariant>) view).iterator();
            }
        };
    }

    @Override
    List<? extends SingleSlotStorage<ItemVariant>> getSlots();
}
