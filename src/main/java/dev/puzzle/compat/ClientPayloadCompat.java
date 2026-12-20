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

/** Mixin-free custom payload dispatch for the client: {@code ClientPacketListenerMixin} is dropped together with the rest of the config on client startup, so the call is injected directly. */
public final class ClientPayloadCompat {

    private ClientPayloadCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.client.multiplayer.ClientPacketListener".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.client.multiplayer.ClientPacketListener".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"handleCustomPayload".equals(method.name) || method.desc == null
                    || !method.desc.contains("CustomPacketPayload")) {
                continue;
            }
            InsnList call = new InsnList();
            org.objectweb.asm.tree.LabelNode next = new org.objectweb.asm.tree.LabelNode();
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/fabricmc/fabric/impl/networking/ClientPayloadBridge", "handle",
                    "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)Z", false));
            call.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFEQ, next));
            call.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            call.add(next);
            method.instructions.insert(call);
            method.maxStack = Math.max(1, method.maxStack + 1);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: injected client payload dispatch");
        return writer.toByteArray();
    }
}
