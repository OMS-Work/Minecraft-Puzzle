/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.util.thread;

/**
 * Which logical side the current thread is effectively running on. Mods compare the result with
 * {@code LogicalSide.CLIENT}/{@code SERVER}, so the return type is NeoForge's enum, not ours.
 */
public final class EffectiveSide {

    private EffectiveSide() {
    }

    public static net.neoforged.fml.LogicalSide get() {
        return isClient() ? net.neoforged.fml.LogicalSide.CLIENT : net.neoforged.fml.LogicalSide.SERVER;
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }
}
