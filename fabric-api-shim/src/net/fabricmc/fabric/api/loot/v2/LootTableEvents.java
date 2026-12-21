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
package net.fabricmc.fabric.api.loot.v2;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootTable;

/** Loot table loading callbacks accepted by Architectury; dispatch is not wired yet. */
public final class LootTableEvents {

    public interface Replace {
        LootTable replaceLootTable(ResourceKey<LootTable> key, LootTable original, LootTableSource source);
    }

    public interface Modify {
        void modifyLootTable(ResourceKey<LootTable> key, LootTable.Builder builder, LootTableSource source);
    }

    public interface Loaded {
        void onLootTablesLoaded(ResourceManager resourceManager, Registry<LootTable> lootTables);
    }

    public static final Event<Replace> REPLACE = EventFactory.createArrayBacked(Replace.class, listeners ->
            (key, original, source) -> {
                LootTable table = original;
                for (Replace listener : listeners) {
                    table = listener.replaceLootTable(key, table, source);
                }
                return table;
            });

    public static final Event<Modify> MODIFY = EventFactory.createArrayBacked(Modify.class, listeners ->
            (key, builder, source) -> {
                for (Modify listener : listeners) {
                    listener.modifyLootTable(key, builder, source);
                }
            });

    public static final Event<Loaded> ALL_LOADED = EventFactory.createArrayBacked(Loaded.class, listeners ->
            (resourceManager, registries) -> {
                for (Loaded listener : listeners) {
                    listener.onLootTablesLoaded(resourceManager, registries);
                }
            });

    private LootTableEvents() {
    }
}