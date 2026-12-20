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

/** Provides Fabric API's {@code BlockEntityType.addSupportedBlock(Block)} before the mixin interface graft runs, replacing the immutable valid-block set with a mutable copy. */
public final class BlockEntityTypeAddSupportedCompat {

    private static final String TARGET = "net/minecraft/world/level/block/entity/BlockEntityType";
    private static final String NAME = "addSupportedBlock";
    private static final String DESC = "(Lnet/minecraft/world/level/block/Block;)V";

    private BlockEntityTypeAddSupportedCompat() {
    }

    public static boolean appliesTo(String name) {
        return name.replace('.', '/').equals(TARGET);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (NAME.equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, NAME, DESC, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/bridge/BlockBridge", "addSupportedBlock",
                "(Lnet/minecraft/world/level/block/entity/BlockEntityType;"
                        + "Lnet/minecraft/world/level/block/Block;)V", false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BlockEntityType.addSupportedBlock mutable-set support");
        return writer.toByteArray();
    }
}
