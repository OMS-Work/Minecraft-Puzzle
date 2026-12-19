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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Guard for mixed clients: some render the panorama before the Minecraft field is set and crash the loading overlay. The panorama is therefore skipped (cosmetic only). */
public final class PanoramaCompat {

    private PanoramaCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.client.renderer.PanoramaRenderer".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.client.renderer.PanoramaRenderer".equals(name.replace('/', '.'))) {
            return bytes;
        }
        boolean autoConnect = System.getProperty("puzzle.autoconnect") != null
                && !System.getProperty("puzzle.autoconnect").isBlank();
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"render".equals(method.name)) {
                continue;
            }
            if (autoConnect) {
                method.instructions.clear();
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                method.maxStack = 0;
            } else {
                // Mods can force Screen to initialise before Minecraft.getInstance() exists, which leaves the cached field null. Refresh it and skip the frame when that fails too.
                LabelNode keep = new LabelNode();
                org.objectweb.asm.tree.InsnList head = new org.objectweb.asm.tree.InsnList();
                head.add(new VarInsnNode(Opcodes.ALOAD, 0));
                head.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "net/minecraft/client/Minecraft", "getInstance",
                        "()Lnet/minecraft/client/Minecraft;", false));
                head.add(new InsnNode(Opcodes.DUP));
                head.add(new JumpInsnNode(Opcodes.IFNONNULL, keep));
                head.add(new InsnNode(Opcodes.POP));
                head.add(new InsnNode(Opcodes.POP));
                head.add(new InsnNode(Opcodes.RETURN));
                head.add(keep);
                head.add(new FieldInsnNode(Opcodes.PUTFIELD,
                        "net/minecraft/client/renderer/PanoramaRenderer", "minecraft",
                        "Lnet/minecraft/client/Minecraft;"));
                method.instructions.insert(head);
                // The cached instance is final in vanilla; the refresh above needs it writable.
                for (org.objectweb.asm.tree.FieldNode field : node.fields) {
                    if ("minecraft".equals(field.name)) {
                        field.access &= ~Opcodes.ACC_FINAL;
                    }
                }
            }
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(autoConnect ? 0 : ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        System.out.println(autoConnect
                ? "[Puzzle] compat: title panorama skipped for auto-connect run"
                : "[Puzzle] compat: title panorama guards its Minecraft instance");
        return writer.toByteArray();
    }
}
