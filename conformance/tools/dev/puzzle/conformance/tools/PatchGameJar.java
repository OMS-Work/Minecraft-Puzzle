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
package dev.puzzle.conformance.tools;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.patch.PatchRules;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.BufferedOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * Offline game-jar patcher for the conformance harness.
 *
 * <p>Applies the {@link PatchRules} transformer set (the five 1.21.1 Forge patch rules) to the
 * matching vanilla classes in the plain mojmap game jar and writes a patched copy under
 * {@code conformance/build/}. The patched jar is a compile-time classpath input for the Tier A
 * probes; it is not committed and does not replace the loader's runtime transform pipeline.</p>
 *
 * <p>Usage: {@code PatchGameJar <src-game.jar> <dst-patched.jar>}.</p>
 */
public final class PatchGameJar {

    private PatchGameJar() {
    }

    private static int methodCount(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int count = 0;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                count++;
            }
        }
        return count;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: PatchGameJar <src-game.jar> <dst-patched.jar>");
            System.exit(2);
        }
        Path src = Path.of(args[0]);
        Path dst = Path.of(args[1]);
        List<ClassTransformer> transformers = PatchRules.transformers();

        List<String> patchedClasses = new ArrayList<>();
        Map<String, Integer> addedMethods = new LinkedHashMap<>();

        Files.createDirectories(dst.toAbsolutePath().getParent());
        try (JarFile in = new JarFile(src.toFile());
             JarOutputStream out = new JarOutputStream(new BufferedOutputStream(Files.newOutputStream(dst)))) {
            Enumeration<JarEntry> entries = in.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                byte[] bytes = in.getInputStream(entry).readAllBytes();
                if (entry.getName().endsWith(".class")) {
                    String dotted = entry.getName().replace('/', '.');
                    String name = dotted.substring(0, dotted.length() - ".class".length());
                    int methodsBefore = methodCount(bytes);
                    boolean touched = false;
                    for (ClassTransformer transformer : transformers) {
                        if (transformer.appliesTo(name)) {
                            bytes = transformer.transform(name, bytes);
                            touched = true;
                        }
                    }
                    if (touched) {
                        patchedClasses.add(name);
                        addedMethods.put(name, methodCount(bytes) - methodsBefore);
                    }
                }
                JarEntry copy = new JarEntry(entry.getName());
                copy.setTime(entry.getTime());
                out.putNextEntry(copy);
                out.write(bytes);
                out.closeEntry();
            }
        }

        System.out.println("[patch-jar] source=" + src);
        System.out.println("[patch-jar] dest=" + dst);
        System.out.println("[patch-jar] patchedClasses=" + patchedClasses.size());
        for (String cls : patchedClasses) {
            System.out.println("[patch-jar]   " + cls + " methods=" + addedMethods.get(cls));
        }
        if (patchedClasses.isEmpty()) {
            System.err.println("[patch-jar] WARNING: no target class was patched; check PatchRules coverage.");
        }
    }
}
