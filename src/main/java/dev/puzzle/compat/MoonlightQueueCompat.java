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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Moonlight initialises queued entries before datapack registries are bound; skip those safely. */
public final class MoonlightQueueCompat {

    private static final String TARGET =
            "net.mehvahdjukaar.moonlight.api.platform.platform.RegistryQueue$RegEntryHolder";

    private MoonlightQueueCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        MethodNode original = null;
        for (MethodNode method : node.methods) {
            if ("initialize".equals(method.name) && "(Z)V".equals(method.desc)) {
                original = method;
                break;
            }
        }
        if (original == null || original.name.startsWith("puzzle$original$")) {
            return bytes;
        }
        original.name = "puzzle$original$initialize";
        MethodNode replacement = new MethodNode(original.access, "initialize", "(Z)V", null, null);
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        replacement.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/MoonlightQueueBridge", "initialize",
                "(Ljava/lang/Object;Z)V", false));
        replacement.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(replacement);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Moonlight queued entries tolerate unbound holders");
        return writer.toByteArray();
    }
}
