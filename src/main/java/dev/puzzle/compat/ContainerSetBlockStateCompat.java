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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge overrides {@code setBlockState} in container block entities so an inventory view can drop its cached item handler when the chest changes facing or type. */
public final class ContainerSetBlockStateCompat {

    private static final String[] TARGETS = {
            "net/minecraft/world/level/block/entity/ChestBlockEntity"
    };
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String DESC = "(L" + BLOCK_STATE + ";)V";
    private static final String BASE = "net/minecraft/world/level/block/entity/BlockEntity";

    private ContainerSetBlockStateCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        for (String target : TARGETS) {
            if (target.equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("setBlockState".equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode override = new MethodNode(Opcodes.ACC_PUBLIC, "setBlockState", DESC, null, null);
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        override.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, BASE, "setBlockState", DESC, false));
        override.instructions.add(new InsnNode(Opcodes.RETURN));
        override.maxStack = 2;
        override.maxLocals = 2;
        node.methods.add(override);
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: " + name + ".setBlockState override restored");
        return writer.toByteArray();
    }
}
