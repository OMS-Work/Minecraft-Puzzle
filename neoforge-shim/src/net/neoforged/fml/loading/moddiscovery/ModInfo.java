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
