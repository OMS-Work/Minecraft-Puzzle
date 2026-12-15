/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.server.permission;

/** Server permission API. */
public final class PermissionAPI {

    private PermissionAPI() {
    }

    public static boolean hasPermission(Object player, Object node) {
        return true;
    }
}
