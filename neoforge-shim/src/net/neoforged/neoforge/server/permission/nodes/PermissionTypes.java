/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.server.permission.nodes;

/** Built-in permission types. */
public final class PermissionTypes {

    public static final PermissionType<Boolean> BOOLEAN =
            new PermissionType<>("boolean");

    private PermissionTypes() {
    }
}
