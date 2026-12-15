/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
