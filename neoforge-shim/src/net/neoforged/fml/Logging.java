/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml;

import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

/** NeoForge logging markers. */
public final class Logging {

    public static final Marker LOADING = MarkerManager.getMarker("LOADING");
    public static final Marker COREMOD = MarkerManager.getMarker("COREMOD");
    public static final Marker MIXIN = MarkerManager.getMarker("MIXIN");
    public static final Marker NETWORK = MarkerManager.getMarker("NETWORK");
    public static final Marker EVENTBUS = MarkerManager.getMarker("EVENTBUS");

    private Logging() {
    }
}
