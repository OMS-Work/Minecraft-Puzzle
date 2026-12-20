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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks {@code PackRepository}'s constructor so mod jars become resource packs. */
public final class PackRepositoryCompat {

    private static final String TARGET = "net.minecraft.server.packs.repository.PackRepository";
    private static volatile ClassLoader gameLoader;

    private PackRepositoryCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        gameLoader = loader;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            InsnList insert = new InsnList();
            insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
            insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/PackRepositoryCompat", "install", "(Ljava/lang/Object;)V", false));
            for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst();
                    insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.RETURN) {
                    method.instructions.insertBefore(insn, insert);
                    changed = true;
                    break;
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] PackRepositoryCompat: ctor hook installed");
        return writer.toByteArray();
    }

    public static void install(Object repository) {
        System.out.println("[Puzzle] PackRepositoryCompat.install called (loader=" + gameLoader + ")");
        ClassLoader loader = gameLoader;
        if (loader == null) {
            return;
        }
        try {
            Class<?> packs = Class.forName("net.neoforged.neoforge.client.PuzzleModPacks", true, loader);
            packs.getMethod("install", Object.class).invoke(null, repository);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] pack repository install failed: " + failure);
        }
    }
}
