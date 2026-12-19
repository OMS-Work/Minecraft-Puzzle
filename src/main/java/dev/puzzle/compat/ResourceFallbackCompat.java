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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Before the first resource reload, mods running client setup sometimes query {@code Minecraft.getResourceManager()} for their own packed data (Xaero's map reads its vanilla_states.dat there). */
public final class ResourceFallbackCompat {

    private static final String TARGET = "net/minecraft/server/packs/resources/ReloadableResourceManager";
    private static final String RESOURCES = "net/minecraft/server/packs/resources/CloseableResourceManager";
    private static final String PACK_TYPE = "net/minecraft/server/packs/PackType";
    private static final String BRIDGE = "net/neoforged/neoforge/client/PuzzleModPacks";

    private ResourceFallbackCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("getResource".equals(method.name)
                    && "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;".equals(method.desc)) {
                patchGetResource(method);
                changed = true;
            } else if ("getResourceStack".equals(method.name)
                    && "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/List;".equals(method.desc)) {
                patchGetResourceStack(method);
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ReloadableResourceManager early mod-resource fallback");
        return writer.toByteArray();
    }

    private static void patchGetResource(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "getResourceOrFallback",
                "(Ljava/lang/Object;Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
    }

    private static void patchGetResourceStack(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "getResourceStackOrFallback",
                "(Ljava/lang/Object;Lnet/minecraft/resources/ResourceLocation;)Ljava/util/List;", false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
    }
}
