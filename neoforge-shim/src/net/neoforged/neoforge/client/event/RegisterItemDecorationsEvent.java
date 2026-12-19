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
package net.neoforged.neoforge.client.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.IItemDecorator;

/** Fired on the client mod bus to register item decoration renderers. */
public class RegisterItemDecorationsEvent extends Event implements IModBusEvent {

    private static final Map<ItemLike, List<Registration>> REGISTRATIONS = new LinkedHashMap<>();

    public void register(ItemLike item, IItemDecorator decorator) {
        register(item, BuiltInRegistries.ITEM.getKey(item.asItem()), decorator);
    }

    public void register(ItemLike item, ResourceLocation id, IItemDecorator decorator) {
        REGISTRATIONS.computeIfAbsent(item, k -> new ArrayList<>()).add(new Registration(id, decorator));
    }

    public static Map<ItemLike, List<Registration>> getRegistrations() {
        return Collections.unmodifiableMap(REGISTRATIONS);
    }

    public static void clear() {
        REGISTRATIONS.clear();
    }

    public record Registration(ResourceLocation id, IItemDecorator decorator) {
    }
}
