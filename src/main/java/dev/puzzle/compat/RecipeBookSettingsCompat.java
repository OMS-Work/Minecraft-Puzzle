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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Tolerates player data written before an enum extension added recipe book types.
 *
 * <p>{@code RecipeBookSettings.replaceFrom} loops over {@code RecipeBookType.values()} and copies
 * the matching entry from the loaded settings. Enum extensions (aether adds ALTAR/FREEZER/INCUBATOR)
 * grow that enum, so an older save simply has no entry for the new constants and the vanilla copy
 * dereferences null — the client then reports "invalid player data" and refuses to join.</p>
 */
public final class RecipeBookSettingsCompat {

    private static final String TARGET = "net.minecraft.stats.RecipeBookSettings";
    private static final String TYPE_SETTINGS = "net/minecraft/stats/RecipeBookSettings$TypeSettings";

    private static volatile ClassLoader gameLoader;

    private RecipeBookSettingsCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        gameLoader = loader;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"replaceFrom".equals(method.name)
                    || !("(L" + TARGET.replace('.', '/') + ";)V").equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode call)
                        || !"copy".equals(call.name)
                        || !TYPE_SETTINGS.equals(call.owner)) {
                    continue;
                }
                InsnList guard = new InsnList();
                guard.add(new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/RecipeBookSettingsCompat",
                        "defaultIfMissing",
                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                        false));
                guard.add(new TypeInsnNode(org.objectweb.asm.Opcodes.CHECKCAST, TYPE_SETTINGS));
                method.instructions.insertBefore(call, guard);
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Replaces a missing entry with an "everything closed" default so the copy succeeds. */
    public static Object defaultIfMissing(Object value) {
        if (value != null) {
            return value;
        }
        try {
            ClassLoader loader = gameLoader != null ? gameLoader : Thread.currentThread().getContextClassLoader();
            Class<?> type = Class.forName("net.minecraft.stats.RecipeBookSettings$TypeSettings", true, loader);
            var constructor = type.getDeclaredConstructor(boolean.class, boolean.class);
            constructor.setAccessible(true);
            return constructor.newInstance(false, false);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            throw new IllegalStateException("recipe book settings fallback failed", failure);
        }
    }
}
