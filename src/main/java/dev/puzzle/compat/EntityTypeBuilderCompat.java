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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NeoForge patches {@code EntityType.Builder} with extra members that vanilla 1.21.1 lacks, and
 * renames {@code updateInterval(int)} to {@code setUpdateInterval(int)}. NeoForge mods compiled
 * against the patched class call these during entity registration (e.g. Dynamic Trees), so this
 * patch adds the members back onto the vanilla class.
 *
 * <p>Added members: field {@code trackingRange} (int) + {@code setTrackingRange(int)} /
 * {@code getTrackingRange()}; field {@code shouldReceiveVelocityUpdates} (boolean) +
 * {@code setShouldReceiveVelocityUpdates(boolean)} / {@code shouldReceiveVelocityUpdates()};
 * alias {@code setUpdateInterval(int)} that writes the vanilla {@code updateInterval} field.</p>
 *
 * <p>The velocity flag is stored but not consulted by the vanilla entity tick; wiring it into
 * {@code Entity#tick} is a follow-up semantic concern, not a load blocker.</p>
 */
public final class EntityTypeBuilderCompat {

    private static final String TARGET = "net.minecraft.world.entity.EntityType$Builder";
    private static final String INTERNAL = "net/minecraft/world/entity/EntityType$Builder";
    private static final String BUILDER_DESC = "L" + INTERNAL + ";";

    private EntityTypeBuilderCompat() {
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

        changed |= addField(node, "trackingRange", "I");
        changed |= addField(node, "shouldReceiveVelocityUpdates", "Z");
        changed |= addSetter(node, "setTrackingRange", "trackingRange", "I");
        changed |= addGetter(node, "getTrackingRange", "trackingRange", "I");
        changed |= addSetter(node, "setUpdateInterval", "updateInterval", "I");
        changed |= addSetter(node, "setShouldReceiveVelocityUpdates", "shouldReceiveVelocityUpdates", "Z");
        changed |= addGetter(node, "shouldReceiveVelocityUpdates", "shouldReceiveVelocityUpdates", "Z");
        changed |= addAlwaysUpdateVelocity(node);

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = frameWriter();
        node.accept(writer);
        System.out.println("[Puzzle] compat: added NeoForge EntityType$Builder members");
        return writer.toByteArray();
    }

    /**
     * Fabric API 0.116 builds entity types through {@code alwaysUpdateVelocity(boolean)}, a name
     * that only exists in some mapping sets. The flag is stored and mirrored onto the vanilla
     * update interval so the call links.
     */
    private static boolean addAlwaysUpdateVelocity(ClassNode node) {
        String desc = "(Z)" + BUILDER_DESC;
        for (MethodNode method : node.methods) {
            if ("alwaysUpdateVelocity".equals(method.name) && desc.equals(method.desc)) {
                return false;
            }
        }
        MethodNode setter = new MethodNode(Opcodes.ACC_PUBLIC, "alwaysUpdateVelocity", desc, null, null);
        org.objectweb.asm.tree.LabelNode done = new org.objectweb.asm.tree.LabelNode();
        setter.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        setter.instructions.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFEQ, done));
        setter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setter.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ICONST_1));
        setter.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "updateInterval", "I"));
        setter.instructions.add(done);
        setter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setter.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        setter.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL,
                "shouldReceiveVelocityUpdates", "Z"));
        setter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setter.instructions.add(new InsnNode(Opcodes.ARETURN));
        setter.maxStack = 2;
        setter.maxLocals = 2;
        node.methods.add(setter);
        return true;
    }

    private static boolean addField(ClassNode node, String name, String desc) {
        for (FieldNode field : node.fields) {
            if (name.equals(field.name)) {
                return false;
            }
        }
        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, name, desc, null, null));
        return true;
    }

    private static boolean addSetter(ClassNode node, String methodName, String fieldName, String fieldDesc) {
        String desc = "(" + fieldDesc + ")" + BUILDER_DESC;
        for (MethodNode method : node.methods) {
            if (methodName.equals(method.name) && desc.equals(method.desc)) {
                return false;
            }
        }
        MethodNode setter = new MethodNode(Opcodes.ACC_PUBLIC, methodName, desc, null, null);
        setter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setter.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        setter.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, fieldName, fieldDesc));
        setter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setter.instructions.add(new InsnNode(Opcodes.ARETURN));
        setter.maxStack = 2;
        setter.maxLocals = 2;
        node.methods.add(setter);
        return true;
    }

    private static boolean addGetter(ClassNode node, String methodName, String fieldName, String fieldDesc) {
        String desc = "()" + fieldDesc;
        for (MethodNode method : node.methods) {
            if (methodName.equals(method.name) && desc.equals(method.desc)) {
                return false;
            }
        }
        MethodNode getter = new MethodNode(Opcodes.ACC_PUBLIC, methodName, desc, null, null);
        getter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        getter.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, fieldName, fieldDesc));
        getter.instructions.add(new InsnNode(Opcodes.IRETURN));
        getter.maxStack = 1;
        getter.maxLocals = 1;
        node.methods.add(getter);
        return true;
    }

    private static ClassWriter frameWriter() {
        return new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String left, String right) {
                return "java/lang/Object";
            }
        };
    }
}
