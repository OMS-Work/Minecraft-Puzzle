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
