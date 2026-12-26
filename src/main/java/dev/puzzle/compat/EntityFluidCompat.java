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
import org.objectweb.asm.tree.MethodNode;

/** Adds NeoForge's Entity fluid-type query methods when its fluid patch is not present. */
public final class EntityFluidCompat {

    private static final String TARGET = "net/minecraft/world/entity/Entity";
    private static final String FLUID_TYPE = "net/neoforged/neoforge/fluids/FluidType";

    private static final String[][] METHODS = {
            {"getEyeInFluidType", "()L" + FLUID_TYPE + ";"},
            {"getMaxHeightFluidType", "()L" + FLUID_TYPE + ";"},
            {"getFluidTypeHeight", "(L" + FLUID_TYPE + ";)D"},
            {"setFluidTypeHeight", "(L" + FLUID_TYPE + ";D)V"},
            {"isInFluidType", "()Z"},
            {"isInFluidType", "(Ljava/util/function/BiPredicate;Z)Z"},
    };

    private EntityFluidCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (String[] spec : METHODS) {
            if (hasMethod(node, spec[0], spec[1])) {
                continue;
            }
            int access = Opcodes.ACC_PUBLIC;
            if (spec[0].equals("setFluidTypeHeight")) {
                access = Opcodes.ACC_FINAL | Opcodes.ACC_PROTECTED;
            } else if (!spec[0].equals("getMaxHeightFluidType")) {
                access |= Opcodes.ACC_FINAL;
            }
            MethodNode method = new MethodNode(access, spec[0], spec[1], null, null);
            InsnList insns = method.instructions;
            if (spec[1].endsWith(")V")) {
                insns.add(new InsnNode(Opcodes.RETURN));
                method.maxLocals = 4;
                method.maxStack = 0;
            } else if (spec[1].endsWith(")D")) {
                insns.add(new InsnNode(Opcodes.DCONST_0));
                insns.add(new InsnNode(Opcodes.DRETURN));
                method.maxLocals = 2;
                method.maxStack = 2;
            } else if (spec[1].endsWith(")Z")) {
                insns.add(new InsnNode(Opcodes.ICONST_0));
                insns.add(new InsnNode(Opcodes.IRETURN));
                method.maxLocals = 3;
                method.maxStack = 1;
            } else {
                insns.add(new InsnNode(Opcodes.ACONST_NULL));
                insns.add(new InsnNode(Opcodes.ARETURN));
                method.maxLocals = 1;
                method.maxStack = 1;
            }
            node.methods.add(method);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Entity NeoForge fluid-type methods added");
        return writer.toByteArray();
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) {
                return true;
            }
        }
        return false;
    }
}
