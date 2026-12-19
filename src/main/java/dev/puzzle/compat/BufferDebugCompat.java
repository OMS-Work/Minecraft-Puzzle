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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Diagnostic instrumentation for command packet decoding. */
public final class BufferDebugCompat {

    private BufferDebugCompat() {
    }

    public static boolean appliesTo(String name) {
        String i = name.replace('/', '.');
        return "net.minecraft.network.FriendlyByteBuf".equals(i)
                || "net.minecraft.network.protocol.game.ClientboundCommandsPacket$ArgumentNodeStub".equals(i)
                || "net.minecraft.commands.synchronization.ArgumentTypeInfos".equals(i)
                || "net.minecraft.network.protocol.game.ClientboundCommandsPacket".equals(i);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('/', '.');
        if ("net.minecraft.network.FriendlyByteBuf".equals(internal)) {
            return patchReadVarInt(bytes);
        }
        if ("net.minecraft.network.protocol.game.ClientboundCommandsPacket$ArgumentNodeStub".equals(internal)) {
            return patchSerializeCap(bytes);
        }
        if ("net.minecraft.commands.synchronization.ArgumentTypeInfos".equals(internal)) {
            return patchBootstrap(patchUnpack(bytes));
        }
        if ("net.minecraft.network.protocol.game.ClientboundCommandsPacket".equals(internal)) {
            byte[] patched = patchReadNode(bytes);
            return patchReadStub(patched);
        }
        return bytes;
    }

    private static byte[] patchReadVarInt(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"readVarInt".equals(method.name) || !"()I".equals(method.desc)) {
                continue;
            }
            InsnList list = new InsnList();
            list.add(new InsnNode(Opcodes.DUP));
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/BufferDebug",
                    "check", "(ILjava/lang/Object;)V", false));
            method.instructions.insertBefore(findReturn(method), list);
            method.maxStack = Math.max(method.maxStack, 1) + 2;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchReadNode(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"readNode".equals(method.name)
                    || !"(Lnet/minecraft/network/FriendlyByteBuf;)Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket$Entry;".equals(method.desc)) {
                continue;
            }
            InsnList list = new InsnList();
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/BufferDebug",
                    "node", "(Ljava/lang/Object;)V", false));
            method.instructions.insert(list);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchSerializeCap(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"serializeCap".equals(method.name) || !method.desc.startsWith("(Lnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/commands/synchronization/ArgumentTypeInfo;")) {
                continue;
            }
            for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null;
                    instruction = instruction.getNext()) {
                if (instruction instanceof MethodInsnNode call
                        && "net/minecraft/core/Registry".equals(call.owner)
                        && "getId".equals(call.name)) {
                    InsnList list = new InsnList();
                    list.add(new InsnNode(Opcodes.DUP));
                    list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    list.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ArgumentTypeDebug",
                            "serialize", "(ILjava/lang/Object;Ljava/lang/Object;)V", false));
                    method.instructions.insert(instruction, list);
                    method.maxStack = Math.max(method.maxStack, 1) + 3;
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchBootstrap(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("bootstrap".equals(method.name) && method.desc.startsWith("(Lnet/minecraft/core/Registry;)")) {
                InsnList list = new InsnList();
                list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ArgumentTypeDebug",
                        "bootstrap", "()V", false));
                method.instructions.insert(list);
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchUnpack(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"unpack".equals(method.name) || !method.desc.endsWith("Template;")) {
                continue;
            }
            InsnList list = new InsnList();
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ArgumentTypeDebug",
                    "unpack", "(Ljava/lang/Object;)V", false));
            method.instructions.insert(list);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchReadStub(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"read".equals(method.name) || !method.desc.endsWith("NodeStub;")) {
                continue;
            }
            java.util.List<AbstractInsnNode> calls = new java.util.ArrayList<>();
            for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null;
                    instruction = instruction.getNext()) {
                if (instruction instanceof MethodInsnNode call
                        && "net/minecraft/network/FriendlyByteBuf".equals(call.owner)
                        && "readVarInt".equals(call.name)) {
                    calls.add(call);
                }
            }
            for (AbstractInsnNode call : calls) {
                InsnList list = new InsnList();
                list.add(new InsnNode(Opcodes.DUP));
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/BufferDebug",
                        "trace", "(ILjava/lang/Object;)V", false));
                method.instructions.insert(call, list);
            }
            if (!calls.isEmpty()) {
                method.maxStack = Math.max(method.maxStack, 1) + 2;
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode findReturn(MethodNode method) {
        for (AbstractInsnNode instruction = method.instructions.getLast(); instruction != null;
                instruction = instruction.getPrevious()) {
            if (instruction.getOpcode() == Opcodes.IRETURN) {
                return instruction;
            }
        }
        throw new IllegalStateException("no IRETURN in " + method.name);
    }
}
