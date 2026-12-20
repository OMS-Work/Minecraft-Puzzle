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
