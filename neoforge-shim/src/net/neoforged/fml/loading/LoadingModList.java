/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.loading;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.fml.loading.moddiscovery.ModInfo;

/** Minimal NeoForge loading mod list used by mixin plugins and mod metadata probes. */
public final class LoadingModList {
    public static final LoadingModList INSTANCE = new LoadingModList();

    private LoadingModList() {
    }

    public static LoadingModList get() {
        return INSTANCE;
    }

    public boolean hasErrors() {
        return false;
    }

    public List<ModInfo> getMods() {
        List<ModInfo> out = new ArrayList<>();
        for (String id : FMLLoader.modIds()) {
            String path = FMLLoader.modPath(id);
            Path jar = null;
            if (path != null && !path.isEmpty()) {
                try {
                    jar = Path.of(path);
                } catch (Throwable ignored) {
                    jar = null;
                }
            }
            out.add(new ModInfo(id, "1.0.0", jar));
        }
        return out;
    }

    public List<ModFileInfo> getModFiles() {
        List<ModFileInfo> out = new ArrayList<>();
        for (ModInfo info : getMods()) {
            out.add(new ModFileInfo(info));
        }
        return out;
    }

    public List<Object> getModLoadingIssues() {
        return List.of();
    }

    public ModFileInfo getModFileById(String id) {
        for (ModInfo info : getMods()) {
            if (info.getModId().equals(id)) {
                return new ModFileInfo(info);
            }
        }
        System.out.println("[Puzzle] loading mod list lookup miss: getModFileById(" + id + "), known="
                + FMLLoader.modIds().size());
        return null;
    }
}
