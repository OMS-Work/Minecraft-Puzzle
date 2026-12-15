/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.jarhandling;

import java.lang.module.ModuleDescriptor;
import java.net.URI;
import java.nio.file.Path;
import java.security.CodeSigner;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;

/** Minimal SecureJar API used by mods inspecting their own mod file. */
public interface SecureJar {

    interface ModuleDataProvider {
        Manifest getManifest();

        ModuleDescriptor descriptor();

        String name();

        Optional<Path> findFile(String path);

        Optional<byte[]> open(String path);

        URI uri();

        CodeSigner[] verifyAndGetSigners(String name, byte[] bytes);
    }

    static SecureJar from(JarContents contents) {
        return new cpw.mods.jarhandling.impl.Jar(contents == null ? null : contents.getPrimaryPath());
    }

    static SecureJar from(JarContents contents, JarMetadata metadata) {
        return from(contents);
    }

    static SecureJar from(Path... paths) {
        return new cpw.mods.jarhandling.impl.Jar(paths == null || paths.length == 0 ? null : paths[0]);
    }

    Path getPrimaryPath();

    Path getRootPath();

    Path getPath(String first, String... more);

    String name();

    ModuleDataProvider moduleDataProvider();

    default List<String> getPackages() {
        return List.of();
    }
}
