/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
