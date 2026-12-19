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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fires Forge's {@code BlockEvent.EntityPlaceEvent} / {@code EntityMultiPlaceEvent} from the
 * vanilla block-item placement entry points.
 *
 * <p>Mirroring Forge 52.x: the generic place event fires from {@code BlockItem#useOn} before the
 * placement body; the multi-place event fires from {@code BlockItem#place} (beds / doors / double
 * plants). A canceled event vetoes the vanilla placement with {@code InteractionResult.FAIL}; when
 * no mod cancels, the original method body runs unchanged.</p>
 *
 * <p>Bytecode note: this follows the proven event-bridge envelope (see EventBridgeEngine) — a HEAD
 * injected boolean cancel hook, a fixed {@code FAIL} return, an explicit {@code F_SAME} frame at
 * the continuation, and {@code ClassWriter(0)} (no {@code COMPUTE_FRAMES}). No fresh local is
 * allocated. The event's finer {@code cancellationResult} / snapshot revert are not honored in
 * this lane (see {@code ForgeEvents#onMultiPlace}).</p>
 */
public final class ForgePlayBlockPlaceCompat {

    private static final String BLOCK_ITEM = "net.minecraft.world.item.BlockItem";
    private static final String BLOCK_ITEM_INTERNAL = "net/minecraft/world/item/BlockItem";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";
    private static final String RESULT = "net/minecraft/world/InteractionResult";

    private static final String USE_ON_DESC =
            "(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;";
    private static final String PLACE_DESC =
            "(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;";

    private ForgePlayBlockPlaceCompat() {
    }

    public static boolean appliesTo(String name) {
        return BLOCK_ITEM.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("useOn".equals(method.name) && USE_ON_DESC.equals(method.desc)) {
                changed |= injectGuard(method, 1, "onBlockPlace",
                        "Lnet/minecraft/world/item/context/UseOnContext;");
            } else if ("place".equals(method.name) && PLACE_DESC.equals(method.desc)) {
                changed |= injectGuard(method, 1, "onMultiPlace",
                        "Lnet/minecraft/world/item/context/BlockPlaceContext;");
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge block place/multi-place events wired into "
                + BLOCK_ITEM);
        return writer.toByteArray();
    }

    /** HEAD of the placement method: post the event; cancel -> return FAIL. */
    private static boolean injectGuard(MethodNode method, int contextSlot, String hook,
                                      String contextDesc) {
        LabelNode skip = new LabelNode();
        InsnList list = new InsnList();
        list.add(new VarInsnNode(Opcodes.ALOAD, contextSlot));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, hook,
                "(" + contextDesc + ")Z", false));
        list.add(new JumpInsnNode(Opcodes.IFEQ, skip));
        list.add(new FieldInsnNode(Opcodes.GETSTATIC, RESULT, "FAIL",
                "Lnet/minecraft/world/InteractionResult;"));
        list.add(new InsnNode(Opcodes.ARETURN));
        list.add(skip);
        list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        method.instructions.insert(list);
        method.maxStack = Math.max(method.maxStack, 2);
        return true;
    }
}
