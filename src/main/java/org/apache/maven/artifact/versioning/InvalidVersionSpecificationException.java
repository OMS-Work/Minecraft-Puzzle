/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package org.apache.maven.artifact.versioning;

/** Version specification parse failure. */
public class InvalidVersionSpecificationException extends Exception {

    public InvalidVersionSpecificationException(String message) {
        super(message);
    }
}
