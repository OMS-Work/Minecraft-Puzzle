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
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Fabric's content-registry module adds {@code FireBlockHooks} to FireBlock through a mixin that does not always apply in a mixed-loader setup. */
public final class FireBlockCompat {

    private static final String HOOKS = "net/fabricmc/fabric/impl/content/registry/FireBlockHooks";

    private FireBlockCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.level.block.FireBlock".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!"net.minecraft.world.level.block.FireBlock".equals(name.replace('/', '.'))) {
            return bytes;
        }
        if (loader.getResource(HOOKS + ".class") == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (!node.interfaces.contains(HOOKS)) {
            node.interfaces.add(HOOKS);
        }
        for (MethodNode method : node.methods) {
            if ("fabric_getVanillaEntry".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "fabric_getVanillaEntry",
                "(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/fabricmc/fabric/api/registry/FlammableBlockRegistry$Entry;",
                null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/FireBlockBridge", "entry",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST,
                "net/fabricmc/fabric/api/registry/FlammableBlockRegistry$Entry"));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
        node.methods.add(method);

        boolean hasCallSetFlammable = false;
        for (MethodNode existing : node.methods) {
            if ("callSetFlammable".equals(existing.name)
                    && "(Lnet/minecraft/world/level/block/Block;II)V".equals(existing.desc)) {
                hasCallSetFlammable = true;
                break;
            }
        }
        if (!hasCallSetFlammable) {
            MethodNode callSet = new MethodNode(Opcodes.ACC_PUBLIC, "callSetFlammable",
                    "(Lnet/minecraft/world/level/block/Block;II)V", null, null);
            callSet.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            callSet.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            callSet.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
            callSet.instructions.add(new VarInsnNode(Opcodes.ILOAD, 3));
            callSet.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/FireBlockBridge", "setFlammable",
                    "(Ljava/lang/Object;Ljava/lang/Object;II)V", false));
            callSet.instructions.add(new InsnNode(Opcodes.RETURN));
            callSet.maxStack = 4;
            callSet.maxLocals = 4;
            node.methods.add(callSet);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: FireBlock implements FireBlockHooks");
        return writer.toByteArray();
    }
}
