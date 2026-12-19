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
