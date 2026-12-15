/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

/**
 * Hook point expected by mods that mixin into {@code net.minecraft.server.Main.main} looking for a
 * Fabric-launcher style {@code startServer(File, Object)} call. Puzzle launches the server directly,
 * so a compatibility pass makes the call site exist.
 */
public final class ServerMainBridge {

    private ServerMainBridge() {
    }

    public static void startServer(java.io.File file, Object server) {
        // Intentionally empty: only the call site matters.
    }
}
