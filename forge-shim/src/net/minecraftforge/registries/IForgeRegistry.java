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
package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** API-compatible subset of Forge's {@code IForgeRegistry}, backed by a vanilla registry. */
public interface IForgeRegistry<V> extends Iterable<V> {

    ResourceKey<Registry<V>> getRegistryKey();

    ResourceLocation getRegistryName();

    void register(String key, V value);

    void register(ResourceLocation key, V value);

    boolean containsKey(ResourceLocation key);

    boolean containsValue(V value);

    V getValue(ResourceLocation key);

    default V getValue(ResourceKey<V> key) {
        return getValue(key.location());
    }

    ResourceLocation getKey(V value);

    Set<ResourceLocation> getKeys();

    Collection<V> getValues();

    Set<Map.Entry<ResourceKey<V>, V>> getEntries();

    @Override
    default Iterator<V> iterator() {
        return getValues().iterator();
    }
}
