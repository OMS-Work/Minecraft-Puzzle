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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Veil's {@code CodecReloadListener} passes a null registry provider in its 2-arg constructor, which makes registry-aware codecs (post-pipeline stages, shader buffers) fail with "Unknown registry key". */
public final class VeilCodecReloadCompat {

    private static final String TARGET = "foundry.veil.api.CodecReloadListener";
    private static final String TARGET_INTERNAL = "foundry/veil/api/CodecReloadListener";
    private static final String FIELD = "registries";

    private VeilCodecReloadCompat() {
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
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            AbstractInsnNode[] insns = method.instructions.toArray();
            for (AbstractInsnNode insn : insns) {
                if (insn instanceof FieldInsnNode put
                        && put.getOpcode() == Opcodes.PUTFIELD
                        && FIELD.equals(put.name)) {
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    hook.add(new FieldInsnNode(Opcodes.GETSTATIC,
                            "net/minecraft/core/registries/BuiltInRegistries", "REGISTRY",
                            "Lnet/minecraft/core/Registry;"));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "net/minecraft/core/RegistryAccess", "fromRegistryOfRegistries",
                            "(Lnet/minecraft/core/Registry;)Lnet/minecraft/core/RegistryAccess$Frozen;",
                            true));
                    hook.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET_INTERNAL, FIELD, put.desc));
                    method.instructions.insert(put, hook);
                    changed = true;
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Veil codec reload listener registry lookup fallback installed");
        return writer.toByteArray();
    }
}
