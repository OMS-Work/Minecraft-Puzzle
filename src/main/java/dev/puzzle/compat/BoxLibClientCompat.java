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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * BoxLib's {@code ClientUtils.getConfigFolder()} reads {@code Minecraft.getInstance().gameDirectory};
 * on a dedicated server the client instance is {@code null}, so the field read throws an NPE before
 * the mod configuration can resolve. A dedicated server has no real client instance, so the patch
 * substitutes the non-null Puzzle game-directory {@code config} folder instead of constructing one.
 */
public final class BoxLibClientCompat {

    private static final String TARGET = "dev.boxadactle.boxlib.util.ClientUtils";
    private static final String CONFIG_PATH = "dev/puzzle/compat/GlitchCoreBridge";

    private BoxLibClientCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"getConfigFolder".equals(method.name) || !"()Ljava/nio/file/Path;".equals(method.desc)) {
                continue;
            }
            InsnList instructions = new InsnList();
            instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CONFIG_PATH, "configPath",
                    "()Ljava/nio/file/Path;", false));
            instructions.add(new InsnNode(Opcodes.ARETURN));
            method.instructions = instructions;
            method.tryCatchBlocks.clear();
            method.maxStack = 1;
            method.maxLocals = 0;
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String first, String second) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        System.out.println("[Puzzle] compat: BoxLib ClientUtils.getConfigFolder resolves to the server config dir");
        return writer.toByteArray();
    }
}
