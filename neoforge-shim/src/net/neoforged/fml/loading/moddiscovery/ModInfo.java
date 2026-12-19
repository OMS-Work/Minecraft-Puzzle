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
