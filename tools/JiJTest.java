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
