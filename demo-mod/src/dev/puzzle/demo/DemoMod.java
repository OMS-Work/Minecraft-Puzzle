/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.demo;

import dev.puzzle.api.GameStartingEvent;
import dev.puzzle.api.Loader;
import dev.puzzle.api.ModInitializer;
import dev.puzzle.api.Puzzle;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public final class DemoMod implements ModInitializer {

    @Override
    public void onInitialize() {
        Loader loader = Puzzle.getLoader();
        loader.log("hello from the demo mod (Puzzle " + loader.version() + ")");
        try {
            Path marker = loader.gameDir().resolve("puzzle-demo.txt");
            Files.writeString(marker, "demo mod initialised at " + Instant.now() + "\n");
            loader.log("wrote " + marker.getFileName());
        } catch (Exception e) {
            loader.log("could not write marker: " + e);
        }
        loader.events().register(GameStartingEvent.class,
                event -> loader.log("game is starting: " + event.mainClass() + " [" + event.target() + "]"));
    }
}
