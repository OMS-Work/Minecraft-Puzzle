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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fires Forge's {@code PlayerInteractEvent.LeftClickBlock} from the server mining-action entry
 * point ({@code ServerPlayerGameMode#handleBlockBreakAction}, which routes START / STOP / ABORT
 * destroy packets).
 *
 * <p>Mirroring Forge 52.x: the event fires before the mining body; a canceled event, or (outside
 * creative) a generic {@code DENY} result, aborts the action. The finer {@code useBlock} /
 * {@code useItem} steering inside the mining sequence is not reproduced in this lane.</p>
 */
public final class ForgePlayLeftClickCompat {

    private static final String GAME_MODE = "net.minecraft.server.level.ServerPlayerGameMode";
    private static final String GAME_MODE_INTERNAL = "net/minecraft/server/level/ServerPlayerGameMode";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";

    private static final String HANDLE_DESC =
            "(Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"
                    + "Lnet/minecraft/core/Direction;II)V";

    private ForgePlayLeftClickCompat() {
    }

    public static boolean appliesTo(String name) {
        return GAME_MODE.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"handleBlockBreakAction".equals(method.name) || !HANDLE_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode cont = new LabelNode();
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new FieldInsnNode(Opcodes.GETFIELD, GAME_MODE_INTERNAL, "player",
                    "Lnet/minecraft/server/level/ServerPlayer;"));
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new VarInsnNode(Opcodes.ALOAD, 3));
            call.add(new VarInsnNode(Opcodes.ALOAD, 2));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "leftClickBlock",
                    "(Lnet/minecraft/server/level/ServerPlayerGameMode;"
                            + "Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/core/Direction;"
                            + "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;)Z",
                    false));
            call.add(new JumpInsnNode(Opcodes.IFEQ, cont));
            call.add(new InsnNode(Opcodes.RETURN));
            call.add(cont);
            method.instructions.insert(call);
            method.maxStack = Math.max(method.maxStack, 5);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge LeftClickBlock event wired into " + GAME_MODE);
        return writer.toByteArray();
    }
}
