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
package net.minecraftforge.common;

import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.IEventBus;

/** Forge's shared game event bus. */
public class MinecraftForge {

    public static final IEventBus EVENT_BUS = new EventBus();

    /** Factories registered through {@code registerConfigScreen}; kept for reflection by config UIs. */
    private static final java.util.List<Object> CONFIG_SCREENS =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void initialize() {
    }

    /**
     * Forge mods call this from their constructor to plug a config screen factory into the mod
     * list. Puzzle has no Forge config screen host yet, so the factory is only recorded.
     * Signatures use wildcards so this common class never links client-only types on a server.
     */
    public static void registerConfigScreen(java.util.function.Function<?, ?> factory) {
        if (factory != null) {
            CONFIG_SCREENS.add(factory);
        }
    }

    public static void registerConfigScreen(java.util.function.BiFunction<?, ?, ?> factory) {
        if (factory != null) {
            CONFIG_SCREENS.add(factory);
        }
    }

    public static int configScreenCount() {
        return CONFIG_SCREENS.size();
    }
}
