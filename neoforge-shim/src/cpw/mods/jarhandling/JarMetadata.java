/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.jarhandling;

import java.util.jar.Manifest;

/** Minimal metadata view for SecureJar.from(JarContents, JarMetadata). */
public interface JarMetadata {

    String name();

    default Manifest manifest() {
        return new Manifest();
    }
}
