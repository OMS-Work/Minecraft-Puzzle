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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds the handful of NeoForge members that patched vanilla item classes are missing. */
public final class ItemCodecCompat {

    private static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    private static final String SWORD = "net/minecraft/world/item/SwordItem";
    private static final String TIER = "Lnet/minecraft/world/item/Tier;";
    private static final String MODIFIERS = "Lnet/minecraft/world/item/component/ItemAttributeModifiers;";
    private static final String CODEC = "Lcom/mojang/serialization/Codec;";

    private ItemCodecCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return INGREDIENT.equals(internal) || SWORD.equals(internal);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('.', '/');
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = INGREDIENT.equals(internal) ? ingredient(node) : sword(node);
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** NeoForge exposes {@code Ingredient.LIST_CODEC_NONEMPTY}. */
    private static boolean ingredient(ClassNode node) {
        for (FieldNode field : node.fields) {
            if (field.name.equals("LIST_CODEC_NONEMPTY")) {
                return false;
            }
        }
        node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                "LIST_CODEC_NONEMPTY", CODEC, null, null));
        MethodNode clinit = null;
        for (MethodNode method : node.methods) {
            if (method.name.equals("<clinit>")) {
                clinit = method;
                break;
            }
        }
        if (clinit == null) {
            clinit = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(clinit);
        }
        AbstractInsnNode last = clinit.instructions.getLast();
        clinit.instructions.insertBefore(last, new FieldInsnNode(Opcodes.GETSTATIC, INGREDIENT, "CODEC", CODEC));
        clinit.instructions.insertBefore(last, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/mojang/serialization/Codec", "list", "(" + CODEC + ")" + CODEC, true));
        clinit.instructions.insertBefore(last, new FieldInsnNode(Opcodes.PUTSTATIC, INGREDIENT,
                "LIST_CODEC_NONEMPTY", CODEC));
        return true;
    }

    /** NeoForge adds a float based {@code SwordItem.createAttributes} overload. */
    private static boolean sword(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (method.name.equals("createAttributes") && method.desc.equals("(" + TIER + "FF)" + MODIFIERS)) {
                return false;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "createAttributes",
                "(" + TIER + "FF)" + MODIFIERS, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.F2I));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 2));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SWORD, "createAttributes",
                "(" + TIER + "IF)" + MODIFIERS, false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        return true;
    }
}
