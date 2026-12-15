/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.autopuzzle;

/** Entry point for the chat hook; lives here because the client loader owns the AUTO Puzzle agent. */
public final class AutoPuzzleBridge {

    private AutoPuzzleBridge() {
    }

    /** Returns true when the message was a {@code %} instruction and must not reach the server. */
    public static boolean intercept(String message) {
        return AutoPuzzle.intercept(message);
    }
}
