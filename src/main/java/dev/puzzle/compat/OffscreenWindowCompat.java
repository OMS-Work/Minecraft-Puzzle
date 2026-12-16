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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * When {@code -Dpuzzle.offscreen=true} is set, asks GLFW for an invisible window so automated
 * client verification can run without popping a GUI onto the user's desktop. OpenGL rendering
 * still works normally (the framebuffer is simply not shown).
 */
public final class OffscreenWindowCompat {

    private static final String TARGET = "com.mojang.blaze3d.platform.Window";
    private static final String GLFW = "org/lwjgl/glfw/GLFW";
    private static final int GLFW_VISIBLE = 0x00020004;
    private static final int GLFW_FALSE = 0;

    private OffscreenWindowCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static void configure() {
        if (System.getProperty("puzzle.offscreen") == null) {
            return;
        }
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            glfw.getMethod("glfwWindowHint", int.class, int.class)
                    .invoke(null, GLFW_VISIBLE, GLFW_FALSE);
            System.out.println("[Puzzle] offscreen window enabled (GLFW_VISIBLE=false)");
        } catch (Throwable failure) {
            System.out.println("[Puzzle] offscreen window unavailable: " + failure);
        }
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            for (int i = 0; i < method.instructions.size(); i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                        && GLFW.equals(call.owner) && "glfwDefaultWindowHints".equals(call.name)
                        && "()V".equals(call.desc)) {
                    method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/OffscreenWindowCompat", "configure", "()V", false));
                    changed = true;
                    break;
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] offscreen window hook installed");
        return writer.toByteArray();
    }
}