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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** ClassWriter that resolves the real class hierarchy through the game class loader. */
public final class FrameSafeWriter extends ClassWriter {

    private static final Map<String, ClassNode> CACHE = new ConcurrentHashMap<>();
    private final ClassLoader loader;

    public FrameSafeWriter(byte[] bytes, ClassLoader loader) {
        super(new ClassReader(bytes), COMPUTE_FRAMES);
        this.loader = loader;
    }

    @Override
    protected String getCommonSuperClass(String type1, String type2) {
        if (type1.equals(type2)) {
            return type1;
        }
        if (isAssignable(type1, type2)) {
            return type1;
        }
        if (isAssignable(type2, type1)) {
            return type2;
        }
        String current = type1;
        for (int depth = 0; depth < 64 && current != null; depth++) {
            current = superName(current);
            if (current == null) {
                return "java/lang/Object";
            }
            if (isAssignable(current, type2)) {
                return current;
            }
        }
        return "java/lang/Object";
    }

    private boolean isAssignable(String target, String value) {
        String current = value;
        for (int depth = 0; depth < 64 && current != null; depth++) {
            if (current.equals(target)) {
                return true;
            }
            ClassNode node = read(current);
            if (node == null) {
                return false;
            }
            if (node.interfaces != null && node.interfaces.contains(target)) {
                return true;
            }
            current = node.superName;
        }
        return false;
    }

    private String superName(String type) {
        ClassNode node = read(type);
        return node == null ? null : node.superName;
    }

    private ClassNode read(String type) {
        ClassNode cached = CACHE.get(type);
        if (cached != null) {
            return cached;
        }
        try (InputStream stream = loader.getResourceAsStream(type + ".class")) {
            if (stream == null) {
                return null;
            }
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            CACHE.put(type, node);
            return node;
        } catch (Exception exception) {
            return null;
        }
    }
}
