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
package dev.puzzle.boot;

import dev.puzzle.api.EventBus;
import dev.puzzle.api.Loader;
import dev.puzzle.api.ModInfo;
import dev.puzzle.boot.plan.LaunchPlan;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Read-only view of the discovered mods, published before mixin plugins run. */
public final class DiscoveryLoader implements Loader {

    private final Path gameDir;
    private final List<ModInfo> mods;
    private final EventBus events = new EventBus();

    public DiscoveryLoader(LaunchPlan plan) {
        this.gameDir = plan.context().gameDir();
        List<ModInfo> list = new ArrayList<>();
        for (var descriptor : plan.mods()) {
            list.add(new ModInfo(descriptor.id(), descriptor.version(), descriptor.name(),
                    descriptor.platform().name(), descriptor.jar(), descriptor.entrypoints(),
                    descriptor.depends(), descriptor.entrypointAdapters()));
        }
        this.mods = List.copyOf(list);
    }

    @Override
    public String version() {
        return "0.1.0";
    }

    @Override
    public Path gameDir() {
        return gameDir;
    }

    @Override
    public List<ModInfo> mods() {
        return mods;
    }

    @Override
    public boolean isModLoaded(String id) {
        for (ModInfo mod : mods) {
            if (mod.id().equals(id)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public EventBus events() {
        return events;
    }

    @Override
    public ClassLoader gameClassLoader() {
        return DiscoveryLoader.class.getClassLoader();
    }

    @Override
    public void log(String message) {
        System.out.println("[Puzzle] " + message);
    }
}
