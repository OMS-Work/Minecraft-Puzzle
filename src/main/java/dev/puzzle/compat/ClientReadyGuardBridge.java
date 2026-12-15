/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import org.objectweb.asm.Type;

import java.lang.reflect.Method;

/** Invokes a renamed method only when {@code Minecraft.getInstance()} is available. */
public final class ClientReadyGuardBridge {

    private ClientReadyGuardBridge() {
    }

    public static Object invokeIfReady(Object receiver, Class<?> owner, Object[] args, String descriptor,
                                       String originalName) {
        try {
            Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft", false,
                    owner.getClassLoader());
            Object instance = minecraft.getMethod("getInstance").invoke(null);
            if (instance == null) {
                return defaultValue(Type.getReturnType(descriptor));
            }
            Class<?> target = receiver != null ? receiver.getClass() : owner;
            for (Method method : target.getDeclaredMethods()) {
                if (method.getName().equals(originalName) && Type.getMethodDescriptor(method).equals(descriptor)) {
                    method.setAccessible(true);
                    return method.invoke(receiver, args);
                }
            }
            return defaultValue(Type.getReturnType(descriptor));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client-ready guard skipped " + originalName + ": " + failure);
            return defaultValue(Type.getReturnType(descriptor));
        }
    }

    private static Object defaultValue(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN -> Boolean.FALSE;
            case Type.CHAR -> (char) 0;
            case Type.BYTE -> (byte) 0;
            case Type.SHORT -> (short) 0;
            case Type.INT -> 0;
            case Type.FLOAT -> 0f;
            case Type.LONG -> 0L;
            case Type.DOUBLE -> 0d;
            default -> null;
        };
    }
}
