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

/**
 * Fires Forge's {@code PlayerInteractEvent.RightClickEmpty} from the client right-click entry
 * point ({@code Minecraft#startUseItem}).
 *
 * <p>Mirroring Forge 52.x: the event is non-cancellable and fires on the empty-hand / air-click
 * path (held stack empty, hit target {@code null} or a {@code MISS} result). The empty-stack /
 * hit-target condition is evaluated in the {@link net.minecraftforge.impl.ForgeClientEvents}
 * bridge, which keeps this patch to a HEAD static call with no fresh local and no branch. The
 * headless / dedicated-server matrix never reaches this client-only method, so the trigger is
 * not exercised offline.</p>
 *
 * <p>Bytecode note: this follows the proven {@code MinecraftTickCompat} client-Minecraft envelope —
 * a HEAD injected static void call, {@code ClassWriter(0)} (no {@code COMPUTE_FRAMES}), no new
 * local, no rewritten return.</p>
 */
public final class ForgePlayRightClickEmptyCompat {

    private static final String MINECRAFT = "net.minecraft.client.Minecraft";
    private static final String CLIENT_EVENTS = "net/minecraftforge/impl/ForgeClientEvents";

    private static final String START_USE_ITEM_DESC = "()V";

    private ForgePlayRightClickEmptyCompat() {
    }

    public static boolean appliesTo(String name) {
        return MINECRAFT.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"startUseItem".equals(method.name) || !START_USE_ITEM_DESC.equals(method.desc)) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CLIENT_EVENTS, "rightClickEmpty",
                    "(Lnet/minecraft/client/Minecraft;)V", false));
            method.instructions.insert(head);
            method.maxStack = Math.max(method.maxStack, 1);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge RightClickEmpty event wired into " + MINECRAFT);
        return writer.toByteArray();
    }
}
