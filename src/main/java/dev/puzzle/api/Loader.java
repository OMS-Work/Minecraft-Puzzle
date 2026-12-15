/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.api;

import java.nio.file.Path;
import java.util.List;

public interface Loader {

    String version();

    Path gameDir();

    List<ModInfo> mods();

    boolean isModLoaded(String id);

    EventBus events();

    ClassLoader gameClassLoader();

    void log(String message);
}
