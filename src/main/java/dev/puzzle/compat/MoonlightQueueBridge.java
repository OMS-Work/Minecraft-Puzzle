/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Method;

/** Invokes Moonlight's entry initialiser, skipping entries whose datapack holder is unbound. */
public final class MoonlightQueueBridge {

    private MoonlightQueueBridge() {
    }

    public static void initialize(Object holder, boolean flag) {
        try {
            for (Method method : holder.getClass().getDeclaredMethods()) {
                if ("puzzle$original$initialize".equals(method.getName())
                        && method.getParameterCount() == 1) {
                    method.setAccessible(true);
                    method.invoke(holder, flag);
                    return;
                }
            }
        } catch (Throwable failure) {
            Throwable cause = failure.getCause() == null ? failure : failure.getCause();
            if (!(cause instanceof IllegalStateException)) {
                System.out.println("[Puzzle] moonlight entry skipped: " + cause);
            }
        }
    }
}
