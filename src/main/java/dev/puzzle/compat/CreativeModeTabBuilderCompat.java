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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge adds a no-arg {@code CreativeModeTab.builder()}; provide it on vanilla. */
public final class CreativeModeTabBuilderCompat {

    private CreativeModeTabBuilderCompat() {
    }

    private static byte[] patchBuilder(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (String[] signature : new String[][]{
                {"withTabsBefore", "([Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/item/CreativeModeTab$Builder;"},
                {"withTabsAfter", "([Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/item/CreativeModeTab$Builder;"},
                {"withTabsBefore", "([Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/world/item/CreativeModeTab$Builder;"},
                {"withTabsAfter", "([Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/world/item/CreativeModeTab$Builder;"}}) {
            boolean present = false;
            for (MethodNode method : node.methods) {
                if (signature[0].equals(method.name) && signature[1].equals(method.desc)) {
                    present = true;
                    break;
                }
            }
            if (present) {
                continue;
            }
            MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_VARARGS, signature[0],
                    signature[1], null, null);
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.maxStack = 1;
            method.maxLocals = 2;
            node.methods.add(method);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: CreativeModeTab.Builder tab ordering provided");
        return writer.toByteArray();
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return "net.minecraft.world.item.CreativeModeTab$Builder".equals(d)
                || "net.minecraft.world.item.CreativeModeTab".equals(d);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if ("net.minecraft.world.item.CreativeModeTab$Builder".equals(dotted)) {
            return patchBuilder(bytes);
        }
        if (!"net.minecraft.world.item.CreativeModeTab".equals(dotted)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("builder".equals(method.name) && "()Lnet/minecraft/world/item/CreativeModeTab$Builder;"
                    .equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "builder",
                "()Lnet/minecraft/world/item/CreativeModeTab$Builder;", null, null);
        method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC,
                "net/minecraft/world/item/CreativeModeTab$Row", "TOP",
                "Lnet/minecraft/world/item/CreativeModeTab$Row;"));
        method.instructions.add(new InsnNode(Opcodes.ICONST_0));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "net/minecraft/world/item/CreativeModeTab", "builder",
                "(Lnet/minecraft/world/item/CreativeModeTab$Row;I)Lnet/minecraft/world/item/CreativeModeTab$Builder;",
                false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 0;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: CreativeModeTab.builder() provided");
        return writer.toByteArray();
    }
}
