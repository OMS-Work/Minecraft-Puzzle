/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

/** Runs mod client entrypoints during {@code Minecraft.<init>}, before entity renderers are built. */
public final class ClientInit {
    private static volatile Runnable hook;
    private static volatile boolean ran;

    private ClientInit() {
    }

    public static void setHook(Runnable value) {
        hook = value;
    }

    public static void run() {
        if (ran) {
            return;
        }
        ran = true;
        Runnable value = hook;
        if (value == null) {
            return;
        }
        try {
            value.run();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client init failed: " + failure);
        }
    }
}
