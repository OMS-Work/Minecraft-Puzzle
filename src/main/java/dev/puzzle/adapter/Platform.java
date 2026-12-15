/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

/** The ecosystem a mod was written for. */
public enum Platform {
    PUZZLE("puzzle", "Puzzle"),
    FABRIC("fabric", "Fabric"),
    NEOFORGE("neoforge", "NeoForge"),
    FORGE("forge", "Forge");

    private final String id;
    private final String display;

    Platform(String id, String display) {
        this.id = id;
        this.display = display;
    }

    public String id() {
        return id;
    }

    public String display() {
        return display;
    }
}
