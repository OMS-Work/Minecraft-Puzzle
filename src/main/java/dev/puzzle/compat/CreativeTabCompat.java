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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Skips creative entries that point at an unregistered block instead of crashing the screen. */
public final class CreativeTabCompat {

    private static final String TARGET = "net.minecraft.world.item.CreativeModeTab$ItemDisplayBuilder";
    private static final String PREFIX = "(Lnet/minecraft/world/item/ItemStack;";

    private CreativeTabCompat() {
    }

    private static final String TABS = "net.minecraft.world.item.CreativeModeTabs";
    private static final String BUILD_DESC =
            "(Lnet/minecraft/world/item/CreativeModeTab$ItemDisplayParameters;)V";

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return TARGET.equals(dotted) || TABS.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        CreativeTabGuard.setGameLoader(loader);
        if (!appliesTo(name)) {
            return bytes;
        }
        if (TABS.equals(name.replace('/', '.'))) {
            return patchTabs(bytes);
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"accept".equals(method.name) || !method.desc.startsWith(PREFIX)) {
                continue;
            }
            LabelNode keep = new LabelNode();
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 1));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/CreativeTabGuard", "skip",
                    "(Ljava/lang/Object;)Z", false));
            head.add(new JumpInsnNode(Opcodes.IFEQ, keep));
            head.add(new InsnNode(Opcodes.RETURN));
            head.add(keep);
            method.instructions.insert(head);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Replaces {@code tab.buildContents(flags)} with a guarded helper call. */
    private static byte[] patchTabs(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst();
                    insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && "buildContents".equals(call.name)
                        && BUILD_DESC.equals(call.desc)) {
                    call.setOpcode(Opcodes.INVOKESTATIC);
                    call.owner = "dev/puzzle/compat/CreativeTabGuard";
                    call.name = "buildSafely";
                    call.desc = "(Ljava/lang/Object;Ljava/lang/Object;)V";
                    call.itf = false;
                    changed = true;
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }
}
