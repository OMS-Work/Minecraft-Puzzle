/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.internal;

import java.util.function.BiConsumer;

/** Lets mods append lines to the window title / main menu branding. */
public final class BrandingControl {

    private BrandingControl() {
    }

    public static void forEachLine(boolean showAbove, boolean showBelow, BiConsumer<Integer, String> consumer) {
    }

    public static void forEachAboveCopyrightLine(BiConsumer<Integer, String> consumer) {
    }
}
