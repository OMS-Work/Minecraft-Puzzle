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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Veil 4.0.0's skinned meshes use {@code uniform uint BoneCount * gl_InstanceID}. */
public final class GlShaderSourceCompat {

    private static final String OWNER = "com/mojang/blaze3d/platform/GlStateManager";
    private static final String HELPER = "dev/puzzle/compat/GlShaderSourceFix";

    private GlShaderSourceCompat() {
    }

    public static boolean appliesTo(String name) {
        return OWNER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"glShaderSource".equals(method.name) || !"(ILjava/util/List;)V".equals(method.desc)) {
                continue;
            }
            InsnList insns = new InsnList();
            insns.add(new VarInsnNode(Opcodes.ILOAD, 0));
            insns.add(new VarInsnNode(Opcodes.ALOAD, 1));
            insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "fix",
                    "(ILjava/util/List;)Ljava/util/List;", false));
            insns.add(new VarInsnNode(Opcodes.ASTORE, 1));
            method.instructions.insert(insns);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
