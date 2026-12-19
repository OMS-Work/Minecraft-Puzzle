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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Accepts registrations made after a registry was frozen (bound holder + index maintenance). */
public final class RegistryLateCompat {

    private static final ThreadLocal<ClassLoader> CURRENT_LOADER = new ThreadLocal<>();

    private RegistryLateCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return "net.minecraft.core.Registry".equals(d) || "net.minecraft.core.MappedRegistry".equals(d);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String dotted = name.replace('/', '.');
        if ("net.minecraft.core.Registry".equals(dotted)) {
            return patchRegistryInterface(bytes);
        }
        if ("net.minecraft.core.MappedRegistry".equals(dotted)) {
            CURRENT_LOADER.set(loader);
            try {
                return patchMappedRegistry(bytes);
            } finally {
                CURRENT_LOADER.remove();
            }
        }
        return bytes;
    }

    private static byte[] patchRegistryInterface(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("register".equals(method.name)
                    && method.desc.equals("(Lnet/minecraft/core/Registry;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;")) {
                method.instructions.clear();
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/LateRegistryBridge", "registerString",
                        "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;", false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: string registry registration uses value namespace");
        return writer.toByteArray();
    }

    private static byte[] patchMappedRegistry(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("validateWrite".equals(method.name)) {
                method.instructions.clear();
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                changed = true;
            }
            if ("createIntrusiveHolder".equals(method.name)) {
                method.instructions.clear();
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/LateRegistryBridge", "intrusive",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
                method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                        "net/minecraft/core/Holder$Reference"));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                changed = true;
            }
            if ("register".equals(method.name) && method.desc.endsWith(")Lnet/minecraft/core/Holder$Reference;")
                    && method.desc.startsWith("(Lnet/minecraft/resources/ResourceKey;")) {
                LabelNode original = new LabelNode();
                InsnList head = new InsnList();
                head.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                head.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/core/MappedRegistry",
                        "frozen", "Z"));
                head.add(new JumpInsnNode(Opcodes.IFEQ, original));
                head.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                head.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                head.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
                head.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/LateRegistryBridge", "late",
                        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
                head.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                        "net/minecraft/core/Holder$Reference"));
                head.add(new InsnNode(Opcodes.ARETURN));
                head.add(original);
                method.instructions.insert(head);
                for (org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn.getOpcode() == Opcodes.ARETURN) {
                        InsnList bind = new InsnList();
                        bind.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP));
                        bind.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
                        bind.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                                "dev/puzzle/compat/LateRegistryBridge", "bindReference",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
                        method.instructions.insertBefore(insn, bind);
                    }
                }
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                ClassLoader loader = CURRENT_LOADER.get();
                try {
                    Class<?> c1 = Class.forName(a.replace('/', '.'), false, loader);
                    Class<?> c2 = Class.forName(b.replace('/', '.'), false, loader);
                    if (c1.isAssignableFrom(c2)) {
                        return a;
                    }
                    if (c2.isAssignableFrom(c1)) {
                        return b;
                    }
                    return "java/lang/Object";
                } catch (Throwable failure) {
                    return "java/lang/Object";
                }
            }
        };
        node.accept(writer);
        System.out.println("[Puzzle] compat: late registry writes enabled");
        return writer.toByteArray();
    }
}
