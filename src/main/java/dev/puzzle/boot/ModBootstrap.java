/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot;

/**
 * Mod initialisation is deferred into vanilla's registry bootstrap window: registries are populated
 * but not frozen yet, which is exactly where Fabric/NeoForge expect registry calls to happen.
 */
public final class ModBootstrap {

    private static Runnable task;
    private static boolean done;
    private static boolean ran;

    private ModBootstrap() {
    }

    public static void schedule(Runnable runnable) {
        task = runnable;
    }

    public static synchronized boolean hasRun() {
        return ran;
    }

    public static synchronized void runIfPending() {
        if (done || task == null) {
            return;
        }
        done = true;
        ran = true;
        try {
            task.run();
        } catch (Throwable t) {
            System.out.println("[Puzzle] mod initialisation failed: " + t);
            t.printStackTrace(System.out);
        }
    }

    public static boolean scheduled() {
        return task != null;
    }

    public static boolean ran() {
        return ran;
    }
}
