/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
