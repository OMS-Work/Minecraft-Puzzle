/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/**
 * NeoForge patches {@code RecipeType} with {@code simple(ResourceLocation)} (and a String overload);
 * Create addons call {@code RecipeType.simple(new ResourceLocation(...))} during static init. Provide
 * the missing {@code simple} overloads on vanilla, delegating to {@code register(name)}.
 */
public final class RecipeTypeCompat {

    private static final String TARGET = "net.minecraft.world.item.crafting.RecipeType";
    private static final String INTERNAL = "net/minecraft/world/item/crafting/RecipeType";

    private RecipeTypeCompat() {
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
        boolean changed = false;

        // simple(String)
        if (!hasMethod(node, "simple", "(Ljava/lang/String;)L" + INTERNAL + ";")) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "simple",
                    "(Ljava/lang/String;)L" + INTERNAL + ";", null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, INTERNAL, "register",
                    "(Ljava/lang/String;)L" + INTERNAL + ";", true));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            m.maxLocals = 1;
            node.methods.add(m);
            changed = true;
        }

        // simple(ResourceLocation)
        if (!hasMethod(node, "simple", "(Lnet/minecraft/resources/ResourceLocation;)L" + INTERNAL + ";")) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "simple",
                    "(Lnet/minecraft/resources/ResourceLocation;)L" + INTERNAL + ";", null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/neoforged/neoforge/common/crafting/RecipeTypeBridge", "simple",
                    "(Lnet/minecraft/resources/ResourceLocation;)L" + INTERNAL + ";", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            m.maxLocals = 1;
            node.methods.add(m);
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: RecipeType.simple provided");
        return writer.toByteArray();
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }
}
