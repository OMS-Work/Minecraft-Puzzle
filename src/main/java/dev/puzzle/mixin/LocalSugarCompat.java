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
package dev.puzzle.mixin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** MixinExtras {@code @Local(name = ...)} expects local variable names from the development mappings, but release jars do not agree on them: the vanilla jar only carries synthetic names such as {@code… */
final class LocalSugarCompat {

    private static final String LOCAL_DESC = "Lcom/llamalad7/mixinextras/sugar/Local;";

    private LocalSugarCompat() {
    }

    static byte[] stripLocalNames(byte[] bytes) {
        if (bytes == null || !new String(bytes, StandardCharsets.ISO_8859_1).contains("mixinextras/sugar/Local")) {
            return bytes;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean vanilla = targetsVanilla(node);
            boolean changed = false;
            for (MethodNode method : node.methods) {
                changed |= strip(method.invisibleParameterAnnotations, vanilla);
                changed |= strip(method.visibleParameterAnnotations, vanilla);
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable ignored) {
            return bytes;
        }
    }

    private static boolean targetsVanilla(ClassNode node) {
        return hasVanillaTarget(node.visibleAnnotations) || hasVanillaTarget(node.invisibleAnnotations);
    }

    private static boolean hasVanillaTarget(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc == null || !annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")
                    || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                Object key = annotation.values.get(i);
                if (!"value".equals(key) && !"targets".equals(key)) {
                    continue;
                }
                Object value = annotation.values.get(i + 1);
                if (value instanceof List<?> list) {
                    for (Object item : list) {
                        if (isVanillaTarget(item)) {
                            return true;
                        }
                    }
                } else if (isVanillaTarget(value)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isVanillaTarget(Object value) {
        String name = null;
        if (value instanceof Type type) {
            name = type.getInternalName();
        } else if (value instanceof String text) {
            name = text.replace('.', '/');
        }
        return name != null && (name.startsWith("net/minecraft/") || name.startsWith("com/mojang/"));
    }

    private static boolean strip(List<AnnotationNode>[] annotations, boolean vanilla) {
        if (annotations == null) {
            return false;
        }
        boolean changed = false;
        for (List<AnnotationNode> list : annotations) {
            if (list == null) {
                continue;
            }
            for (AnnotationNode annotation : list) {
                if (annotation.desc == null || !annotation.desc.equals(LOCAL_DESC) || annotation.values == null) {
                    continue;
                }
                List<Object> kept = new ArrayList<>();
                boolean stripped = false;
                for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                    Object key = annotation.values.get(i);
                    Object value = annotation.values.get(i + 1);
                    if ("name".equals(key) && (vanilla || isGeneratedName(value))) {
                        stripped = true;
                        continue;
                    }
                    kept.add(key);
                    kept.add(value);
                }
                if (stripped) {
                    annotation.values = kept;
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** True for the {@code arg0}/{@code arg1} parameter names javac emits without debug info. */
    private static boolean isGeneratedName(Object value) {
        if (value instanceof String name) {
            return name.matches("arg\\d+");
        }
        if (value instanceof List<?> names) {
            for (Object name : names) {
                if (!(name instanceof String text) || !text.matches("arg\\d+")) {
                    return false;
                }
            }
            return !names.isEmpty();
        }
        return false;
    }
}
