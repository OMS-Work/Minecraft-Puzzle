/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.data.loading;

/** Datagen is not run by Puzzle; mods use this flag to skip client-only data providers. */
public final class DatagenModLoader {

    private DatagenModLoader() {
    }

    public static boolean isRunning() {
        return false;
    }

    public static boolean isRunningDataGen() {
        return false;
    }
}
