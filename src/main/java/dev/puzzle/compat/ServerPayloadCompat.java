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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Mixin-free server payload dispatch: {@code ServerGamePacketListenerImpl.handleCustomPayload} forwards the decoded payload to the NeoForge payload bridge with the sending player, so client-to-server… */
public final class ServerPayloadCompat {

    private static final String TARGET = "net/minecraft/server/network/ServerGamePacketListenerImpl";
    private static final String DESC = "(Lnet/minecraft/network/protocol/common/ServerboundCustomPayloadPacket;)V";

    private ServerPayloadCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!TARGET.replace('/', '.').equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"handleCustomPayload".equals(method.name) || !DESC.equals(method.desc)) {
                continue;
            }
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "net/minecraft/network/protocol/common/ServerboundCustomPayloadPacket", "payload",
                    "()Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;", false));
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new FieldInsnNode(Opcodes.GETFIELD,
                    "net/minecraft/server/network/ServerGamePacketListenerImpl", "player",
                    "Lnet/minecraft/server/level/ServerPlayer;"));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/neoforged/neoforge/network/ServerPayloadBridge", "handle",
                    "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;Lnet/minecraft/server/level/ServerPlayer;)V",
                    false));
            method.instructions.insert(call);
            method.maxStack = Math.max(method.maxStack + 2, 4);
            changed = true;
        }
        String payloadSendDesc = "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V";
        if (node.methods.stream().noneMatch(m -> "send".equals(m.name) && payloadSendDesc.equals(m.desc))) {
            MethodNode send = new MethodNode(Opcodes.ACC_PUBLIC, "send", payloadSendDesc, null, null);
            send.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            send.instructions.add(new TypeInsnNode(Opcodes.NEW,
                    "net/minecraft/network/protocol/common/ClientboundCustomPayloadPacket"));
            send.instructions.add(new InsnNode(Opcodes.DUP));
            send.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            send.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                    "net/minecraft/network/protocol/common/ClientboundCustomPayloadPacket", "<init>",
                    "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", false));
            send.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "send",
                    "(Lnet/minecraft/network/protocol/Packet;)V", false));
            send.instructions.add(new InsnNode(Opcodes.RETURN));
            send.maxStack = 4;
            send.maxLocals = 2;
            node.methods.add(send);
            changed = true;
        }
        String channelDesc = "(Lnet/minecraft/resources/ResourceLocation;)Z";
        if (node.methods.stream().noneMatch(m -> "hasChannel".equals(m.name) && channelDesc.equals(m.desc))) {
            MethodNode hasChannel = new MethodNode(Opcodes.ACC_PUBLIC, "hasChannel", channelDesc, null, null);
            hasChannel.instructions.add(new InsnNode(Opcodes.ICONST_1));
            hasChannel.instructions.add(new InsnNode(Opcodes.IRETURN));
            hasChannel.maxStack = 1;
            hasChannel.maxLocals = 2;
            node.methods.add(hasChannel);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: injected server payload dispatch");
        return writer.toByteArray();
    }
}
