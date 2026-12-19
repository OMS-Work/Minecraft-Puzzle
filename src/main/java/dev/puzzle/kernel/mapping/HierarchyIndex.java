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

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Inheritance-aware class hierarchy index built from ASM {@link ClassNode}s.
 *
 * <p>Members are resolved along the superclass chain and all ancestor interfaces. Bridge and
 * synthetic members are filtered: a concrete non-bridge declaration wins; a bridge/synthetic is
 * only returned as a last-resort fallback. The index is read-only after registration and safe for
 * concurrent reads.</p>
 */
public final class HierarchyIndex {

    /** A member located inside its declaring class. */
    public record LocatedMethod(ClassNode declaringClass, MethodNode method) {
    }

    /** A field located inside its declaring class. */
    public record LocatedField(ClassNode declaringClass, FieldNode field) {
    }

    private final Map<String, ClassNode> classes = new ConcurrentHashMap<>();

    /** Registers one class node; later registrations replace earlier ones for the same name. */
    public void add(ClassNode node) {
        if (node != null && node.name != null) {
            classes.put(node.name, node);
        }
    }

    public boolean contains(String internalName) {
        return classes.containsKey(internalName);
    }

    public ClassNode get(String internalName) {
        return classes.get(internalName);
    }

    /**
     * Ancestor internal names for {@code internalName}, breadth-first across superclasses and
     * interfaces, de-duplicated. Does not include the class itself.
     */
    public List<String> ancestors(String internalName) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        ClassNode node = classes.get(internalName);
        if (node == null) {
            return out;
        }
        if (node.superName != null) {
            queue.add(node.superName);
        }
        if (node.interfaces != null) {
            queue.addAll(node.interfaces);
        }
        while (!queue.isEmpty()) {
            String name = queue.poll();
            if (!seen.add(name)) {
                continue;
            }
            out.add(name);
            ClassNode next = classes.get(name);
            if (next == null) {
                continue;
            }
            if (next.superName != null) {
                queue.add(next.superName);
            }
            if (next.interfaces != null) {
                queue.addAll(next.interfaces);
            }
        }
        return out;
    }

    /**
     * Resolves a method against the declaring class first, then ancestors. Prefers a non-bridge,
     * non-synthetic declaration; keeps a bridge/synthetic as the fallback.
     */
    public LocatedMethod findMethod(String owner, String name, String desc) {
        List<String> chain = new ArrayList<>();
        chain.add(owner);
        chain.addAll(ancestors(owner));
        LocatedMethod fallback = null;
        for (String internal : chain) {
            ClassNode node = classes.get(internal);
            if (node == null || node.methods == null) {
                continue;
            }
            for (MethodNode method : node.methods) {
                if (!method.name.equals(name) || !method.desc.equals(desc)) {
                    continue;
                }
                if (isBridgeOrSynthetic(method.access)) {
                    if (fallback == null) {
                        fallback = new LocatedMethod(node, method);
                    }
                    continue;
                }
                return new LocatedMethod(node, method);
            }
        }
        return fallback;
    }

    /** Resolves a field against the declaring class first, then ancestors. */
    public LocatedField findField(String owner, String name, String desc) {
        List<String> chain = new ArrayList<>();
        chain.add(owner);
        chain.addAll(ancestors(owner));
        LocatedField fallback = null;
        for (String internal : chain) {
            ClassNode node = classes.get(internal);
            if (node == null || node.fields == null) {
                continue;
            }
            for (FieldNode field : node.fields) {
                if (!field.name.equals(name)) {
                    continue;
                }
                if (isBridgeOrSynthetic(field.access)) {
                    if (fallback == null) {
                        fallback = new LocatedField(node, field);
                    }
                    continue;
                }
                return new LocatedField(node, field);
            }
        }
        return fallback;
    }

    /** All method names declared directly on the given class (no ancestor walk). */
    public Set<String> declaredMethodNames(String internalName) {
        ClassNode node = classes.get(internalName);
        Set<String> out = new HashSet<>();
        if (node == null || node.methods == null) {
            return out;
        }
        for (MethodNode method : node.methods) {
            out.add(method.name);
        }
        return out;
    }

    /** Bridge or synthetic member access flag check. */
    public static boolean isBridgeOrSynthetic(int access) {
        return (access & (Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC)) != 0;
    }
}
