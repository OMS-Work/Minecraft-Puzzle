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
