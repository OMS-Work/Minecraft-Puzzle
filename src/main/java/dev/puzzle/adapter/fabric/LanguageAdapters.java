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
package dev.puzzle.adapter.fabric;

import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.ModContainer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Global registry of Fabric language adapters declared by {@code fabric.mod.json}. */
public final class LanguageAdapters {

    private static final Map<String, String> DEFINITIONS = new ConcurrentHashMap<>();

    private LanguageAdapters() {
    }

    public static void register(Map<String, String> adapters) {
        if (adapters == null || adapters.isEmpty()) {
            return;
        }
        adapters.forEach((id, className) -> {
            if (id != null && !id.isBlank() && className != null && !className.isBlank()) {
                DEFINITIONS.putIfAbsent(id, className);
            }
        });
    }

    public static Object create(String adapter, ModContainer container, String value, ClassLoader loader)
            throws Exception {
        if (adapter == null || adapter.isBlank() || "default".equals(adapter)) {
            return dev.puzzle.api.Entrypoints.instantiate(value, loader);
        }
        String className = DEFINITIONS.get(adapter);
        if (className == null) {
            throw new IllegalStateException("unknown language adapter '" + adapter + "'");
        }
        Class<?> type = Class.forName(className, true, loader);
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object implementation = constructor.newInstance();
        if (implementation instanceof LanguageAdapter languageAdapter) {
            return languageAdapter.create(container, value, loader);
        }
        throw new IllegalStateException("language adapter '" + adapter + "' (" + className
                + ") does not implement net.fabricmc.loader.api.LanguageAdapter");
    }
}