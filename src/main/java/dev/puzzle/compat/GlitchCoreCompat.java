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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Replaces GlitchCore's stub Environment with a NeoForge implementation. */
public final class GlitchCoreCompat {

    private static final String TARGET = "glitchcore.util.Environment";

    private GlitchCoreCompat() {
    }

    private static byte[] patchPacketHandler(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (method.name.equals("init") || method.name.startsWith("send")
                    || method.name.equals("register")) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                switch (method.desc.substring(method.desc.indexOf(')'))) {
                    case ")V" -> method.instructions.add(new InsnNode(Opcodes.RETURN));
                    case ")Z" -> {
                        method.instructions.add(new InsnNode(Opcodes.ICONST_0));
                        method.instructions.add(new InsnNode(Opcodes.IRETURN));
                    }
                    default -> {
                        method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
                        method.instructions.add(new InsnNode(Opcodes.ARETURN));
                    }
                }
                method.maxStack = 1;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: GlitchCore PacketHandler stubbed");
        return writer.toByteArray();
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return "glitchcore.network.PacketHandler".equals(d) || TARGET.equals(d);
    }

    public static byte[] patch(String name, byte[] bytes) {
        if ("glitchcore.network.PacketHandler".equals(name.replace('/', '.'))) {
            return patchPacketHandler(bytes);
        }
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!java.lang.reflect.Modifier.isStatic(method.access)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            switch (method.name + method.desc) {
                case "isClient()Z" -> {
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/GlitchCoreBridge", "isClient", "()Z", false));
                    method.instructions.add(new InsnNode(Opcodes.IRETURN));
                    changed = true;
                }
                case "getConfigPath()Ljava/nio/file/Path;" -> {
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/GlitchCoreBridge", "configPath",
                            "()Ljava/nio/file/Path;", false));
                    method.instructions.add(new InsnNode(Opcodes.ARETURN));
                    changed = true;
                }
                case "isModLoaded(Ljava/lang/String;)Z" -> {
                    method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/GlitchCoreBridge", "isModLoaded",
                            "(Ljava/lang/String;)Z", false));
                    method.instructions.add(new InsnNode(Opcodes.IRETURN));
                    changed = true;
                }
                default -> {
                    continue;
                }
            }
            method.maxStack = 2;
            method.maxLocals = Math.max(method.maxLocals, 1);
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: GlitchCore Environment implemented");
        return writer.toByteArray();
    }
}
