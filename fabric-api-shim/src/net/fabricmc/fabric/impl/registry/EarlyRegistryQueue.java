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
package net.fabricmc.fabric.impl.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Fabric mods call {@code Registry.register(...)} during their initialiser, before vanilla has bootstrapped its registries (which makes the call throw). */
public final class EarlyRegistryQueue {

    private static final List<Entry> PENDING = new ArrayList<>();
    private static final Field BOOTSTRAPPED = bootstrappedField();
    private static boolean flushed;

    private EarlyRegistryQueue() {
    }

    private record Entry(Registry<?> registry, ResourceLocation id, Object value) {
    }

    private static Field bootstrappedField() {
        try {
            Field field = Class.forName("net.minecraft.server.Bootstrap").getDeclaredField("isBootstrapped");
            field.setAccessible(true);
            return field;
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isBootstrapped() {
        synchronized (EarlyRegistryQueue.class) {
            if (flushed) {
                return true;
            }
            if (BOOTSTRAPPED == null) {
                return true;
            }
            try {
                return BOOTSTRAPPED.getBoolean(null);
            } catch (Throwable t) {
                return true;
            }
        }
    }

    public static synchronized void queue(Registry<?> registry, ResourceLocation id, Object value) {
        PENDING.add(new Entry(registry, id, value));
        System.out.println("[Puzzle] queued early registry entry " + id);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void flushAll() {
        if (flushed) {
            return;
        }
        flushed = true;
        for (Entry entry : PENDING) {
            try {
                Registry.register((Registry) entry.registry(), entry.id(), entry.value());
                System.out.println("[Puzzle] registered (early queue) " + entry.id());
            } catch (Throwable t) {
                System.out.println("[Puzzle] early registry entry failed for " + entry.id() + ": " + t);
            }
        }
        PENDING.clear();
    }
}
