/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
