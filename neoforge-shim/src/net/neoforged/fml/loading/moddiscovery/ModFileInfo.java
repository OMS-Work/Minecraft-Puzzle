/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
        // KotlinForForge resolves the module from the game layer with ModuleLayer#findModule and
        // throws when it is absent; mods are not real JPMS modules here, so expose a boot-layer name.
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
