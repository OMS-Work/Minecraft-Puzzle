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
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Fabric's content-registry module adds {@code FireBlockHooks} to FireBlock through a mixin that does not always apply in a mixed-loader setup. */
public final class FireBlockCompat {

    private static final String HOOKS = "net/fabricmc/fabric/impl/content/registry/FireBlockHooks";

    private FireBlockCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.level.block.FireBlock".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!"net.minecraft.world.level.block.FireBlock".equals(name.replace('/', '.'))) {
            return bytes;
        }
        if (loader.getResource(HOOKS + ".class") == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (!node.interfaces.contains(HOOKS)) {
            node.interfaces.add(HOOKS);
        }
        for (MethodNode method : node.methods) {
            if ("fabric_getVanillaEntry".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "fabric_getVanillaEntry",
                "(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/fabricmc/fabric/api/registry/FlammableBlockRegistry$Entry;",
                null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/FireBlockBridge", "entry",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST,
                "net/fabricmc/fabric/api/registry/FlammableBlockRegistry$Entry"));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
        node.methods.add(method);

        boolean hasCallSetFlammable = false;
        for (MethodNode existing : node.methods) {
            if ("callSetFlammable".equals(existing.name)
                    && "(Lnet/minecraft/world/level/block/Block;II)V".equals(existing.desc)) {
                hasCallSetFlammable = true;
                break;
            }
        }
        if (!hasCallSetFlammable) {
            MethodNode callSet = new MethodNode(Opcodes.ACC_PUBLIC, "callSetFlammable",
                    "(Lnet/minecraft/world/level/block/Block;II)V", null, null);
            callSet.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            callSet.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            callSet.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
            callSet.instructions.add(new VarInsnNode(Opcodes.ILOAD, 3));
            callSet.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/FireBlockBridge", "setFlammable",
                    "(Ljava/lang/Object;Ljava/lang/Object;II)V", false));
            callSet.instructions.add(new InsnNode(Opcodes.RETURN));
            callSet.maxStack = 4;
            callSet.maxLocals = 4;
            node.methods.add(callSet);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: FireBlock implements FireBlockHooks");
        return writer.toByteArray();
    }
}
