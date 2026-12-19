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
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge lets mods pass a component type supplier to {@code get}/{@code getOrDefault}/{@code has} (see {@code IDataComponentHolderExtension}). */
public final class DataComponentCompat {

    private static final String TARGET = "net.minecraft.world.item.ItemStack";
    private static final String INTERNAL = "net/minecraft/world/item/ItemStack";
    private static final String HELPER = "dev/puzzle/compat/DataComponentBridge";

    private DataComponentCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean changed = false;
            changed |= add(node, "get", "(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;",
                    "get", 1);
            changed |= add(node, "getOrDefault", "(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;",
                    "getOrDefault", 2);
            changed |= add(node, "has", "(Ljava/util/function/Supplier;)Z", "has", 1);
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable failure) {
            return bytes;
        }
    }

    private static boolean add(ClassNode node, String name, String desc, String bridge, int arguments) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) {
                return false;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int index = 0; index < arguments; index++) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, index + 1));
        }
        String helperDesc = "(" + (arguments == 2 ? "Ljava/lang/Object;Ljava/util/function/Supplier;Ljava/lang/Object;"
                : "Ljava/lang/Object;Ljava/util/function/Supplier;") + ")"
                + (desc.endsWith(")Z") ? "Z" : "Ljava/lang/Object;");
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, bridge, helperDesc, false));
        method.instructions.add(new InsnNode(desc.endsWith(")Z") ? Opcodes.IRETURN : Opcodes.ARETURN));
        node.methods.add(method);
        return true;
    }
}
