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

import cpw.mods.jarhandling.SecureJar;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;
import net.neoforged.neoforgespi.language.ModFileScanData;

/** Minimal ModFile backed by the jar path recorded for a discovered mod. */
public final class ModFile implements IModFile {

    private final Path path;
    private final String modId;
    private volatile SecureJar secureJar;

    public ModFile(String modId, Path path) {
        this.modId = modId;
        this.path = path;
    }

    public ModFile(String modId) {
        this(modId, null);
    }

    public String getModId() {
        return modId;
    }

    public Path getFilePath() {
        return path;
    }

    public String getFileName() {
        return path == null ? "" : path.getFileName().toString();
    }

    public SecureJar getSecureJar() {
        if (secureJar == null) {
            secureJar = new cpw.mods.jarhandling.impl.Jar(path);
        }
        return secureJar;
    }

    public List<String> getMixinConfigs() {
        return List.of();
    }

    public List<String> getCoreMods() {
        return List.of();
    }

    public ModFileDiscoveryAttributes getDiscoveryAttributes() {
        return ModFileDiscoveryAttributes.DEFAULT;
    }

    public Optional<Path> findFile(String... path) {
        if (this.path == null || path == null || path.length == 0) {
            return Optional.empty();
        }
        try {
            SecureJar jar = getSecureJar();
            Path root = jar.getRootPath();
            Path candidate = root.resolve(String.join("/", path));
            return Files.exists(candidate) ? Optional.of(candidate) : Optional.empty();
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    @Override
    public Path findResource(String... path) {
        return findFile(path).orElseGet(() -> {
            if (this.path == null) {
                return Path.of("").toAbsolutePath().resolve(String.join("/", path));
            }
            return this.path.toAbsolutePath().getParent().resolve(String.join("/", path));
        });
    }

    @Override
    public ModFileScanData getScanResult() {
        return new ModFileScanData();
    }
}
