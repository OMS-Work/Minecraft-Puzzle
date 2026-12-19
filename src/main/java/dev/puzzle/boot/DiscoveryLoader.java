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
                    descriptor.depends()));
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
