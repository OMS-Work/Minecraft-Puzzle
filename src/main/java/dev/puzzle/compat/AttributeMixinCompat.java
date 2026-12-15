/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Emulates Artifacts' attribute mixins without running the mixin engine.
 *
 * <p>Artifacts' {@code PlayerMixin} and {@code LivingEntityMixin} add its custom attributes to the
 * vanilla attribute builders via {@code AttributeSupplier.Builder.add(...)}. Those mixins are not
 * applied when the mixin engine is off, so the attributes never reach the entity suppliers and the
 * game later throws {@code IllegalArgumentException: Can't find attribute artifacts:...}. This patch
 * appends the same holders right before the builder is returned.</p>
 */
public final class AttributeMixinCompat {

    private static final String PLAYER = "net.minecraft.world.entity.player.Player";
    private static final String LIVING = "net.minecraft.world.entity.LivingEntity";
    private static final String PLAYER_INTERNAL = "net/minecraft/world/entity/player/Player";
    private static final String LIVING_INTERNAL = "net/minecraft/world/entity/LivingEntity";
    private static final String BUILDER = "net/minecraft/world/entity/ai/attributes/AttributeSupplier$Builder";
    private static final String BRIDGE = "dev/puzzle/compat/AttributeMixinCompat";

    private AttributeMixinCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return PLAYER.equals(dotted) || LIVING.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        boolean player = PLAYER.equals(name.replace('/', '.'));
        String methodName = player ? "createAttributes" : "createLivingAttributes";
        String field = player ? "PLAYER_ATTRIBUTES" : "GENERIC_ATTRIBUTES";
        String internal = player ? PLAYER_INTERNAL : LIVING_INTERNAL;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!methodName.equals(method.name) || !("()L" + BUILDER + ";").equals(method.desc)) {
                continue;
            }
            List<AbstractInsnNode> returns = new ArrayList<>();
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.ARETURN) {
                    returns.add(insn);
                }
            }
            for (AbstractInsnNode ret : returns) {
                InsnList hook = new InsnList();
                hook.add(new LdcInsnNode(Type.getObjectType(internal)));
                hook.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getClassLoader",
                        "()Ljava/lang/ClassLoader;", false));
                hook.add(new LdcInsnNode(field));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "extend",
                        "(Ljava/lang/Object;Ljava/lang/ClassLoader;Ljava/lang/String;)Ljava/lang/Object;", false));
                hook.add(new TypeInsnNode(Opcodes.CHECKCAST, BUILDER));
                method.instructions.insertBefore(ret, hook);
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Artifacts attribute holders wired into " + name.replace('/', '.'));
        return writer.toByteArray();
    }

    /** Appends Artifacts' attribute holders to a vanilla attribute builder. */
    public static Object extend(Object builder, ClassLoader loader, String listField) {
        if (builder == null || loader == null) {
            return builder;
        }
        try {
            Class<?> attributes;
            try {
                attributes = Class.forName("artifacts.registry.ModAttributes", false, loader);
            } catch (ClassNotFoundException notArtifacts) {
                return builder;
            }
            Field field = attributes.getField(listField);
            field.setAccessible(true);
            Object list = field.get(null);
            if (!(list instanceof Iterable<?> holders)) {
                return builder;
            }
            Method add = null;
            for (Method candidate : builder.getClass().getMethods()) {
                if (!"add".equals(candidate.getName()) || candidate.getParameterCount() != 1) {
                    continue;
                }
                if ("net.minecraft.core.Holder".equals(candidate.getParameterTypes()[0].getName())) {
                    add = candidate;
                    break;
                }
            }
            if (add == null) {
                return builder;
            }
            add.setAccessible(true);
            for (Object holder : holders) {
                add.invoke(builder, holder);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] compat: artifact attribute bridge failed: " + failure);
        }
        return builder;
    }
}
