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
import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.AdapterRegistry;

import java.nio.file.Files;
import java.nio.file.Path;

/** Offline check: a Fabric jar with META-INF/jars/* must yield nested mods too. */
public final class JiJTest {

    public static void main(String[] args) throws Exception {
        Path game = Path.of("run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar");
        Path gameDir = Path.of("run-test");
        AdapterContext context = new AdapterContext(game, gameDir, gameDir.resolve(".puzzle"), "1.21.1");

        Path mods = Files.createTempDirectory("puzzle-jij");
        Files.copy(Path.of(args[0]), mods.resolve("outer.jar"));

        AdapterRegistry.Outcome outcome = new AdapterRegistry().discover(mods, context);
        outcome.mods().forEach(mod -> System.out.println("mod: " + mod.id() + " | "
                + mod.platform().id() + " | " + mod.jar().getFileName()));
        outcome.notes().forEach(note -> System.out.println("note: " + note));

        boolean outer = outcome.mods().stream().anyMatch(mod -> mod.id().equals("appleskin"));
        boolean nested = outcome.mods().stream().anyMatch(mod -> mod.id().contains("cloth"));
        System.out.println(outer && nested ? "JIJ CHECK PASSED" : "JIJ CHECK FAILED");
        if (!(outer && nested)) {
            System.exit(1);
        }
    }
}
