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
package dev.puzzle.platform.forge.family;

import dev.puzzle.platform.forge.family.bridge.AccessChangeTable;
import dev.puzzle.platform.forge.family.bridge.AccessChangeTransformer;
import dev.puzzle.platform.forge.family.bridge.AccessTransformerBridge;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** opt-in 的家族运行时装配入口（P4 阶段 B）。 */
public final class FamilyRuntime {

    /** System property: opt-in the family ACCESS-stage transformer. */
    public static final String ACCESS_PROPERTY = "puzzle.platform.family.access";
    /** System property: extra AT files (platform path separator delimited). */
    public static final String AT_FILE_PROPERTY = "puzzle.platform.family.at.file";
    /** Classpath resource holding the bundled Forge-family access transformer. */
    public static final String BUNDLED_AT_RESOURCE = "/dev/puzzle/aw/neoforge.accesstransformer.cfg";

    private FamilyRuntime() {
    }

    /** Whether the family ACCESS-stage transformer is opted in for this JVM. */
    public static boolean accessTransformersEnabled() {
        return Boolean.getBoolean(ACCESS_PROPERTY);
    }

    /** Lines of the bundled AT resource (empty when the resource is missing). */
    public static List<String> bundledAtLines() {
        try (InputStream in = FamilyRuntime.class.getResourceAsStream(BUNDLED_AT_RESOURCE)) {
            if (in == null) {
                return List.of();
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (Throwable failure) {
            return List.of();
        }
    }

    /** Lines of the bundled AT plus every file named by #AT_FILE_PROPERTY. */
    public static List<String> atLines() {
        List<String> lines = new ArrayList<>(bundledAtLines());
        String extra = System.getProperty(AT_FILE_PROPERTY, "");
        if (extra.isBlank()) {
            return lines;
        }
        for (String part : extra.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                lines.addAll(Files.readAllLines(Path.of(trimmed), StandardCharsets.UTF_8));
            } catch (Throwable failure) {
                System.out.println("[Puzzle] family AT file ignored (" + trimmed + "): " + failure);
            }
        }
        return lines;
    }

    /** Access-change table built from the bundled AT resource only. */
    public static AccessChangeTable bundledAtTable() {
        return AccessChangeTable.fromAtLines(bundledAtLines());
    }

    /** Build the ACCESS-stage transformer from the bundled AT resource plus any configured extra AT files. */
    public static AccessChangeTransformer accessTransformer() {
        AccessTransformerBridge.ParseResult parsed = AccessTransformerBridge.parse(atLines());
        for (String diagnostic : parsed.diagnostics()) {
            System.out.println("[Puzzle] family AT " + diagnostic);
        }
        AccessChangeTable table = parsed.toChangeTable();
        System.out.println("[Puzzle] platform-forge-family access transformer: "
                + parsed.entries().size() + " AT entries, " + table.size() + " classes, "
                + table.entryCount() + " effective rules");
        return new AccessChangeTransformer(table);
    }
}