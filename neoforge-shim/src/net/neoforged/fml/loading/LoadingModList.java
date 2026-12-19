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
