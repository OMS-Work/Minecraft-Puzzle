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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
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
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: injected server payload dispatch");
        return writer.toByteArray();
    }
}
