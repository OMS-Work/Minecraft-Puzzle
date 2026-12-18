/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.server;

import net.minecraft.server.MinecraftServer;

/** Server lifecycle access. */
public class ServerLifecycleHooks {

    private static volatile MinecraftServer currentServer;

    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }

    public static void handleServerStarted(MinecraftServer server) {
        currentServer = server;
    }

    public static void handleServerStopping(MinecraftServer server) {
        // keep currentServer until stopped, matching NeoForge semantics
    }

    public static void handleServerStopped(MinecraftServer server) {
        currentServer = null;
    }
}
