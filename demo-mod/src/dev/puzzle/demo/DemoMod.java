/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
