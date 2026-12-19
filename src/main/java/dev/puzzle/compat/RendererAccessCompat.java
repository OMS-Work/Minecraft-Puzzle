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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Allows a later renderer (Sodium) to replace Fabric's default renderer instead of throwing. */
public final class RendererAccessCompat {

    private RendererAccessCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.fabricmc.fabric.impl.renderer.RendererAccessImpl".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.fabricmc.fabric.impl.renderer.RendererAccessImpl".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"registerRenderer".equals(method.name)
                    || !method.desc.equals("(Lnet/fabricmc/fabric/api/renderer/v1/Renderer;)V")) {
                continue;
            }
            method.instructions.clear();
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD,
                    "net/fabricmc/fabric/impl/renderer/RendererAccessImpl", "activeRenderer",
                    "Lnet/fabricmc/fabric/api/renderer/v1/Renderer;"));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new InsnNode(Opcodes.ICONST_1));
            method.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD,
                    "net/fabricmc/fabric/impl/renderer/RendererAccessImpl", "hasActiveRenderer", "Z"));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: renderer registration is replaceable");
        return writer.toByteArray();
    }
}
