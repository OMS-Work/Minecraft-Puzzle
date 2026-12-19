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
package dev.puzzle.kernel.mapping;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipFile;

/**
 * Indexes game class methods so bare inject selectors can be resolved to an overload.
 *
 * <p>Ported from the Fabric adapter's {@code FabricMixinSupport}. The index is a global, lazily
 * populated cache; registration is best-effort and an unreadable jar only leaves the corresponding
 * methods unresolved.</p>
 */
public final class GameClassIndex {

    private static final ConcurrentHashMap<String, List<String[]>> GAME_METHODS =
            new ConcurrentHashMap<>();
    private static volatile boolean loaded;

    private GameClassIndex() {
    }

    /** Indexes every class in the game jar; repeated calls are ignored once loaded. */
    public static void index(Path gameJar) {
        if (loaded || gameJar == null) {
            return;
        }
        synchronized (GameClassIndex.class) {
            if (loaded) {
                return;
            }
            loaded = true;
            try (ZipFile zip = new ZipFile(gameJar.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    if (!entry.getName().endsWith(".class")) {
                        continue;
                    }
                    byte[] bytes;
                    try (var in = zip.getInputStream(entry)) {
                        bytes = in.readAllBytes();
                    }
                    ClassNode node = new ClassNode();
                    new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
                    if (node.methods.isEmpty()) {
                        continue;
                    }
                    List<String[]> methods = new ArrayList<>();
                    for (MethodNode method : node.methods) {
                        methods.add(new String[]{method.name, method.desc});
                    }
                    GAME_METHODS.put(node.name, methods);
                }
            } catch (Throwable ignored) {
                // best effort: synthesis is optional
            }
        }
    }

    /** Methods indexed for the given internal class name; {@code null} when unknown. */
    public static List<String[]> methodsOf(String internalName) {
        return GAME_METHODS.get(internalName);
    }

    /** Clears the global index. Intended for self-test isolation and loader re-boots. */
    public static void reset() {
        synchronized (GameClassIndex.class) {
            GAME_METHODS.clear();
            loaded = false;
        }
    }
}
