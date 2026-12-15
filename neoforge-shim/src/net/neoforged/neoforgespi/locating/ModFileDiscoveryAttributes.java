/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.locating;

/** Minimal discovery attributes: parent mod file for jar-in-jar children. */
public final class ModFileDiscoveryAttributes {

    public static final ModFileDiscoveryAttributes DEFAULT = new ModFileDiscoveryAttributes(null);

    private final IModFile parent;

    private ModFileDiscoveryAttributes(IModFile parent) {
        this.parent = parent;
    }

    public static ModFileDiscoveryAttributes withParent(IModFile parent) {
        return new ModFileDiscoveryAttributes(parent);
    }

    public IModFile parent() {
        return parent;
    }
}
