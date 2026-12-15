/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

/** Thrown when a mod entrypoint cannot be constructed or invoked. */
public class EntrypointException extends RuntimeException {

    public EntrypointException(String message) {
        super(message);
    }

    public EntrypointException(String message, Throwable cause) {
        super(message, cause);
    }

    public EntrypointException(Throwable cause) {
        super(cause);
    }
}
