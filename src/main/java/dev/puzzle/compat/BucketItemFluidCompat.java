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
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Restores Forge's {@code BucketItem.getFluid()}.
 *
 * <p>Forge opens the private {@code content} field with an access transformer and adds
 * {@code public Fluid getFluid()}; mods (Tag Tooltips among them) call it directly, which fails with
 * {@code NoSuchMethodError} on a vanilla class. The field is readable from inside the class itself,
 * so the method is simply appended — no access widening needed.</p>
 */
public final class BucketItemFluidCompat {

    private static final String TARGET = "net.minecraft.world.item.BucketItem";
    private static final String FLUID = "net/minecraft/world/level/material/Fluid";
    private static final String NAME = "getFluid";
    private static final String DESC = "()L" + FLUID + ";";

    private BucketItemFluidCompat() {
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
        String owner = node.name;
        for (MethodNode existing : node.methods) {
            if (NAME.equals(existing.name) && DESC.equals(existing.desc)) {
                return bytes; // already present (a Forge-style jar, or patched twice)
            }
        }
        boolean hasContent = false;
        for (org.objectweb.asm.tree.FieldNode field : node.fields) {
            if ("content".equals(field.name) && ("L" + FLUID + ";").equals(field.desc)) {
                hasContent = true;
                break;
            }
        }
        if (!hasContent) {
            System.out.println("[Puzzle] compat: " + TARGET + " has no content field, getFluid skipped");
            return bytes;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, NAME, DESC, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, owner, "content", "L" + FLUID + ";"));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BucketItem.getFluid added");
        return writer.toByteArray();
    }
}
