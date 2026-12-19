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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Mods add parts to vanilla model classes at runtime (NeoForge patches some of their model builders); a missing part name otherwise aborts rendering. */
public final class ModelPartCompat {

    private static final String TARGET = "net.minecraft.client.model.geom.ModelPart";
    private static final String DEFINITION = "net.minecraft.client.model.geom.builders.PartDefinition";
    private static final String SELF = "dev/puzzle/compat/ModelPartCompat";

    private ModelPartCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return TARGET.equals(dotted) || DEFINITION.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        boolean definition = DEFINITION.equals(dotted);
        if (!definition && !TARGET.equals(dotted)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"getChild".equals(method.name) || !method.desc.startsWith("(Ljava/lang/String;)")) {
                continue;
            }
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SELF,
                    definition ? "ensureDefinitionChild" : "ensureChild",
                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
            method.instructions.insert(hook);
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    @SuppressWarnings("unchecked")
    public static void ensureDefinitionChild(Object parent, Object name) {
        try {
            java.lang.reflect.Field field = parent.getClass().getDeclaredField("children");
            field.setAccessible(true);
            java.util.Map<String, Object> children = (java.util.Map<String, Object>) field.get(parent);
            if (children.containsKey(name)) {
                return;
            }
            ClassLoader loader = parent.getClass().getClassLoader();
            Class<?> definition = Class.forName(
                    "net.minecraft.client.model.geom.builders.PartDefinition", true, loader);
            Class<?> pose = Class.forName("net.minecraft.client.model.geom.PartPose", true, loader);
            Object zero = pose.getField("ZERO").get(null);
            java.lang.reflect.Constructor<?> ctor =
                    definition.getDeclaredConstructor(java.util.List.class, pose);
            ctor.setAccessible(true);
            children.put((String) name, ctor.newInstance(java.util.List.of(), zero));
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("unchecked")
    public static void ensureChild(Object parent, Object name) {
        try {
            java.lang.reflect.Field field = parent.getClass().getDeclaredField("children");
            field.setAccessible(true);
            java.util.Map<String, Object> children = (java.util.Map<String, Object>) field.get(parent);
            if (children.containsKey(name)) {
                return;
            }
            Class<?> part = Class.forName("net.minecraft.client.model.geom.ModelPart", true,
                    parent.getClass().getClassLoader());
            Object empty = part.getConstructor(java.util.List.class, java.util.Map.class)
                    .newInstance(java.util.List.of(), new java.util.HashMap<String, Object>());
            children.put((String) name, empty);
        } catch (Throwable ignored) {
        }
    }
}
