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
