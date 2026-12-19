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
package net.neoforged.fml.loading.moddiscovery;

import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.neoforged.neoforgespi.language.IModFileInfo;

/** Mod-file metadata view: exposes the owning ModFile (with jar path) to mods. */
public final class ModFileInfo implements IModFileInfo {

    private final ModInfo mod;
    private final ModFile file;

    public ModFileInfo(ModInfo mod) {
        this.mod = mod;
        this.file = new ModFile(mod == null ? "" : mod.getModId(), mod == null ? null : mod.getJar());
    }

    public List<ModInfo> getMods() {
        return mod == null ? List.of() : List.of(mod);
    }

    public String getModId() {
        return mod == null ? "" : mod.getModId();
    }

    @Override
    public ModFile getFile() {
        return file;
    }

    @Override
    public String getModFile() {
        return file.getFileName();
    }

    @Override
    public String moduleName() {
        // KotlinForForge resolves the module from the game layer with ModuleLayer#findModule and throws when it is absent; mods are not real JPMS modules here, so expose a boot-layer name.
        return "java.base";
    }

    @Override
    public String versionString() {
        return mod == null ? "0.0.0" : mod.getVersionString();
    }

    public URL getIssueURL() {
        return null;
    }

    public Optional<Object> getConfigElement(String... path) {
        return Optional.empty();
    }

    public Map<String, Object> getFileProperties() {
        return Map.of();
    }
}
