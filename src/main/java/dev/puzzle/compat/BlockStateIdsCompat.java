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

/** Registers block state ids that were created after the global id mapper was populated. */
public final class BlockStateIdsCompat {

    private static final String BRIDGE = "dev/puzzle/compat/BlockStateIdsBridge";

    private BlockStateIdsCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return "net.minecraft.server.MinecraftServer".equals(dotted)
                || "net.minecraft.world.level.chunk.storage.ChunkSerializer".equals(dotted)
                || "net.minecraft.server.level.ServerLevel".equals(dotted)
                || "net.minecraft.world.level.chunk.LevelChunkSection".equals(dotted)
                || "net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket".equals(dotted)
                || "net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket".equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        BlockStateIdsBridge.updateLoader(loader);
        String dotted = name.replace('/', '.');
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            boolean target;
            switch (dotted) {
                case "net.minecraft.server.MinecraftServer" -> target = "tickServer".equals(method.name)
                        && "(Ljava/util/function/BooleanSupplier;)V".equals(method.desc);
                case "net.minecraft.server.level.ServerLevel" -> target = "<init>".equals(method.name);
                case "net.minecraft.world.level.chunk.storage.ChunkSerializer" -> target = "write".equals(method.name);
                case "net.minecraft.world.level.chunk.LevelChunkSection" -> target = "write".equals(method.name)
                        && "(Lnet/minecraft/network/FriendlyByteBuf;)V".equals(method.desc);
                case "net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket",
                        "net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket" -> target = "<init>".equals(method.name);
                default -> target = false;
            }
            if (!target) {
                continue;
            }
            InsnList list = new InsnList();
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "ensureAll", "()V", false));
            method.instructions.insert(list);
            changed = true;
        }
        if (!changed) {
            System.out.println("[Puzzle] block state ids patch: no target method in " + dotted);
            return bytes;
        }
        System.out.println("[Puzzle] block state ids patch: installed in " + dotted);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}
