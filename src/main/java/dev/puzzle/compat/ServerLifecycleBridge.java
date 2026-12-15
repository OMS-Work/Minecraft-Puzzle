/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

/** Drives Fabric's server lifecycle events without Sponge Mixin. */
public final class ServerLifecycleBridge {
    private static volatile Object currentServer;
    private static volatile Class<?> hooks;

    private ServerLifecycleBridge() {
    }

    /** Called from the injected head of {@code MinecraftServer.tickServer(BooleanSupplier)}. */
    public static void tick(Object server) {
        try {
            Class<?> type = hooks;
            if (type == null) {
                type = Class.forName("net.fabricmc.fabric.impl.lifecycle.FabricLifecycleHooks",
                        true, Thread.currentThread().getContextClassLoader());
                hooks = type;
            }
            if (currentServer != server) {
                currentServer = server;
                type.getMethod("serverStarting", Class.forName("net.minecraft.server.MinecraftServer",
                        false, Thread.currentThread().getContextClassLoader())).invoke(null, server);
            }
            type.getMethod("onTick", Class.forName("net.minecraft.server.MinecraftServer", false,
                    Thread.currentThread().getContextClassLoader())).invoke(null, server);
        } catch (Throwable failure) {
            if (!warned) {
                warned = true;
                System.out.println("[Puzzle] server lifecycle hook failed: " + failure);
            }
        }
    }

    private static volatile boolean warned;

    /** Called from {@code MinecraftServer.stopServer()} entry. */
    public static void stopping(Object server) {
        invoke("serverStopping", server);
    }

    /** Called from {@code MinecraftServer.stopServer()} exit. */
    public static void stopped(Object server) {
        currentServer = null;
        invoke("serverStopped", server);
    }

    private static void invoke(String method, Object server) {
        try {
            Class<?> type = hooks;
            if (type == null) {
                type = Class.forName("net.fabricmc.fabric.impl.lifecycle.FabricLifecycleHooks",
                        true, Thread.currentThread().getContextClassLoader());
                hooks = type;
            }
            type.getMethod(method, Class.forName("net.minecraft.server.MinecraftServer",
                    false, Thread.currentThread().getContextClassLoader())).invoke(null, server);
        } catch (Throwable failure) {
            if (!warned) {
                warned = true;
                System.out.println("[Puzzle] server lifecycle hook failed: " + failure);
            }
        }
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.server.MinecraftServer".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            if ("tickServer".equals(method.name) && "(Ljava/util/function/BooleanSupplier;)V".equals(method.desc)) {
                org.objectweb.asm.tree.InsnList head = new org.objectweb.asm.tree.InsnList();
                head.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 0));
                head.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/ServerLifecycleBridge", "tick", "(Ljava/lang/Object;)V", false));
                method.instructions.insert(head);
                changed = true;
            } else if ("stopServer".equals(method.name) && "()V".equals(method.desc)) {
                org.objectweb.asm.tree.InsnList head = new org.objectweb.asm.tree.InsnList();
                head.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 0));
                head.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/ServerLifecycleBridge", "stopping", "(Ljava/lang/Object;)V", false));
                method.instructions.insert(head);
                org.objectweb.asm.tree.InsnList tail = new org.objectweb.asm.tree.InsnList();
                tail.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 0));
                tail.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/ServerLifecycleBridge", "stopped", "(Ljava/lang/Object;)V", false));
                org.objectweb.asm.tree.AbstractInsnNode last = null;
                for (org.objectweb.asm.tree.AbstractInsnNode cursor = method.instructions.getLast();
                        cursor != null; cursor = cursor.getPrevious()) {
                    if (cursor.getOpcode() == org.objectweb.asm.Opcodes.RETURN) {
                        last = cursor;
                        break;
                    }
                }
                if (last != null) {
                    method.instructions.insertBefore(last, tail);
                } else {
                    method.instructions.add(tail);
                }
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}
