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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge's {@code ConditionalOps<T>} extends vanilla {@code RegistryOps<T>}; mods rely on that subtype relationship when a method returns a {@code ConditionalOps} where {@code RegistryOps} is… */
public final class ConditionalOpsCompat {

    private static final String TARGET = "net.neoforged.neoforge.common.conditions.ConditionalOps";
    private static final String INTERNAL = "net/neoforged/neoforge/common/conditions/ConditionalOps";
    private static final String REGISTRY_OPS = "net/minecraft/resources/RegistryOps";
    private static final String DYNAMIC_OPS = "com/mojang/serialization/DynamicOps";
    private static final String LOOKUP = "net/minecraft/resources/RegistryOps$RegistryInfoLookup";

    private ConditionalOpsCompat() {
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
        boolean changed = false;

        if (!REGISTRY_OPS.equals(node.superName)) {
            node.superName = REGISTRY_OPS;
            changed = true;
        }

        // Rebuild the sole constructor `(Object registryOps)` so it invokes the AT-widened protected RegistryOps constructor with (delegate, delegate.lookupProvider).
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !"(Ljava/lang/Object;)V".equals(method.desc)) {
                continue;
            }
            InsnList insn = new InsnList();
            insn.add(new VarInsnNode(Opcodes.ALOAD, 0));                       // this
            insn.add(new VarInsnNode(Opcodes.ALOAD, 1));                       // delegate (Object)
            insn.add(new TypeInsnNode(Opcodes.CHECKCAST, DYNAMIC_OPS));        // -> DynamicOps
            insn.add(new VarInsnNode(Opcodes.ALOAD, 1));                       // delegate (Object)
            insn.add(new TypeInsnNode(Opcodes.CHECKCAST, REGISTRY_OPS));       // -> RegistryOps
            insn.add(new FieldInsnNode(Opcodes.GETFIELD, REGISTRY_OPS, "lookupProvider",
                    "L" + LOOKUP + ";"));                                      // -> RegistryInfoLookup
            insn.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, REGISTRY_OPS, "<init>",
                    "(L" + DYNAMIC_OPS + ";L" + LOOKUP + ";)V", false));       // super(...)
            insn.add(new VarInsnNode(Opcodes.ALOAD, 0));                       // this
            insn.add(new VarInsnNode(Opcodes.ALOAD, 1));                       // delegate
            insn.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "registryOps",
                    "Ljava/lang/Object;"));                                    // this.registryOps = delegate
            insn.add(new InsnNode(Opcodes.RETURN));
            method.instructions.clear();
            method.instructions.add(insn);
            method.maxStack = 4;
            method.maxLocals = 2;
            changed = true;
            break;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: re-parented ConditionalOps to RegistryOps");
        return writer.toByteArray();
    }
}
