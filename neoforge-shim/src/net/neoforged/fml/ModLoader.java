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
package net.neoforged.fml;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModList;

/** NeoForge loader entry points that mods call directly. Only the event overload is common. */
public final class ModLoader {

    private ModLoader() {
    }

    public static void postEventWrapContainerInModOrder(net.neoforged.bus.api.Event event) {
        net.neoforged.bus.api.IEventBus bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        if (bus != null) {
            bus.post(event);
        }
    }

    /** Posts an event to every mod's event bus (NeoForge posts to the loader-wide bus). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    /** True when a mod failed to load; used by NeoForge mods to suppress their own rendering. */
    public static boolean hasErrors() {
        return Boolean.getBoolean("puzzle.modloader.errors");
    }

    public static boolean isLoaded() {
        return true;
    }

    public static <T extends Event> void postEvent(T event) {
        for (ModContainer container : ModList.get().getMods()) {
            try {
                ((net.neoforged.bus.api.IEventBus) container.getEventBus()).post(event);
            } catch (Throwable ignored) {
            }
        }
    }
}
