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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Fabric API merges modded key bindings into {@code Options.keyMappings} with a mixin ({@code GameOptionsMixin}). */
public final class KeyBindingCompat {

    private static final String TARGET = "net/minecraft/client/Options";
    private static final String HELPER = "dev/puzzle/compat/KeyBindingCompat";

    private KeyBindingCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !method.desc.startsWith("(Lnet/minecraft/client/Minecraft;")) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction.getOpcode() != Opcodes.RETURN) {
                    continue;
                }
                InsnList insert = new InsnList();
                insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "merge",
                        "(Ljava/lang/Object;)V", false));
                method.instructions.insertBefore(instruction, insert);
                changed = true;
                break;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: key bindings merged into Options");
        return writer.toByteArray();
    }

    /** Appends whatever the Fabric key-binding registry collected to the options array. */
    public static void merge(Object options) {
        try {
            Field field = options.getClass().getDeclaredField("keyMappings");
            field.setAccessible(true);
            Object[] current = (Object[]) field.get(options);
            if (current == null) {
                return;
            }
            Class<?> registry = Class.forName(
                    "net.fabricmc.fabric.impl.client.keybinding.KeyBindingRegistryImpl", false,
                    options.getClass().getClassLoader());
            Method process = registry.getMethod("process", current.getClass());
            Object[] merged = (Object[]) process.invoke(null, current);
            if (merged != null) {
                field.set(options, merged);
            }
        } catch (Throwable ignored) {
            // No Fabric key-binding API on the classpath, or the options layout changed.
        }
    }
}
