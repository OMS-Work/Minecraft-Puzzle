/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.loading.moddiscovery;

import java.nio.file.Path;
import java.util.Optional;

/** NeoForge mod metadata view backed by Puzzle's discovered descriptor. */
public final class ModInfo implements net.neoforged.neoforgespi.language.IModInfo {

    private final String modId;
    private final String version;
    private final Path jar;

    public ModInfo(String modId) {
        this(modId, "1.0.0", null);
    }

    public ModInfo(String modId, String version, Path jar) {
        this.modId = modId;
        this.version = version == null ? "1.0.0" : version;
        this.jar = jar;
    }

    public String getModId() {
        return modId;
    }

    public String getNamespace() {
        return modId;
    }

    public String getVersionString() {
        return version;
    }

    public String getDisplayName() {
        return modId;
    }

    public String getDescription() {
        return "";
    }

    public Path getJar() {
        return jar;
    }

    public ModFileInfo getOwningFile() {
        return new ModFileInfo(this);
    }

    public Optional<Object> getConfigElement(String... path) {
        return Optional.empty();
    }

    public org.apache.maven.artifact.versioning.ArtifactVersion getVersion() {
        return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(version);
    }
}
