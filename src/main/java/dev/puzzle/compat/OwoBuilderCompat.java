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
package dev.puzzle.compat;

import java.io.InputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** owo-lib's mixin adds the {@code OwoComponentTypeBuilder} interface (with default {@code endec(...)} methods) to {@code DataComponentType.Builder}. */
public final class OwoBuilderCompat {

    private static final String TARGET = "net.minecraft.core.component.DataComponentType$Builder";
    private static final String OWO_EXT = "io/wispforest/owo/serialization/OwoComponentTypeBuilder";
    private static final String OWO_CLASS = "io/wispforest/owo/serialization/OwoComponentTypeBuilder.class";

    private OwoBuilderCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        boolean present;
        try (InputStream in = loader.getResourceAsStream(OWO_CLASS)) {
            present = in != null;
        } catch (Throwable ignored) {
            present = false;
        }
        if (!present) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces != null && node.interfaces.contains(OWO_EXT)) {
            return bytes;
        }
        node.interfaces.add(OWO_EXT);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: owo DataComponentType.Builder extension grafted");
        return writer.toByteArray();
    }
}
