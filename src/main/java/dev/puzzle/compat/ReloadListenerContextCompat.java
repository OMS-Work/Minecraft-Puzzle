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
import org.objectweb.asm.tree.MethodInsnNode;

/** NeoForge makes vanilla's {@code SimplePreparableReloadListener} extend {@code ContextAwareReloadListener} so mod listeners (e.g. */
public final class ReloadListenerContextCompat {

    private static final String TARGET = "net.minecraft.server.packs.resources.SimplePreparableReloadListener";
    private static final String NEW_SUPER = "net/neoforged/neoforge/resource/ContextAwareReloadListener";

    private ReloadListenerContextCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (NEW_SUPER.equals(node.superName)) {
            return bytes;
        }
        node.superName = NEW_SUPER;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKESPECIAL
                        && "java/lang/Object".equals(call.owner)
                        && "<init>".equals(call.name)) {
                    call.owner = NEW_SUPER;
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: SimplePreparableReloadListener now extends ContextAwareReloadListener");
        return writer.toByteArray();
    }
}
