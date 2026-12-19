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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Configuration-phase handshake wiring (1.21.1 mojmap signatures, verified with javap).
 *
 * <p>Three injection points:</p>
 * <ul>
 *   <li>{@code ServerConfigurationPacketListenerImpl.startConfiguration()} — server announces its
 *       local version over the raw connection as soon as configuration begins, before the player
 *       enters the world.</li>
 *   <li>{@code ServerCommonPacketListenerImpl.handleCustomPayload(ServerboundCustomPayloadPacket)}
 *       — routes an inbound configuration-phase payload to the server bridge, disconnecting the
 *       connection on a version mismatch. The PLAY server listener overrides this method, so the
 *       existing {@code ServerPayloadCompat} path keeps owning PLAY dispatch without double routing.</li>
 *   <li>{@code ClientConfigurationPacketListenerImpl.handleCustomPayload(CustomPacketPayload)} —
 *       routes an inbound configuration-phase payload to the client bridge; when our handler ran the
 *       packet is consumed.</li>
 * </ul>
 */
public final class ConfigPhaseCompat {

    private static final String SERVER_CONFIG = "net.minecraft.server.network.ServerConfigurationPacketListenerImpl";
    private static final String SERVER_COMMON = "net.minecraft.server.network.ServerCommonPacketListenerImpl";
    private static final String CLIENT_CONFIG = "net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl";

    private ConfigPhaseCompat() {
    }

    public static boolean appliesTo(String name) {
        String dot = name.replace('/', '.');
        return SERVER_CONFIG.equals(dot) || SERVER_COMMON.equals(dot) || CLIENT_CONFIG.equals(dot);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String dot = name.replace('/', '.');
        if (!appliesTo(dot)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (SERVER_CONFIG.equals(dot)) {
            changed |= patchServerConfigStart(node);
        } else if (SERVER_COMMON.equals(dot)) {
            changed |= patchServerCommonPayload(node);
        } else {
            changed |= patchClientConfigPayload(node);
        }

        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: injected configuration-phase handshake dispatch");
        return writer.toByteArray();
    }

    /** Announce the local version over the connection when the server enters configuration. */
    private static boolean patchServerConfigStart(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"startConfiguration".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new FieldInsnNode(Opcodes.GETFIELD,
                    "net/minecraft/server/network/ServerCommonPacketListenerImpl", "connection",
                    "Lnet/minecraft/network/Connection;"));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/minecraftforge/network/ChannelHandshake", "announceConfiguration",
                    "(Lnet/minecraft/network/Connection;)V", false));
            method.instructions.insert(call);
            method.maxStack = Math.max(method.maxStack + 2, 4);
            return true;
        }
        return false;
    }

    /** Route an inbound server-side configuration payload to the bridge (raw connection), consuming it when handled. */
    private static boolean patchServerCommonPayload(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"handleCustomPayload".equals(method.name) || method.desc == null
                    || !method.desc.contains("ServerboundCustomPayloadPacket")) {
                continue;
            }
            LabelNode next = new LabelNode();
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new FieldInsnNode(Opcodes.GETFIELD,
                    "net/minecraft/server/network/ServerCommonPacketListenerImpl", "connection",
                    "Lnet/minecraft/network/Connection;"));
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "net/minecraft/network/protocol/common/ServerboundCustomPayloadPacket", "payload",
                    "()Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;", false));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/minecraftforge/network/ForgePayloadBridge", "handleServerConnection",
                    "(Lnet/minecraft/network/Connection;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)Z",
                    false));
            call.add(new JumpInsnNode(Opcodes.IFEQ, next));
            call.add(new InsnNode(Opcodes.RETURN));
            call.add(next);
            method.instructions.insert(call);
            method.maxStack = Math.max(method.maxStack + 3, 5);
            return true;
        }
        return false;
    }

    /**
     * Route an inbound client-side configuration payload; consume it when our handler ran. The raw
     * {@link net.minecraft.network.Connection} is passed to the Forge bridge because
     * {@code Minecraft.player} is still null pre-world, so a version mismatch can disconnect the
     * raw connection directly instead of going through the client packet listener.
     */
    private static boolean patchClientConfigPayload(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"handleCustomPayload".equals(method.name) || method.desc == null
                    || !method.desc.contains("CustomPacketPayload")) {
                continue;
            }
            LabelNode next = new LabelNode();
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new FieldInsnNode(Opcodes.GETFIELD,
                    "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl", "connection",
                    "Lnet/minecraft/network/Connection;"));
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/minecraftforge/network/ForgePayloadBridge", "handleClientConnection",
                    "(Lnet/minecraft/network/Connection;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)Z",
                    false));
            call.add(new JumpInsnNode(Opcodes.IFEQ, next));
            call.add(new InsnNode(Opcodes.RETURN));
            call.add(next);
            method.instructions.insert(call);
            method.maxStack = Math.max(2, method.maxStack + 2);
            return true;
        }
        return false;
    }
}
