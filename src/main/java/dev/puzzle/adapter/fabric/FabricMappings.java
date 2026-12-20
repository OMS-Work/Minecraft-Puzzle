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
package dev.puzzle.adapter.fabric;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.kernel.mapping.TinyMappingComposer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Composes Fabric's intermediary mappings with Mojang's proguard mappings and emits a single
 * tiny v2 file ({@code intermediary -> named}).
 *
 * <p>Thin adapter delegator: the parsing and composition logic lives in
 * {@link TinyMappingComposer} (kernel). This class only holds loader glue — bundled-resource
 * extraction, cache checks and proguard file discovery.</p>
 */
public final class FabricMappings {

    private FabricMappings() {
    }

    public static Path ensure(AdapterContext context) throws IOException {
        Path dir = context.mappingsDir();
        Files.createDirectories(dir);
        Path target = dir.resolve("fabric-" + context.minecraftVersion() + "-intermediary-named.tiny");
        Path intermediary = dir.resolve("intermediary-" + context.minecraftVersion() + "-v2.tiny");
        Path mojang = context.mojangMappings();

        if (!Files.isRegularFile(mojang)) {
            throw new IOException("Mojang mappings not found at " + mojang
                    + " - start the game once with the vanilla launcher so Puzzle can cache them");
        }
        extractBundled(intermediary, context.minecraftVersion());

        if (Files.isRegularFile(target) && Files.size(target) > Files.size(intermediary) / 2) {
            return target;
        }
        long start = System.currentTimeMillis();
        List<Path> proguards = new ArrayList<>();
        proguards.add(mojang);
        Path serverMappings = mojang.resolveSibling("server-" + context.minecraftVersion() + ".txt");
        if (Files.isRegularFile(serverMappings)) {
            proguards.add(serverMappings);
        }
        TinyMappingComposer.compose(intermediary, proguards, target);
        System.out.println("[Puzzle] composed Fabric mappings in " + (System.currentTimeMillis() - start)
                + " ms -> " + target.getFileName());
        return target;
    }

    private static void extractBundled(Path target, String version) throws IOException {
        if (Files.isRegularFile(target) && Files.size(target) > 1024) {
            return;
        }
        try (InputStream in = FabricMappings.class.getResourceAsStream(
                "/assets/puzzle/intermediary-" + version + "-v2.tiny")) {
            if (in == null) {
                throw new IOException("bundled intermediary mappings missing for " + version);
            }
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
