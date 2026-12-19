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
 * Fires Forge's {@code PlayerInteractEvent.EntityInteract} / {@code EntityInteractSpecific} from
 * the vanilla entity-interaction call sites.
 *
 * <p>Mirroring Forge 52.x: the generic event fires from {@code Player#interactOn} (the server
 * generic interact dispatch), and the specific event fires from {@code Entity#interactAt} before the
 * entity's own interaction body. A canceled event vetoes the vanilla interaction with
 * {@code InteractionResult.FAIL}; when no mod cancels, the original method body runs unchanged.</p>
 *
 * <p>Bytecode note: this follows the proven {@link PlayerInteractEventCompat} pattern — a boolean
 * cancel hook, a fixed {@code FAIL} return, an explicit {@code F_SAME} frame at the continuation,
 * and {@code ClassWriter(0)} (no {@code COMPUTE_FRAMES}). No fresh local is allocated: the existing
 * {@code FrameSafeWriter} + COMPUTE_FRAMES envelope in this repo never adds locals, and stashing a
 * bridge result in a new local makes frame computation throw {@code NegativeArraySizeException}.
 * The event's finer {@code cancellationResult} is therefore not honored yet.</p>
 *
 * <p>Coverage note: vanilla entities that override {@code interactAt} without calling super are
 * patched individually; {@code ArmorStand} is the only such override in the 1.21.1 mojmap jar.
 * Left-click (attack / mining) is handled by {@link ForgePlayLeftClickCompat}.</p>
 */
public final class ForgePlayInteractCompat {

    private static final String PLAYER = "net.minecraft.world.entity.player.Player";
    private static final String ENTITY = "net.minecraft.world.entity.Entity";
    private static final String ARMOR_STAND = "net.minecraft.world.entity.decoration.ArmorStand";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";
    private static final String RESULT = "net/minecraft/world/InteractionResult";

    private static final String INTERACT_ON_DESC =
            "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;)"
                    + "Lnet/minecraft/world/InteractionResult;";
    private static final String INTERACT_AT_DESC =
            "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/Vec3;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";

    private ForgePlayInteractCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return PLAYER.equals(d) || ENTITY.equals(d) || ARMOR_STAND.equals(d);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        String d = name.replace('/', '.');
        if (PLAYER.equals(d)) {
            changed |= patchInteractOn(node);
        }
        if (ENTITY.equals(d) || ARMOR_STAND.equals(d)) {
            changed |= patchInteractAt(node);
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge entity interaction events wired into " + d);
        return writer.toByteArray();
    }

    /** HEAD of {@code Player#interactOn}: post EntityInteract; cancel -> return FAIL. */
    private static boolean patchInteractOn(ClassNode node) {
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"interactOn".equals(method.name) || !INTERACT_ON_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode skip = new LabelNode();
            InsnList list = new InsnList();
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new VarInsnNode(Opcodes.ALOAD, 1));
            list.add(new VarInsnNode(Opcodes.ALOAD, 2));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "entityInteract",
                    "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/world/InteractionHand;)Z", false));
            list.add(new JumpInsnNode(Opcodes.IFEQ, skip));
            list.add(new FieldInsnNode(Opcodes.GETSTATIC, RESULT, "FAIL",
                    "Lnet/minecraft/world/InteractionResult;"));
            list.add(new InsnNode(Opcodes.ARETURN));
            list.add(skip);
            list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(list);
            method.maxStack = Math.max(method.maxStack, 3);
            changed = true;
        }
        return changed;
    }

    /** HEAD of {@code Entity#interactAt} / {@code ArmorStand#interactAt}: post EntityInteractSpecific. */
    private static boolean patchInteractAt(ClassNode node) {
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"interactAt".equals(method.name) || !INTERACT_AT_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode skip = new LabelNode();
            InsnList list = new InsnList();
            list.add(new VarInsnNode(Opcodes.ALOAD, 0));
            list.add(new VarInsnNode(Opcodes.ALOAD, 1));
            list.add(new VarInsnNode(Opcodes.ALOAD, 2));
            list.add(new VarInsnNode(Opcodes.ALOAD, 3));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "entityInteractSpecific",
                    "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/player/Player;"
                            + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/InteractionHand;)Z", false));
            list.add(new JumpInsnNode(Opcodes.IFEQ, skip));
            list.add(new FieldInsnNode(Opcodes.GETSTATIC, RESULT, "FAIL",
                    "Lnet/minecraft/world/InteractionResult;"));
            list.add(new InsnNode(Opcodes.ARETURN));
            list.add(skip);
            list.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(list);
            method.maxStack = Math.max(method.maxStack, 4);
            changed = true;
        }
        return changed;
    }
}
