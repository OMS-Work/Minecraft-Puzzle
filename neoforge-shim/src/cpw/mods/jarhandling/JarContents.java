/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.jarhandling;

import java.io.Closeable;
import java.nio.file.Path;

/** Minimal JarContents used by tooling that opens a jar file through SecureJar. */
public interface JarContents extends Closeable {

    Path getPrimaryPath();

    @Override
    default void close() {
    }

    static JarContents of(Path path) {
        return new JarContents() {
            @Override
            public Path getPrimaryPath() {
                return path;
            }
        };
    }
}
