/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
