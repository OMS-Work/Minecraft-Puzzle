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

/** Drives Fabric's server lifecycle events without Sponge Mixin. */
public final class ServerLifecycleBridge {
    private static volatile Object currentServer;
    private static volatile Class<?> hooks;
    private static volatile Class<?> minecraftServerClass;
    private static volatile java.lang.reflect.Method startingMethod;
    private static volatile java.lang.reflect.Method tickMethod;
    private static volatile java.lang.reflect.Method stoppingMethod;
    private static volatile java.lang.reflect.Method stoppedMethod;

    private ServerLifecycleBridge() {
    }

    private static Class<?> resolveHooks() throws ClassNotFoundException {
        Class<?> type = hooks;
        if (type == null) {
            type = Class.forName("net.fabricmc.fabric.impl.lifecycle.FabricLifecycleHooks",
                    true, Thread.currentThread().getContextClassLoader());
            hooks = type;
        }
        return type;
    }

    private static Class<?> resolveServerClass() throws ClassNotFoundException {
        Class<?> type = minecraftServerClass;
        if (type == null) {
            type = Class.forName("net.minecraft.server.MinecraftServer",
                    false, Thread.currentThread().getContextClassLoader());
            minecraftServerClass = type;
        }
        return type;
    }

    private static java.lang.reflect.Method resolveMethod(String name) throws Throwable {
        return resolveHooks().getMethod(name, resolveServerClass());
    }

    /** Called from the injected head of {@code MinecraftServer.tickServer(BooleanSupplier)}. */
    public static void tick(Object server) {
        try {
            if (currentServer != server) {
                currentServer = server;
                java.lang.reflect.Method starting = startingMethod;
                if (starting == null) {
                    starting = resolveMethod("serverStarting");
                    startingMethod = starting;
                }
                starting.invoke(null, server);
            }
            java.lang.reflect.Method onTick = tickMethod;
            if (onTick == null) {
                onTick = resolveMethod("onTick");
                tickMethod = onTick;
            }
            onTick.invoke(null, server);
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
        try {
            java.lang.reflect.Method method = stoppingMethod;
            if (method == null) {
                method = resolveMethod("serverStopping");
                stoppingMethod = method;
            }
            method.invoke(null, server);
        } catch (Throwable failure) {
            if (!warned) {
                warned = true;
                System.out.println("[Puzzle] server lifecycle hook failed: " + failure);
            }
        }
    }

    /** Called from {@code MinecraftServer.stopServer()} exit. */
    public static void stopped(Object server) {
        currentServer = null;
        try {
            java.lang.reflect.Method method = stoppedMethod;
            if (method == null) {
                method = resolveMethod("serverStopped");
                stoppedMethod = method;
            }
            method.invoke(null, server);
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
