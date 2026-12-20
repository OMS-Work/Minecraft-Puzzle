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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Redirects Veil's DeferredRegister extension cast to a native bridge. */
public final class VeilCompat {

    private static final String TARGET =
            "foundry.veil.forge.platform.NeoForgeRegistrationFactory$Provider";

    private VeilCompat() {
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
        for (MethodNode method : node.methods) {
            AbstractInsnNode[] insns = method.instructions.toArray();
            for (int i = 0; i < insns.length; i++) {
                AbstractInsnNode insn = insns[i];
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("foundry/veil/forge/ext/DeferredRegisterExtensions")) {
                    call.setOpcode(Opcodes.INVOKESTATIC);
                    call.owner = "dev/puzzle/compat/VeilBridge";
                    call.itf = false;
                    call.desc = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
                    method.instructions.insert(call, new TypeInsnNode(Opcodes.CHECKCAST,
                            "net/neoforged/neoforge/registries/DeferredHolder"));
                    changed = true;
                    for (int j = i - 1; j >= 0; j--) {
                        AbstractInsnNode prev = insns[j];
                        if (prev instanceof TypeInsnNode cast
                                && cast.getOpcode() == Opcodes.CHECKCAST
                                && cast.desc.equals("foundry/veil/forge/ext/DeferredRegisterExtensions")) {
                            method.instructions.set(cast, new InsnNode(Opcodes.NOP));
                            break;
                        }
                    }
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Veil DeferredRegister extensions bridged");
        return writer.toByteArray();
    }
}
