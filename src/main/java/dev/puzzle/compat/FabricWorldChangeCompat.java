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

/** Hooks vanilla 1.21.1's dimension-change methods so Fabric API's {@code ServerEntityWorldChangeEvents} callbacks actually fire: players go through {@code… */
public final class FabricWorldChangeCompat {

    private static final String SERVER_PLAYER = "net.minecraft.server.level.ServerPlayer";
    private static final String ENTITY = "net.minecraft.world.entity.Entity";
    private static final String DESC = "(Lnet/minecraft/world/level/portal/DimensionTransition;)"
            + "Lnet/minecraft/world/entity/Entity;";
    private static final String BRIDGE = "dev/puzzle/compat/FabricWorldChangeBridge";

    private FabricWorldChangeCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return SERVER_PLAYER.equals(dotted) || ENTITY.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String dotted = name.replace('/', '.');
        boolean player = SERVER_PLAYER.equals(dotted);
        if (!player && !ENTITY.equals(dotted)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"changeDimension".equals(method.name) || !DESC.equals(method.desc)) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE,
                    player ? "beforePlayerChange" : "beforeEntityChange",
                    "(Ljava/lang/Object;)V", false));
            method.instructions.insert(head);

            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != Opcodes.ARETURN) {
                    continue;
                }
                InsnList tail = new InsnList();
                if (player) {
                    tail.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    tail.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "afterPlayerChange",
                            "(Ljava/lang/Object;)V", false));
                } else {
                    // Stack already holds the returned entity; duplicate it so the bridge sees (newEntity, originalEntity) without consuming the return value.
                    tail.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP));
                    tail.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    tail.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "afterEntityChange",
                            "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
                }
                method.instructions.insertBefore(insn, tail);
            }
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Fabric world change hooks wired into " + dotted);
        return writer.toByteArray();
    }
}
