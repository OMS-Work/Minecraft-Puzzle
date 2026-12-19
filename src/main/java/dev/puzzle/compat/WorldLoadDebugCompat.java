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

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Diagnostic: log Minecraft.doWorldLoad wait state once per loop iteration. */
public final class WorldLoadDebugCompat {

    private WorldLoadDebugCompat() {
    }

    public static boolean appliesTo(String className) {
        return "net.minecraft.client.Minecraft".equals(className)
                && Boolean.getBoolean("puzzle.debug.worldload");
    }

    public static byte[] patch(String className, byte[] bytes) {
        try {
            java.nio.file.Files.write(java.nio.file.Path.of("/tmp/Minecraft.class"), bytes);
        } catch (Throwable ignored) {
        }
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"doWorldLoad".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.INVOKESTATIC && insn instanceof MethodInsnNode call
                        && "java/lang/Thread".equals(call.owner) && "sleep".equals(call.name)) {
                    InsnList probe = new InsnList();
                    probe.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    probe.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/WorldLoadDebugCompat", "probe",
                            "(Ljava/lang/Object;)V", false));
                    method.instructions.insertBefore(insn, probe);
                    org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(
                            org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
                    node.accept(writer);
                    return writer.toByteArray();
                }
            }
        }
        return bytes;
    }

    public static void probe(Object minecraft) {
        try {
            Object server = null;
            boolean ready = false;
            int players = -1;
            for (java.lang.reflect.Field field : minecraft.getClass().getDeclaredFields()) {
                String typeName = field.getType().getName();
                if (typeName.equals("net.minecraft.server.MinecraftServer")
                        || typeName.endsWith("IntegratedServer")
                        || field.getName().equals("server")) {
                    field.setAccessible(true);
                    Object value = field.get(minecraft);
                    if (value != null) {
                        server = value;
                        break;
                    }
                }
            }
            if (server != null) {
                try {
                    ready = (Boolean) server.getClass().getMethod("isReady").invoke(server);
                } catch (Throwable ignored) {
                }
                try {
                    Object list = server.getClass().getMethod("getPlayerList").invoke(server);
                    if (list != null) {
                        players = (Integer) list.getClass().getMethod("getPlayerCount").invoke(list);
                    }
                } catch (Throwable ignored) {
                }
            }
            Object screen = null;
            try {
                for (java.lang.reflect.Field field : minecraft.getClass().getDeclaredFields()) {
                    if ("net.minecraft.client.gui.screens.Screen".equals(field.getType().getName())) {
                        field.setAccessible(true);
                        screen = field.get(minecraft);
                        break;
                    }
                }
            } catch (Throwable ignored) {
            }
            Object pending = null;
            Object connection = null;
            Object overlay = null;
            try {
                for (java.lang.reflect.Field field : minecraft.getClass().getDeclaredFields()) {
                    String n = field.getName();
                    if (n.equals("pendingConnection") || n.equals("connection")) {
                        field.setAccessible(true);
                        Object value = field.get(minecraft);
                        if (n.equals("pendingConnection")) pending = value; else connection = value;
                    } else if (n.equals("overlay")) {
                        field.setAccessible(true);
                        overlay = field.get(minecraft);
                    }
                }
            } catch (Throwable ignored) {
            }
            String overlayState = "";
            if (overlay != null) {
                StringBuilder state = new StringBuilder();
                for (String name : new String[]{"fadeInStart", "fadeOutStart"}) {
                    try {
                        java.lang.reflect.Field field = overlay.getClass().getDeclaredField(name);
                        field.setAccessible(true);
                        state.append(' ').append(name).append('=').append(field.get(overlay));
                    } catch (Throwable ignored) {
                    }
                }
                Object reload = null;
                try {
                    java.lang.reflect.Field field = overlay.getClass().getDeclaredField("reload");
                    field.setAccessible(true);
                    reload = field.get(overlay);
                } catch (Throwable ignored) {
                }
                if (reload != null) {
                    StringBuilder r = new StringBuilder(" reload=").append(reload.getClass().getSimpleName());
                    try {
                        r.append(" done=").append(reload.getClass().getMethod("isDone").invoke(reload));
                    } catch (Throwable ignored) {
                    }
                    for (String name : new String[]{"startedReloads", "finishedReloads", "startedTaskCounter",
                            "doneTaskCounter", "listenerCount", "allDone"}) {
                        try {
                            java.lang.reflect.Field field = reload.getClass().getDeclaredField(name);
                            field.setAccessible(true);
                            Object value = field.get(reload);
                            if (value instanceof java.util.concurrent.CompletableFuture<?> future) {
                                value = "done=" + future.isDone();
                            }
                            r.append(' ').append(name).append('=').append(value);
                        } catch (Throwable ignored) {
                        }
                    }
                    overlayState = r.toString() + state;
                } else {
                    overlayState = state.toString();
                }
            }
            System.out.println("[Puzzle] worldload: pending=" + pending + " connection=" + connection
                    + " server=" + (server != null) + " ready=" + ready
                    + " players=" + players + " overlay=" + overlay + " screen=" + screen + overlayState);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] worldload probe failed: " + failure);
        }
    }
}
