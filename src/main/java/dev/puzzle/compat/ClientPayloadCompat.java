/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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
