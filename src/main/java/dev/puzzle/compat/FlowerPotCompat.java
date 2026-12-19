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
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge adds a {@code (Supplier<? extends Block>, Supplier<? extends Block>, Properties)} constructor so potted plants can be registered without resolving their content eagerly. */
public final class FlowerPotCompat {

    private static final String TARGET = "net.minecraft.world.level.block.FlowerPotBlock";
    private static final String DESC = "(Ljava/util/function/Supplier;Ljava/util/function/Supplier;"
            + "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V";

    private FlowerPotCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", DESC, null, null);
        InsnList body = ctor.instructions;
        body.add(new VarInsnNode(Opcodes.ALOAD, 0));
        body.add(new VarInsnNode(Opcodes.ALOAD, 2));
        body.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get",
                "()Ljava/lang/Object;", true));
        body.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/world/level/block/Block"));
        body.add(new VarInsnNode(Opcodes.ALOAD, 3));
        body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/world/level/block/FlowerPotBlock",
                "<init>", "(Lnet/minecraft/world/level/block/Block;"
                + "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V", false));
        body.add(new InsnNode(Opcodes.RETURN));
        ctor.maxStack = 3;
        ctor.maxLocals = 4;
        node.methods.add(ctor);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
