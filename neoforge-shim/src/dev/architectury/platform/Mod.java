/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.architectury.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Architectury's mod handle. */
public interface Mod {

    String getModId();

    String getVersion();

    String getName();

    String getDescription();

    List<String> getAuthors();

    Path getFilePath();

    Map<String, String> getMetadata();
}
