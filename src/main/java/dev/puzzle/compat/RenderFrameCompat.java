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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Fires NeoForge's RenderFrameEvent around GameRenderer.render. */
public final class RenderFrameCompat {

    private static final String TARGET = "net/minecraft/client/renderer/GameRenderer";
    private static final String BRIDGE = "net/neoforged/neoforge/event/tick/TickEventBridge";

    private RenderFrameCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"render".equals(method.name)
                    || !"(Lnet/minecraft/client/DeltaTracker;Z)V".equals(method.desc)) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 1));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "preRenderFrame",
                    "(Lnet/minecraft/client/DeltaTracker;)V", false));
            method.instructions.insert(head);
            int returns = 0;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.RETURN) {
                    InsnList post = new InsnList();
                    post.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "postRenderFrame",
                            "(Lnet/minecraft/client/DeltaTracker;)V", false));
                    method.instructions.insertBefore(insn, post);
                    returns++;
                }
            }
            if (returns == 0) {
                return bytes;
            }
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: render frame events wired into " + TARGET.replace('/', '.'));
        return writer.toByteArray();
    }
}